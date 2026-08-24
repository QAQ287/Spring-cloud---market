# ============================================================
# 批量生成 ES 测试数据：10 万条商品文档
# 用法: powershell -ExecutionPolicy Bypass -File .\generate-es-data.ps1 -Count 100000
# ============================================================
param(
    [int]$Count = 100000,
    [string]$EsUrl = "http://localhost:9200",
    [string]$IndexName = "product_index",
    [int]$BatchSize = 2000
)

$ErrorActionPreference = "Stop"
$root = "d:\Data\IdeaData\Maket\SpringcloudMaket"
$outDir = "$root\stress-test\results"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$brands = @("华为", "小米", "Apple", "OPPO", "vivo", "三星", "联想", "戴尔", "惠普", "索尼")
$categories = @(
    @{id=1; name="手机"},
    @{id=2; name="笔记本"},
    @{id=3; name="耳机"},
    @{id=4; name="平板"},
    @{id=5; name="智能穿戴"},
    @{id=6; name="家电"},
    @{id=7; name="相机"},
    @{id=8; name="配件"}
)
$nouns = @("Pro", "Max", "Plus", "Lite", "Ultra", "Mini", "SE", "X", "Z", "Note", "Air", "Book", "Pad", "Watch", "Buds", "Fit")
$adjs = @("旗舰", "经典", "新款", "热销", "尊享", "高清", "轻薄", "长续航", "高速", "强芯")

Write-Host "[$(Get-Date -Format HH:mm:ss)] 开始生成 $Count 条 ES 文档，每批 $BatchSize ..." -ForegroundColor Cyan

# 准备临时文件（ES bulk API 要求 NDJSON 格式）
$bulkFile = "$outDir\es-bulk.json"
if (Test-Path $bulkFile) { Remove-Item $bulkFile -Force }

$sw = [System.Diagnostics.Stopwatch]::StartNew()
$written = 0

# 生成 + 直接写入文件（避免内存爆炸）
$stream = [System.IO.StreamWriter]::new($bulkFile, $false, [System.Text.Encoding]::UTF8)
try {
    for ($i = 1; $i -le $Count; $i++) {
        $cat = $categories[$i % $categories.Length]
        $brand = $brands[$i % $brands.Length]
        $noun = $nouns[$i % $nouns.Length]
        $adj = $adjs[$i % $adjs.Length]
        $name = "$brand $adj $cat.name $noun $i"
        $subtitle = "$adj $cat.name - $brand 原装正品，价格优惠，质量保证，型号 $i"
        $price = [math]::Round(99.0 + ($i % 9000), 2)
        $sales = ($i * 7) % 100000
        $status = 1
        $isRecommend = if ($i % 10 -eq 0) { 1 } else { 0 }
        $createTime = "2025-08-01T10:00:00.000"
        $updateTime = "2026-08-20T10:00:00.000"
        $mainImage = "https://cdn.maket.com/img/product_$i.jpg"
        $storeName = "Maket旗舰店"
        $brandName = $brand
        $catName = $cat.name

        # bulk API 行1: action header
        $header = "{""index"":{""_index"":""$IndexName"",""_id"":""$i""}}"
        # bulk API 行2: document
        $doc = "{""id"":$i,""name"":""$name"",""subtitle"":""$subtitle"",""categoryId"":$($cat.id),""categoryName"":""$catName"",""brandId"":$($i % 10 + 1),""brandName"":""$brandName"",""storeId"":1,""storeName"":""$storeName"",""mainImage"":""$mainImage"",""price"":$price,""sales"":$sales,""status"":$status,""isRecommend"":$isRecommend,""createTime"":""$createTime"",""updateTime"":""$updateTime""}"
        $stream.WriteLine($header)
        $stream.WriteLine($doc)
        $written++

        if ($written % 20000 -eq 0) {
            Write-Host "  已生成 $written / $Count ..." -ForegroundColor Gray
        }
    }
} finally {
    $stream.Close()
    $stream.Dispose()
}

$sw.Stop()
$fileSize = [math]::Round((Get-Item $bulkFile).Length / 1MB, 1)
Write-Host "[$(Get-Date -Format HH:mm:ss)] 生成完成: $written 条, 文件 $fileSize MB, 耗时 $([math]::Round($sw.Elapsed.TotalSeconds,1))s" -ForegroundColor Green

# 分批导入 ES
Write-Host "[$(Get-Date -Format HH:mm:ss)] 开始导入 ES（每批 $BatchSize 条）..." -ForegroundColor Cyan
$sw2 = [System.Diagnostics.Stopwatch]::StartNew()
$totalBatches = [math]::Ceiling($Count / $BatchSize)
$success = 0
$failed = 0

$allLines = Get-Content $bulkFile -Encoding UTF8
for ($b = 0; $b -lt $totalBatches; $b++) {
    $start = $b * $BatchSize * 2
    $end = [math]::Min(($b + 1) * $BatchSize * 2, $allLines.Length)
    $batchLines = $allLines[$start..($end - 1)]
    $batchJson = $batchLines -join "`n"

    try {
        $resp = docker exec -i maket-es curl -s -X POST "$EsUrl/_bulk?refresh=false" `
            -H "Content-Type: application/x-ndjson" `
            --data-binary "@-" <<< $batchJson 2>&1
        # 解析 errors 字段
        if ($resp -match '"errors":false') {
            $success += $BatchSize
        } elseif ($resp -match '"errors":true') {
            $failed += $BatchSize
            Write-Host "  批 $b 部分失败: $($resp.Substring(0, [math]::Min(200, $resp.Length)))" -ForegroundColor Yellow
        } else {
            # 通过文件中转避免 PowerShell 管道问题
            $batchFile = "$outDir\es-batch-$b.json"
            $batchLines | Out-File -FilePath $batchFile -Encoding UTF8 -NoNewline
            $resp = Get-Content $batchFile -Raw -Encoding UTF8 | docker exec -i maket-es curl -s -X POST "$EsUrl/_bulk" `
                -H "Content-Type: application/x-ndjson" `
                --data-binary "@-"
            if ($resp -match '"errors":false') {
                $success += $BatchSize
            } else {
                $failed += $BatchSize
            }
            Remove-Item $batchFile -Force -ErrorAction SilentlyContinue
        }
    } catch {
        Write-Host "  批 $b 异常: $($_.Exception.Message)" -ForegroundColor Red
        $failed += $BatchSize
    }

    if (($b + 1) % 10 -eq 0) {
        Write-Host "  批 $($b + 1) / $totalBatches 完成" -ForegroundColor Gray
    }
}

$sw2.Stop()
Write-Host "[$(Get-Date -Format HH:mm:ss)] 导入完成: 成功 $success / 失败 $failed, 耗时 $([math]::Round($sw2.Elapsed.TotalSeconds,1))s" -ForegroundColor Green

# 等待 ES 索引刷新
Start-Sleep -Seconds 2
$count = docker exec maket-es curl -s "$EsUrl/$IndexName/_count"
Write-Host "[$(Get-Date -Format HH:mm:ss)] ES 索引文档数: $count" -ForegroundColor Cyan
