$queue = New-Object 'System.Collections.Concurrent.ConcurrentQueue[int]'
for ($i = 0; $i -lt 5; $i++) { $queue.Enqueue($i) }
$bag = New-Object 'System.Collections.Concurrent.ConcurrentBag[object]'

$sb = {
    param($q, $b)
    $b.Add("ENTERED") | Out-Null
    $idx = 0
    while ($q.TryDequeue([ref]$idx)) {
        Start-Sleep -Milliseconds 50
        $b.Add("got-$idx") | Out-Null
    }
}

$rp = [RunspaceFactory]::CreateRunspacePool(1, 3)
$rp.Open()
$ps = [PowerShell]::Create()
$ps.RunspacePool = $rp
$null = $ps.AddScript($sb).AddArgument($queue).AddArgument($bag)
$h = $ps.BeginInvoke()
$h.AsyncWaitHandle.WaitOne() | Out-Null
try { $ps.EndInvoke($h) } catch { Write-Host "END ERR: $_" }
$ps.Dispose()
$rp.Close(); $rp.Dispose()

Write-Host "Bag count: $($bag.Count)"
$bag.ToArray() | ForEach-Object { Write-Host "  $_" }
