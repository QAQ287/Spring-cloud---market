# ============================================================
# Maket 压测执行脚本（带详细前后日志）
# 用法:
#   .\run-stress-test.ps1 -Token "xxx"            # 完整压测
#   .\run-stress-test.ps1 -Token "xxx" -SkipRun   # 仅预检，不压测
# ============================================================
param(
    [string]$Token = "c0f7a7ae-177e-4a1f-a52e-0419c402e60b",
    [string]$Username = "merchant1",
    [string]$Password = "123456",
    [string]$JmeterBin = "D:\develop\apache-jmeter-5.6.3\bin\jmeter.bat",
    [int]$Duration = 300,
    [long]$SkuId = 2070182185052831745,
    [long]$ProductId = 2070182184922808322,
    [double]$Scale = 2.0,
    [switch]$SkipRun
)

$ErrorActionPreference = "Continue"
$root = "d:\Data\IdeaData\Maket\SpringcloudMaket"
$jmx  = "$root\stress-test\maket-stress-test.jmx"
$jtl  = "$root\stress-test\results\result.jtl"
$report = "$root\stress-test\reports"

function Log([string]$msg, [string]$level = "INFO") {
    Write-Host ("[{0}] [{1}] {2}" -f (Get-Date -Format "HH:mm:ss"), $level.PadRight(5), $msg) -ForegroundColor $(switch ($level) { "ERROR" { "Red" } "WARN" { "Yellow" } "OK" { "Green" } default { "Gray" } })
}

function Section([string]$title) {
    Write-Host "`n========== $title ==========" -ForegroundColor Cyan
}

# ---------- 0. 启动信息 ----------
Section "压测启动信息"
Log "脚本目录   : $root"
Log "压测脚本   : $jmx"
Log "结果文件   : $jtl"
Log "HTML报告   : $report"
Log "Token      : $($Token.Substring(0,8))...（已脱敏）"

# ---------- 1. 环境自检 ----------
Section "1/6 环境自检"
Log "检查 Java ..."
$javaOut = (& java -version 2>&1 | Out-String).Trim()
if ($javaOut -match 'version "([\d\.]+)') {
    Log "Java: $($javaOut.Split("`n")[0])" "OK"
    $v = $Matches[1]
    $major = if ($v -match '^1\.(\d+)') { [int]$Matches[1] } else { [int]($v.Split('.')[0]) }
    if ($major -lt 8) { Log "Java 版本过低（$v），JMeter 5.6 需要 8+" "ERROR"; exit 1 }
} else {
    Log "Java 不可用: $javaOut" "ERROR"; exit 1
}

Log "检查 JMeter ..."
if (Test-Path $JmeterBin) { Log "JMeter: $JmeterBin" "OK" } else { Log "JMeter 不存在: $JmeterBin" "ERROR"; exit 1 }

Log "检查 JMX ..."
if (Test-Path $jmx) { Log "JMX 存在" "OK" } else { Log "JMX 不存在: $jmx" "ERROR"; exit 1 }

Log "检查 JAVA_HOME ..."
if ($env:JAVA_HOME -and (Test-Path "$($env:JAVA_HOME)\bin\java.exe")) {
    Log "JAVA_HOME: $env:JAVA_HOME" "OK"
} else {
    Log "JAVA_HOME 未设置或无效，当前终端可能无法启动 JMeter（若后续失败，先执行: `$env:JAVA_HOME='D:\develop\jdk\ms-17.0.19'）" "WARN"
}

# ---------- 2. 基础设施检查 ----------
Section "2/6 基础设施检查"
foreach ($name in @("maket-mysql", "maket-redis", "maket-nacos", "maket-rocketmq-namesrv", "maket-rocketmq-broker", "maket-es")) {
    $state = docker inspect -f "{{.State.Status}}" $name 2>$null
    if ($state -eq "running") { Log "容器 $name : running" "OK" }
    else { Log "容器 $name : $state（未运行）" "ERROR" }
}

