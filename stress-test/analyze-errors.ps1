$d = Import-Csv "stress-test\results\result.jtl"
$e = $d | Where-Object { $_.success -eq "false" }

Write-Host "=== 总错误数: $($e.Count) / $($d.Count) ==="
Write-Host ""

Write-Host "=== 错误按响应码 ==="
$e | Group-Object responseCode | Sort-Object Count -Descending | Format-Table Count, Name -AutoSize

Write-Host "=== 错误按接口+响应码 ==="
$e | Group-Object label, responseCode | Sort-Object Count -Descending | ForEach-Object {
    Write-Host "$($_.Group[0].label) | $($_.Group[0].responseCode) => $($_.Count) 次"
}

Write-Host ""
Write-Host "=== 500错误的failureMessage样例 ==="
$e | Where-Object { $_.responseCode -eq "500" } | Select-Object -First 5 failureMessage | Format-List

Write-Host "=== NoHttpResponse样例 ==="
$e | Where-Object { $_.responseMessage -like "NoHttpResponse*" } | Select-Object -First 5 label, responseMessage | Format-List

Write-Host "=== 500错误按接口分布 ==="
$e | Where-Object { $_.responseCode -eq "500" } | Group-Object label | Sort-Object Count -Descending | ForEach-Object {
    Write-Host "$($_.Name) => $($_.Count) 次"
}
