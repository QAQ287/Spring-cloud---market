param(
    [int]$Concurrency = 50,
    [int]$TotalRequests = 500
)

# === P1 优化效果验证压测脚本 ===
# 任务队列使用字符串 "Name|Url" 格式以保证 runspace 间传递稳定性

$endpoints = @(
    "Order-Stats (服务端流控 1000 QPS)|http://localhost:8086/order/stats/total",
    "Order-Today (服务端流控 1000 QPS)|http://localhost:8086/order/stats/today",
    "Product-Detail#1 (普通商品,热点默认 100 QPS)|http://localhost:8083/product/detail/1",
    "Product-Detail#1001 (热门商品,30 QPS)|http://localhost:8083/product/detail/1001",
    "Product-Sku#1 (热点默认 100 QPS)|http://localhost:8083/product/sku/1"
)

Write-Host "=== P1 Optimization Verification Load Test ===" -ForegroundColor Cyan
Write-Host "Concurrency: $Concurrency | TotalRequests per endpoint: $TotalRequests"
Write-Host ""

$queue = New-Object 'System.Collections.Concurrent.ConcurrentQueue[string]'
for ($i = 0; $i -lt $TotalRequests; $i++) {
    foreach ($ep in $endpoints) {
        $queue.Enqueue($ep)
    }
}
Write-Host ("Enqueued tasks: {0}" -f $queue.Count)

$resultsBag = New-Object 'System.Collections.Concurrent.ConcurrentBag[string]'
$stopwatch = [System.Diagnostics.Stopwatch]::StartNew()

$workerScript = {
    param($queue, $results)
    $local:idx = ""
    while ($queue.TryDequeue([ref]$local:idx)) {
        $parts = $local:idx -split '\|', 2
        $name = $parts[0]
        $url = $parts[1]
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        $status = 0
        $body = ""
        try {
            $resp = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 5
            $status = [int]$resp.StatusCode
            $body = $resp.Content
        } catch {
            $statusCode = 0
            $respBody = ""
            if ($_.Exception.Response) {
                $statusCode = [int]$_.Exception.Response.StatusCode.value__
                try {
                    $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
                    $respBody = $reader.ReadToEnd()
                    $reader.Close()
                } catch { $respBody = "" }
            }
            if ($statusCode -gt 0) { $status = $statusCode } else { $status = -1 }
            $body = if ($respBody) { $respBody } else { $_.Exception.Message }
        }
        $sw.Stop()
        # 业务限流：HTTP 200 但 body code=429/503
        $finalStatus = $status
        if ($status -eq 200 -and $body -match '"code"\s*:\s*429') { $finalStatus = 429 }
        if ($status -eq 200 -and $body -match '"code"\s*:\s*503') { $finalStatus = 503 }
        $results.Add("$name|$finalStatus|$($sw.ElapsedMilliseconds)|$body") | Out-Null
    }
}

$rp = [RunspaceFactory]::CreateRunspacePool(1, $Concurrency)
$rp.Open()
$psArr = @()
$handles = @()
1..$Concurrency | ForEach-Object {
    $ps = [PowerShell]::Create()
    $ps.RunspacePool = $rp
    $null = $ps.AddScript($workerScript).AddArgument($queue).AddArgument($resultsBag)
    $psArr += $ps
    $handles += $ps.BeginInvoke()
}
foreach ($h in $handles) { $h.AsyncWaitHandle.WaitOne() | Out-Null }
foreach ($i in 0..($psArr.Count - 1)) { $psArr[$i].EndInvoke($handles[$i]); $psArr[$i].Dispose() }
$rp.Close(); $rp.Dispose()
$stopwatch.Stop()

$all = @($resultsBag.ToArray() | ForEach-Object {
    $p = $_ -split '\|', 4
    [PSCustomObject]@{ Name = $p[0]; Status = [int]$p[1]; LatencyMs = [long]$p[2]; Body = $p[3] }
})

Write-Host ""
Write-Host "=== Overall Summary ===" -ForegroundColor Cyan
Write-Host ("Total time:      {0:N2} s" -f $stopwatch.Elapsed.TotalSeconds)
Write-Host ("Total requests:  {0}" -f $all.Count)
if ($all.Count -gt 0) {
    Write-Host ("Throughput:      {0:N1} req/s" -f ($all.Count / $stopwatch.Elapsed.TotalSeconds))
}

Write-Host ""
Write-Host "=== Per-Endpoint Results ===" -ForegroundColor Cyan
$all | Group-Object Name | ForEach-Object {
    $group = $_.Group
    $succ = @($group | Where-Object { $_.Status -eq 200 })
    $limited = @($group | Where-Object { $_.Status -eq 429 })
    $other = @($group | Where-Object { $_.Status -ne 200 -and $_.Status -ne 429 })

    if ($succ.Count -gt 0) {
        $latencies = @($succ | Select-Object -ExpandProperty LatencyMs | Sort-Object)
        $p50 = $latencies[[int]($latencies.Count * 0.50)]
        $p90 = $latencies[[int]($latencies.Count * 0.90)]
        $p99Idx = [Math]::Min([int]($latencies.Count * 0.99), $latencies.Count - 1)
        $p99 = $latencies[$p99Idx]
        $avg = ($latencies | Measure-Object -Average).Average
        $max = ($latencies | Measure-Object -Maximum).Maximum
    } else {
        $p50 = 0; $p90 = 0; $p99 = 0; $avg = 0; $max = 0
    }

    Write-Host ""
    Write-Host ("[{0}]" -f $_.Name) -ForegroundColor Yellow
    Write-Host ("  Total:        {0}" -f $group.Count)
    Write-Host ("  Success(200): {0} ({1:N1}%)" -f $succ.Count, ($succ.Count / $group.Count * 100))
    Write-Host ("  Limited(429): {0} ({1:N1}%)  <-- Sentinel 限流/降级触发" -f $limited.Count, ($limited.Count / $group.Count * 100))
    if ($other.Count -gt 0) {
        Write-Host ("  Other errors: {0}" -f $other.Count)
        $other | Group-Object Status | ForEach-Object { Write-Host ("    Status {0}: {1}" -f $_.Name, $_.Count) }
    }
    if ($succ.Count -gt 0) {
        Write-Host ("  Latency(ms):  avg={0:N1} P50={1} P90={2} P99={3} max={4}" -f $avg, $p50, $p90, $p99, $max)
    }
}

$limitedSample = @($all | Where-Object { $_.Status -eq 429 } | Select-Object -First 3)
if ($limitedSample.Count -gt 0) {
    Write-Host ""
    Write-Host "=== Sample 429 Responses (验证 BlockHandler 返回友好提示) ===" -ForegroundColor Cyan
    foreach ($s in $limitedSample) {
        Write-Host ("[{0}]" -f $s.Name)
        Write-Host ("  Body: {0}" -f $s.Body)
    }
}
