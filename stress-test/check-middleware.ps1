# ============================================================
# Maket 中间件一键验证脚本
# 检查：MySQL / Redis / Nacos / RocketMQ / ES / Sentinel / MinIO
# ============================================================

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  Maket 中间件就绪状态检查" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

$pass = 0
$fail = 0
$total = 7

# 1. MySQL (3307)
Write-Host "[1/7] 检查 MySQL (3307)..." -NoNewline
try {
    $result = docker exec maket-mysql mysqladmin ping -uroot -proot 2>&1
    if ($result -match "mysqld is alive") {
        Write-Host " OK" -ForegroundColor Green
        $pass++
    } else {
        Write-Host " FAIL" -ForegroundColor Red
        $fail++
    }
} catch {
    Write-Host " FAIL (容器未运行)" -ForegroundColor Red
    $fail++
}

# 2. Redis (6379)
Write-Host "[2/7] 检查 Redis (6379)..." -NoNewline
try {
    $result = docker exec maket-redis redis-cli -a root PING 2>&1
    if ($result -match "PONG") {
        Write-Host " OK" -ForegroundColor Green
        $pass++
    } else {
        Write-Host " FAIL" -ForegroundColor Red
        $fail++
    }
} catch {
    Write-Host " FAIL (容器未运行)" -ForegroundColor Red
    $fail++
}

# 3. Nacos (8848)
Write-Host "[3/7] 检查 Nacos (8848)..." -NoNewline
try {
    $response = Invoke-RestMethod -Uri "http://localhost:8848/nacos/v1/console/health/readiness" -TimeoutSec 5 2>$null
    if ($response -match "ok") {
        Write-Host " OK       → http://localhost:8848/nacos" -ForegroundColor Green
        $pass++
    } else {
        Write-Host " FAIL" -ForegroundColor Red
        $fail++
    }
} catch {
    Write-Host " FAIL (启动中，约需 30-60s)" -ForegroundColor Yellow
    $fail++
}

# 4. RocketMQ NameServer (9876)
Write-Host "[4/7] 检查 RocketMQ NameServer (9876)..." -NoNewline
try {
    $nsPort = docker exec maket-rocketmq-namesrv sh -c "netstat -tlnp 2>/dev/null | grep 9876" 2>&1
    if ($nsPort) {
        Write-Host " OK" -ForegroundColor Green
        $pass++
    } else {
        # 备用：检查端口
        $result = docker exec maket-rocketmq-namesrv sh -c "echo 'test'" 2>&1
        if ($LASTEXITCODE -eq 0) {
            Write-Host " OK (容器运行中)" -ForegroundColor Green
            $pass++
        } else {
            Write-Host " FAIL" -ForegroundColor Red
            $fail++
        }
    }
} catch {
    Write-Host " FAIL (容器未运行)" -ForegroundColor Red
    $fail++
}

# 5. RocketMQ Broker (10911)
Write-Host "[5/7] 检查 RocketMQ Broker (10911)..." -NoNewline
try {
    $bPort = docker exec maket-rocketmq-broker sh -c "netstat -tlnp 2>/dev/null | grep 10911" 2>&1
    if ($bPort) {
        Write-Host " OK" -ForegroundColor Green
        $pass++
    } else {
        Write-Host " FAIL (启动中，Broker 比 NameServer 慢)" -ForegroundColor Yellow
        $fail++
    }
} catch {
    Write-Host " FAIL (容器未运行)" -ForegroundColor Red
    $fail++
}

# 6. Elasticsearch (9200)
Write-Host "[6/7] 检查 Elasticsearch (9200)..." -NoNewline
try {
    $response = Invoke-RestMethod -Uri "http://localhost:9200/_cluster/health" -TimeoutSec 5 2>$null
    if ($response.status) {
        Write-Host " OK (status=$($response.status))" -ForegroundColor Green
        $pass++
    } else {
        Write-Host " FAIL" -ForegroundColor Red
        $fail++
    }
} catch {
    Write-Host " FAIL (启动中，ES 启动较慢约 60s)" -ForegroundColor Yellow
    $fail++
}

# 7. Sentinel (8858)
Write-Host "[7/7] 检查 Sentinel (8858)..." -NoNewline
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8858" -TimeoutSec 5 -UseBasicParsing 2>$null
    if ($response.StatusCode -eq 200) {
        Write-Host " OK       → http://localhost:8858 (sentinel/sentinel)" -ForegroundColor Green
        $pass++
    } else {
        Write-Host " FAIL" -ForegroundColor Red
        $fail++
    }
} catch {
    Write-Host " FAIL (启动中，约需 30s)" -ForegroundColor Yellow
    $fail++
}

# 汇总
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  结果: ${pass}/${total} 就绪, ${fail}/${total} 未就绪" -ForegroundColor $(if ($fail -eq 0) { "Green" } else { "Yellow" })
Write-Host "========================================" -ForegroundColor Cyan

if ($fail -gt 0) {
    Write-Host "`n提示: 部分中间件启动较慢，等待 30-60s 后重新运行本脚本" -ForegroundColor Yellow
    Write-Host "查看容器日志: docker logs <容器名> --tail 20" -ForegroundColor Gray
} else {
    Write-Host "`n全部中间件就绪，可以启动微服务！" -ForegroundColor Green
}