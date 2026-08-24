# ============================================================
# 渐进式容量压测脚本
# 按缩放因子逐步放大并发线程，找出系统的并发拐点
# 基础配比: 场景一(商品详情)100 + 场景二(秒杀库存)200 + 场景三(订单创建)80
# ============================================================

param(
    [int]$StepDuration = 90,
    [double[]]$ScaleFactors = @(0.5, 1.0, 1.5, 2.0, 3.0, 4.0),
    [int]$MaxErrorPct = 50,
    [int]$MaxP95Ms = 3000,
    [string]$Username = "merchant1",
    [string]$Password = "123456",
    [long]$SkuId = 2070182185052831745,
    [long]$ProductId = 2070182184922808322,
    [int]$StockReset = 100000,
    [switch]$SkipRun
)

$ErrorActionPreference = "Continue"
$root = "d:\Data\IdeaData\Maket\SpringcloudMaket"
$stressRoot = Join-Path $root "stress-test"
$jmx = Join-Path $stressRoot "maket-stress-test.jmx"
$resultsDir = Join-Path $stressRoot "results"
$summaryCsv = Join-Path $resultsDir "ramp-summary.csv"

# 基础线程配比（场景一/二/三）
$baseT1 = 100
$baseT2 = 200
$baseT3 = 80

function Log([string]$msg, [string]$level = "INFO") {
    $ts = Get-Date -Format "HH:mm:ss"
    $color = switch ($level) { "OK" { "Green" } "WARN" { "Yellow" } "ERROR" { "Red" } default { "Gray" } }
    Write-Host "[$ts] [$level] $msg" -ForegroundColor $color
}

function Reset-Stock {
    Log "重置库存 Redis+DB = $StockReset ..."
    docker exec maket-redis redis-cli -a root -n 10 SET "product:stock:$SkuId" $StockReset 2>$null | Out-Null
    docker exec maket-mysql mysql -uroot -proot -e "UPDATE maket_product.t_product_sku SET stock=$StockReset WHERE id=$SkuId;" 2>$null | Out-Null
    $r = docker exec maket-redis redis-cli -a root -n 10 GET "product:stock:$SkuId" 2>$null
    Log "重置后 Redis 库存 = $r" "OK"
}

function Get-Token {
    $body = '{"username":"' + $Username + '","password":"' + $Password + '"}'
    $r = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" -Method POST -ContentType "application/json" -Body $body -TimeoutSec 5
    if ($r.code -ne 200) { throw "登录失败: $($r.msg)" }
    return $r.data.token
}

function Test-Preconditions {
    Log "预检容器 ..."
    foreach ($c in @("maket-mysql", "maket-redis", "maket-nacos", "maket-rocketmq-namesrv", "maket-rocketmq-broker")) {
        $s = docker inspect -f '{{.State.Status}}' $c 2>$null
        if ($s -ne "running") { Log "容器 $c 未运行: $s" "ERROR"; return $false }
    }
    Log "容器全部运行" "OK"

    Log "预检微服务端口 ..."
    $ports = @(@(8080, "gateway"), @(8081, "auth"), @(8083, "product"), @(8086, "order"), @(8087, "pay"))
    foreach ($p in $ports) {
        $c = Get-NetTCPConnection -LocalPort $p[0] -State Listen -ErrorAction SilentlyContinue
        if (-not $c) { Log "$($p[1]) 端口 $($p[0]) DOWN" "ERROR"; return $false }
    }
    Log "微服务全部UP" "OK"

    $jm = Get-Command jmeter -ErrorAction SilentlyContinue
    if (-not $jm) { Log "jmeter 不在 PATH 中" "ERROR"; return $false }
    Log "jmeter 可用: $($jm.Source)" "OK"
    return $true
}

function Invoke-JMeterStep([int]$T1, [int]$T2, [int]$T3, [int]$dur, [string]$token, [string]$jtlPath) {
    $argList = @(
        "-n", "-t", $jmx,
        "-JBEARER_TOKEN=$token",
        "-JDURATION=$dur",
        "-JTHREADS_S1=$T1",
        "-JTHREADS_S2=$T2",
        "-JTHREADS_S3=$T3",
        "-JSKU_ID=$SkuId",
        "-JPRODUCT_ID=$ProductId",
        "-l", $jtlPath
    )
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    & jmeter @argList 2>&1 | Out-Null
    $sw.Stop()
    return $sw.Elapsed.TotalSeconds
}

function Parse-Jtl([string]$jtlPath) {
    if (-not (Test-Path $jtlPath)) { return $null }
    $csv = @(Import-Csv $jtlPath)
    $total = $csv.Count
    if ($total -eq 0) { return $null }

    $fail = @($csv | Where-Object { $_.success -eq "false" })
    $failPct = if ($total -gt 0) { [math]::Round($fail.Count * 100.0 / $total, 2) } else { 0 }

    # P95 RT (按 elapsed 升序取第 95 百分位)
    $sorted = @($csv | Sort-Object { [int]$_.elapsed })
    $p95Idx = [int]([math]::Floor($total * 0.95))
    if ($p95Idx -ge $total) { $p95Idx = $total - 1 }
    $p95 = [int]$sorted[$p95Idx].elapsed

    # 平均 RT
    $avg = [math]::Round(($csv | Measure-Object -Property elapsed -Average).Average, 1)

    # QPS = 总样本数 / 时间窗口（秒）
    $min = ($csv | ForEach-Object { [long]$_.timeStamp } | Measure-Object -Minimum).Minimum
    $max = ($csv | ForEach-Object { [long]$_.timeStamp } | Measure-Object -Maximum).Maximum
    $durSec = ($max - $min) / 1000.0
    $qps = if ($durSec -gt 0) { [math]::Round($total / $durSec, 1) } else { 0 }

    # 主要错误类型 (top 3)
    $errTypes = $fail | ForEach-Object {
        if ($_.failureMessage -match "but found '(\d+)'") { $Matches[1] }
        elseif ($_.responseCode -match "Non HTTP") { "ConnErr" }
        else { $_.responseCode }
    } | Group-Object | Sort-Object Count -Descending | Select-Object -First 3 | ForEach-Object { "$($_.Name)=$($_.Count)" }

    return @{
        Total   = $total
        Fail    = $fail.Count
        FailPct = $failPct
        AvgRt   = $avg
        P95     = $p95
        Qps     = $qps
        Errors  = ($errTypes -join ", ")
    }
}