# ---------- 3. 微服务端口检查 ----------
Section "3/6 微服务端口检查"
$services = @(@(8080,"gateway"), @(8081,"auth"), @(8083,"product"), @(8086,"order"), @(8087,"pay"))
$allUp = $true
foreach ($s in $services) {
    $c = Get-NetTCPConnection -LocalPort $s[0] -State Listen -ErrorAction SilentlyContinue
    if ($c) { Log ("{0,-8} 端口 {1} : UP" -f $s[1], $s[0]) "OK" }
    else { Log ("{0,-8} 端口 {1} : DOWN" -f $s[1], $s[0]) "ERROR"; $allUp = $false }
}
if (-not $allUp) {
    Log "有微服务未启动，网关路由将 404。请先在 IDEA 启动全部服务" "ERROR"
    if (-not $SkipRun) { exit 1 }
}

# ---------- 4. Token 有效性 + 冒烟请求 ----------
Section "4/6 Token 校验与冒烟请求"
Log "通过网关登录验证账号可用性 ..."
try {
    $login = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" -Method POST `
        -ContentType "application/json" `
        -Body (('{{"username":"{0}","password":"{1}"}}' -f $Username, $Password)) -TimeoutSec 10
    if ($login.code -eq 200) {
        Log "登录成功，服务端返回新 Token: $($login.data.token.Substring(0,8))..." "OK"
        if ($login.data.token -ne $Token) {
            Log "服务端 Token 与传入 Token 不一致，自动改用新 Token" "WARN"
            $Token = $login.data.token
        }
    } else { Log "登录失败: code=$($login.code) msg=$($login.msg)" "ERROR" }
} catch { Log "登录请求异常: $($_.Exception.Message)" "ERROR" }

Log "冒烟请求 GET /api/product/detail/$ProductId（验证网关->product 链路）..."
try {
    $smoke = Invoke-WebRequest -Uri "http://localhost:8080/api/product/detail/$ProductId" `
        -Headers @{ Authorization = "Bearer $Token" } -TimeoutSec 10 -UseBasicParsing
    Log "冒烟请求 HTTP $($smoke.StatusCode)，响应 $($smoke.Content.Length) 字节" "OK"
} catch {
    Log "冒烟请求失败: $($_.Exception.Message)（商品接口可能无需鉴权或 ID 不存在，非致命）" "WARN"
}

# ---------- 5. Redis 库存基线 ----------
Section "5/6 Redis 库存基线"
$stockKey = "product:stock:$SkuId"
# 注意：服务使用 Redis DB 10（application.yml: database: 10），redis-cli 必须加 -n 10
$stockBefore = docker exec maket-redis redis-cli -a root -n 10 GET $stockKey 2>$null
if ($stockBefore -match '^\d+$') {
    Log "库存键 $stockKey (DB10) = $stockBefore（压测前基线）" "OK"
} else {
    Log "库存键 $stockKey (DB10) 不存在或非数字: '$stockBefore'，自动预热为 100000" "WARN"
    docker exec maket-redis redis-cli -a root -n 10 SET $stockKey 100000 2>$null | Out-Null
    Log "已自动预热 $stockKey (DB10) = 100000" "OK"
    $stockBefore = 100000
}

if ($SkipRun) { Log "指定了 -SkipRun，预检结束，不执行压测" "INFO"; exit 0 }

# ---------- 6. 执行压测 ----------
Section "6/6 执行压测"
Log "清理旧结果 ..."
foreach ($f in @($jtl, $report)) {
    if (Test-Path $f) {
        Remove-Item $f -Recurse -Force -ErrorAction SilentlyContinue
        Log "已删除: $f"
    }
}
New-Item -ItemType Directory -Force -Path (Split-Path $jtl) | Out-Null

$t1 = [int](100 * $Scale)
$t2 = [int](200 * $Scale)
$t3 = [int](80 * $Scale)
$totalThreads = $t1 + $t2 + $t3

Log "启动 JMeter（非 GUI 模式），持续 $Duration 秒 ..."
Log "并发配比: S1=$t1 (detail) / S2=$t2 (stock/lock) / S3=$t3 (order/create) = $totalThreads 线程（Scale=${Scale}x）"
Log "命令: jmeter -n -t maket-stress-test.jmx -JBEARER_TOKEN=*** -JDURATION=$Duration -JTHREADS_S1=$t1 -JTHREADS_S2=$t2 -JTHREADS_S3=$t3 -l result.jtl -e -o reports"
$sw = [System.Diagnostics.Stopwatch]::StartNew()

