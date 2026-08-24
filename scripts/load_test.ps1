param(
    [int]$Concurrency = 20,
    [int]$TotalRequests = 200,
    [string]$BaseUrl = "http://localhost:8086"
)

$urls = @(
    "$BaseUrl/order/stats/total",
    "$BaseUrl/order/stats/today",
    "$BaseUrl/order/stats/revenue"
)

Write-Host "=== Full-link Load Test ===" -ForegroundColor Cyan
Write-Host "Concurrency: $Concurrency | TotalRequests: $TotalRequests"
Write-Host "Endpoints: $($urls.Count)"
Write-Host ""

# Thread-safe queue of work indexes
$queue = New-Object 'System.Collections.Concurrent.ConcurrentQueue[int]'
for ($i = 0; $i -lt $TotalRequests; $i++) { $queue.Enqueue($i) }

# Thread-safe result bag
$resultsBag = New-Object 'System.Collections.Concurrent.ConcurrentBag[object]'

$stopwatch = [System.Diagnostics.Stopwatch]::StartNew()

$workerScript = {
    param($queue, $results, $urls)
    $idx = 0
    while ($queue.TryDequeue([ref]$idx)) {
        $url = $urls[$idx % $urls.Count]
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        $status = 0
        try {
            $resp = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 10
            $status = [int]$resp.StatusCode
        } catch {
            $status = -1
        }
        $sw.Stop()
        $results.Add([PSCustomObject]@{ Url = $url; Status = $status; LatencyMs = $sw.ElapsedMilliseconds }) | Out-Null
    }
}

# Use a runspace pool and pass references directly as separate arguments
$rp = [RunspaceFactory]::CreateRunspacePool(1, $Concurrency)
$rp.Open()

$psArr = @()
$handles = @()
1..$Concurrency | ForEach-Object {
    $ps = [PowerShell]::Create()
    $ps.RunspacePool = $rp
    $null = $ps.AddScript($workerScript).AddArgument($queue).AddArgument($resultsBag).AddArgument($urls)
    $psArr += $ps
    $handles += $ps.BeginInvoke()
}

foreach ($h in $handles) { $h.AsyncWaitHandle.WaitOne() | Out-Null }
foreach ($i in 0..($psArr.Count - 1)) { $psArr[$i].EndInvoke($handles[$i]); $psArr[$i].Dispose() }
$rp.Close(); $rp.Dispose()
$stopwatch.Stop()

# Aggregate
$all = @($resultsBag.ToArray())
$success = @($all | Where-Object { $_.Status -eq 200 })
$fail = @($all | Where-Object { $_.Status -ne 200 })

Write-Host "=== Summary ===" -ForegroundColor Cyan
Write-Host ("Total time:      {0:N2} s" -f $stopwatch.Elapsed.TotalSeconds)
Write-Host ("Total requests:  {0}" -f $all.Count)
if ($all.Count -gt 0) {
    Write-Host ("Success:         {0} ({1:N1}%)" -f $success.Count, ($success.Count / $all.Count * 100))
    Write-Host ("Failed:          {0}" -f $fail.Count)
    Write-Host ("Throughput:      {0:N1} req/s" -f ($all.Count / $stopwatch.Elapsed.TotalSeconds))
}

if ($success.Count -gt 0) {
    $latencies = @($success | Select-Object -ExpandProperty LatencyMs | Sort-Object)
    $p50 = $latencies[[int]($latencies.Count * 0.50)]
    $p90 = $latencies[[int]($latencies.Count * 0.90)]
    $p99Idx = [Math]::Min([int]($latencies.Count * 0.99), $latencies.Count - 1)
    $p99 = $latencies[$p99Idx]
    $avg = ($latencies | Measure-Object -Average).Average
    $max = ($latencies | Measure-Object -Maximum).Maximum
    $min = ($latencies | Measure-Object -Minimum).Minimum

    Write-Host ""
    Write-Host "=== Latency (ms, successful only) ===" -ForegroundColor Cyan
    Write-Host ("Min:  {0}" -f $min)
    Write-Host ("Avg:  {0:N1}" -f $avg)
    Write-Host ("P50:  {0}" -f $p50)
    Write-Host ("P90:  {0}" -f $p90)
    Write-Host ("P99:  {0}" -f $p99)
    Write-Host ("Max:  {0}" -f $max)
}

if ($fail.Count -gt 0) {
    Write-Host ""
    Write-Host "=== Failure status codes ===" -ForegroundColor Yellow
    $fail | Group-Object Status | ForEach-Object { Write-Host ("  {0}: {1}" -f $_.Name, $_.Count) }
}

Write-Host ""
Write-Host "=== Per-endpoint ===" -ForegroundColor Cyan
$all | Group-Object Url | ForEach-Object {
    $succ = @($_.Group | Where-Object { $_.Status -eq 200 })
    if ($succ.Count -gt 0) {
        $l = @($succ | Select-Object -ExpandProperty LatencyMs | Sort-Object)
        $p50 = $l[[int]($l.Count * 0.50)]
        $p95Idx = [Math]::Min([int]($l.Count * 0.95), $l.Count - 1)
        $p95 = $l[$p95Idx]
        $avg = ($l | Measure-Object -Average).Average
    } else {
        $p50 = 0; $p95 = 0; $avg = 0
    }
    Write-Host ("{0,-45} count={1,-4} succ={2,-4} avg={3,6:N1}ms P50={4}ms P95={5}ms" -f $_.Name, $_.Count, $succ.Count, $avg, $p50, $p95)
}
