param(
    [int]$Concurrency = 100,
    [int]$TotalRequests = 5000,
    [string]$Url = "http://localhost:8083/product/detail/1001"
)

# 单端点高并发压测，专门触发 Sentinel 限流
Write-Host "=== Sentinel 限流触发压测 ===" -ForegroundColor Cyan
Write-Host "Target: $Url"
Write-Host "Concurrency: $Concurrency | Total: $TotalRequests"
Write-Host ""

$queue = New-Object 'System.Collections.Concurrent.ConcurrentQueue[int]'
for ($i = 0; $i -lt $TotalRequests; $i++) { $queue.Enqueue($i) }

$resultsBag = New-Object 'System.Collections.Concurrent.ConcurrentBag[string]'
$stopwatch = [System.Diagnostics.Stopwatch]::StartNew()

$workerScript = {
    param($queue, $results, $targetUrl)
    $local:idx = 0
    while ($queue.TryDequeue([ref]$local:idx)) {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        $status = 0
        $body = ""
        try {
            $resp = Invoke-WebRequest -Uri $targetUrl -UseBasicParsing -TimeoutSec 5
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
        # 业务限流：HTTP 200 但 body code=429
        $finalStatus = $status
        if ($status -eq 200 -and $body -match '"code"\s*:\s*429') { $finalStatus = 429 }
        if ($status -eq 200 -and $body -match '"code"\s*:\s*503') { $finalStatus = 503 }
        $results.Add("$finalStatus|$($sw.ElapsedMilliseconds)|$body") | Out-Null
    }
}

$rp = [RunspaceFactory]::CreateRunspacePool(1, $Concurrency)
$rp.Open()
$psArr = @()
$handles = @()
1..$Concurrency | ForEach-Object {
    $ps = [PowerShell]::Create()
    $ps.RunspacePool = $rp
    $null = $ps.AddScript($workerScript).AddArgument($queue).AddArgument($resultsBag).AddArgument($Url)
    $psArr += $ps
    $handles += $ps.BeginInvoke()
}
foreach ($h in $handles) { $h.AsyncWaitHandle.WaitOne() | Out-Null }
foreach ($i in 0..($psArr.Count - 1)) { $psArr[$i].EndInvoke($handles[$i]); $psArr[$i].Dispose() }
$rp.Close(); $rp.Dispose()
$stopwatch.Stop()

$all = @($resultsBag.ToArray() | ForEach-Object {
    $p = $_ -split '\|', 3
    [PSCustomObject]@{ Status = [int]$p[0]; LatencyMs = [long]$p[1]; Body = $p[2] }
})

Write-Host "=== Summary ===" -ForegroundColor Cyan
Write-Host ("Total time:      {0:N2} s" -f $stopwatch.Elapsed.TotalSeconds)
Write-Host ("Total requests:  {0}" -f $all.Count)
Write-Host ("Throughput:      {0:N1} req/s" -f ($all.Count / $stopwatch.Elapsed.TotalSeconds))

$succ = @($all | Where-Object { $_.Status -eq 200 })
$limited = @($all | Where-Object { $_.Status -eq 429 })
$other = @($all | Where-Object { $_.Status -ne 200 -and $_.Status -ne 429 })

Write-Host ""
Write-Host ("Success (200):   {0} ({1:N1}%)" -f $succ.Count, ($succ.Count / $all.Count * 100))
Write-Host ("Limited (429):   {0} ({1:N1}%)  <-- Sentinel 限流触发" -f $limited.Count, ($limited.Count / $all.Count * 100))
if ($other.Count -gt 0) {
    Write-Host ("Other errors:    {0}" -f $other.Count)
    $other | Group-Object Status | ForEach-Object { Write-Host ("  Status {0}: {1}" -f $_.Name, $_.Count) }
}

if ($succ.Count -gt 0) {
    $latencies = @($succ | Select-Object -ExpandProperty LatencyMs | Sort-Object)
    $p50 = $latencies[[int]($latencies.Count * 0.50)]
    $p90 = $latencies[[int]($latencies.Count * 0.90)]
    $p99Idx = [Math]::Min([int]($latencies.Count * 0.99), $latencies.Count - 1)
    $p99 = $latencies[$p99Idx]
    $avg = ($latencies | Measure-Object -Average).Average
    $max = ($latencies | Measure-Object -Maximum).Maximum
    Write-Host ""
    Write-Host "=== Latency (success only, ms) ===" -ForegroundColor Cyan
    Write-Host ("avg={0:N1} P50={1} P90={2} P99={3} max={4}" -f $avg, $p50, $p90, $p99, $max)
}

if ($limited.Count -gt 0) {
    Write-Host ""
    Write-Host "=== Sample 429 Responses (验证 BlockHandler 友好提示) ===" -ForegroundColor Cyan
    $limited | Select-Object -First 3 | ForEach-Object {
        Write-Host ("  Body: {0}" -f $_.Body)
    }
}