& $JmeterBin -n -t $jmx "-JBEARER_TOKEN=$Token" "-JDURATION=$Duration" "-JTHREADS_S1=$t1" "-JTHREADS_S2=$t2" "-JTHREADS_S3=$t3" "-JSKU_ID=$SkuId" "-JPRODUCT_ID=$ProductId" -l $jtl -e -o $report 2>&1 | Tee-Object -Variable jmeterOut | ForEach-Object {
    $line = $_.ToString()
    if ($line -match "summary\+|ERROR|Error|Exception") { Log $line }
}
$sw.Stop()
# 双保险取退出码：优先解析 jmeter.bat 输出的 errorlevel=N（管道后 $LASTEXITCODE 在 PS5.1 不可靠）
$jmeterExit = $LASTEXITCODE
if ("$jmeterOut" -match 'errorlevel=(\d+)') { $jmeterExit = [int]$Matches[1] }
# 存档完整控制台输出，便于事后排查
"$jmeterOut" | Out-File "$root\stress-test\results\jmeter-console.log" -Encoding UTF8
Log "JMeter 完整控制台日志: stress-test\results\jmeter-console.log"

Write-Host "`n========== 压测结果分析 ==========" -ForegroundColor Cyan
if ($jmeterExit -eq 0) { Log "JMeter 退出码: 0（正常结束），耗时 $([math]::Round($sw.Elapsed.TotalMinutes,1)) 分钟" "OK" }
else { Log "JMeter 退出码: $jmeterExit（异常！查看上方 ERROR 行）" "ERROR" }

if (Test-Path $jtl) {
    # 注意：JTL 中断言失败消息是多行文本（带内嵌换行），不能按物理行数统计请求数，
    # 必须用 Import-Csv 解析后的样本数做分母，否则错误率会被严重低估
    $csv = @(Import-Csv $jtl)
    $total = $csv.Count
    Log "总请求数: $total"
    $fail = @($csv | Where-Object { $_.success -eq "false" })
    Log "失败请求数: $($fail.Count)（失败率 $([math]::Round($fail.Count / [math]::Max($total,1) * 100, 2))%）" $(if ($fail.Count -eq 0) { "OK" } else { "WARN" })
    if ($fail.Count -gt 0) {
        $fail | Group-Object responseCode | Sort-Object Count -Descending | Select-Object -First 5 | ForEach-Object {
            Log "  HTTP $($_.Name) x $($_.Count) 次"
        }
        $fail | Group-Object label | Sort-Object Count -Descending | Select-Object -First 3 | ForEach-Object {
            Log "  失败接口: $($_.Name) x $($_.Count) 次" "WARN"
        }
    }
    $avgRt = ($csv | Measure-Object -Property elapsed -Average).Average
    $p95 = ($csv | Sort-Object { [int]$_.elapsed } | Select-Object -Index ([int]([math]::Floor($total * 0.95)))).elapsed
    Log "平均 RT: $([math]::Round($avgRt,1)) ms | P95 RT: $p95 ms"
} else {
    Log "结果文件未生成: $jtl" "ERROR"
}

$stockAfter = docker exec maket-redis redis-cli -a root -n 10 GET $stockKey 2>$null
if ($stockAfter -match '^\d+$') {
    $delta = [long]$stockBefore - [long]$stockAfter
    Log "库存键 $stockKey : $stockBefore -> $stockAfter （压测共扣减 $delta 件）" "INFO"
} else { Log "压测后库存键读取失败: '$stockAfter'" "WARN" }

if (Test-Path "$report\index.html") {
    Log "HTML 报告已生成: $report\index.html" "OK"
    Log "浏览器打开查看: file:///$($report -replace '\\','/')/index.html"
} else { Log "HTML 报告未生成（JMeter 可能异常退出）" "WARN" }

Write-Host "`n========== 结束 ==========" -ForegroundColor Cyan
exit $jmeterExit