# === 主流程 ===
Write-Host "========== 渐进式容量压测 ==========" -ForegroundColor Cyan
Log "阶梯: $($ScaleFactors -join 'x, ')x | 每级 ${StepDuration}s | 终止阈值: 错误率>${MaxErrorPct}% 或 P95>${MaxP95Ms}ms"
Log "基础配比: S1=$baseT1 (detail) / S2=$baseT2 (stock/lock) / S3=$baseT3 (order/create)"
Log "每级开始前重置 Redis+DB 库存 = $StockReset"

if (-not (Test-Preconditions)) { exit 1 }

$token = Get-Token
Log "Token: $($token.Substring(0, 8))..." "OK"

New-Item -ItemType Directory -Force -Path $resultsDir | Out-Null
"step,scale,total_threads,qps,avg_rt_ms,p95_ms,error_pct,main_errors" | Out-File $summaryCsv -Encoding UTF8

if ($SkipRun) { Log "-SkipRun 指定，预检结束" "INFO"; exit 0 }

$results = @()
$stoppedReason = $null

for ($i = 0; $i -lt $ScaleFactors.Count; $i++) {
    $k = $ScaleFactors[$i]
    $t1 = [int]($baseT1 * $k)
    $t2 = [int]($baseT2 * $k)
    $t3 = [int]($baseT3 * $k)
    $totalThreads = $t1 + $t2 + $t3

    Write-Host ""
    Log "=== 阶梯 $($i + 1)/$($ScaleFactors.Count): 缩放 ${k}x (S1=$t1 / S2=$t2 / S3=$t3 = $totalThreads 线程) ==="

    Reset-Stock

    $jtl = Join-Path $resultsDir "ramp-step-$($i + 1).jtl"
    if (Test-Path $jtl) { Remove-Item $jtl -Force }

    Log "启动 JMeter 持续 ${StepDuration}s ..."
    $elapsed = Invoke-JMeterStep $t1 $t2 $t3 $StepDuration $token $jtl
    Log "JMeter 完成，实际耗时 $([math]::Round($elapsed, 1))s" "OK"

    $stat = Parse-Jtl $jtl
    if ($null -eq $stat) { Log "JTL 解析失败" "ERROR"; break }

    Log "总请求 $($stat.Total) | QPS $($stat.Qps) | 平均RT $($stat.AvgRt)ms | P95 $($stat.P95)ms | 错误率 $($stat.FailPct)%"
    if ($stat.Errors) { Log "  主要错误: $($stat.Errors)" }

    # CSV 汇总（错误列表用分号分隔避免逗号冲突）
    $errCsv = ($stat.Errors -replace ',', ';')
    $csvLine = "$($i + 1),$k,$totalThreads,$($stat.Qps),$($stat.AvgRt),$($stat.P95),$($stat.FailPct),`"$errCsv`""
    Add-Content -Path $summaryCsv -Value $csvLine -Encoding UTF8

    $results += [PSCustomObject]@{
        Step    = $i + 1
        Scale   = "$k" + "x"
        Threads = $totalThreads
        Qps     = $stat.Qps
        AvgRt   = $stat.AvgRt
        P95     = $stat.P95
        FailPct = $stat.FailPct
        Errors  = $stat.Errors
    }

    # 终止判断
    if ($stat.FailPct -ge $MaxErrorPct) { $stoppedReason = "错误率 $($stat.FailPct)% >= ${MaxErrorPct}%"; break }
    if ($stat.P95 -ge $MaxP95Ms) { $stoppedReason = "P95 $($stat.P95)ms >= ${MaxP95Ms}ms"; break }

    # 压测机饱和提示（ConnErr 比例 > 30%）
    if ($stat.Errors -match "ConnErr=(\d+)") {
        $connCount = [int]$Matches[1]
        $connPct = $connCount * 100 / [Math]::Max($stat.Total, 1)
        if ($connPct -gt 30) { Log "压测机可能已饱和 (ConnErr=$connCount 占 $([math]::Round($connPct,1))%)，后续阶梯数据可能不可靠" "WARN" }
    }
}

Write-Host ""
Write-Host "========== 容量测试汇总 ==========" -ForegroundColor Cyan
if ($results.Count -gt 0) {
    $results | Format-Table Step, Scale, Threads, Qps, AvgRt, P95, FailPct, Errors -AutoSize | Out-String | Write-Host
}
if ($stoppedReason) { Log "提前终止: $stoppedReason" "WARN" }
Log "汇总 CSV: $summaryCsv" "OK"
