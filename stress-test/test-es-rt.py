"""测试 ES 检索 RT：使用 docker exec curl 避免 PowerShell 编码问题。"""
import subprocess
import json
import time
import statistics

# 测试不同关键词的 RT
QUERIES = [
    ("短中文", {"size": 20, "query": {"match": {"name": "手机"}}}),
    ("品牌名", {"size": 20, "query": {"match": {"name": "华为"}}}),
    ("多字段匹配", {"size": 20, "query": {"multi_match": {"fields": ["name^3", "subtitle", "categoryName"], "query": "小米笔记本"}}}),
    ("组合查询（带过滤）", {
        "size": 20,
        "query": {
            "bool": {
                "must": [{"term": {"status": 1}}, {"multi_match": {"fields": ["name^3", "subtitle"], "query": "笔记本"}}],
                "filter": [{"term": {"categoryId": 2}}]
            }
        },
        "sort": [{"_score": "desc"}]
    }),
    ("短语前缀（suggest）", {"size": 10, "query": {"match_phrase_prefix": {"name": {"query": "苹", "max_expansions": 10}}}}),
]

def run_query(query: dict) -> tuple[int, int]:
    body = json.dumps(query, ensure_ascii=False)
    # 通过 docker exec + stdin 传递 UTF-8 body
    proc = subprocess.run(
        ["docker", "exec", "-i", "maket-es", "curl", "-s", "-X", "POST",
         "http://localhost:9200/product_index/_search",
         "-H", "Content-Type: application/json",
         "--data-binary", "@-"],
        input=body.encode("utf-8"),
        capture_output=True,
        timeout=30,
    )
    result = json.loads(proc.stdout.decode("utf-8"))
    took_ms = result.get("took", 0)
    hits = result.get("hits", {}).get("total", {}).get("value", 0)
    return took_ms, hits

print(f"{'场景':<20} {'RT min(ms)':>12} {'RT max(ms)':>12} {'RT avg(ms)':>12} {'RT p95(ms)':>12} {'hits':>8}")
print("-" * 80)

for name, query in QUERIES:
    rts = []
    last_hits = 0
    # 跑 30 次，预热 5 次
    for i in range(30):
        took, hits = run_query(query)
        rts.append(took)
        last_hits = hits
    # 去掉前 5 次预热
    rts_valid = rts[5:]
    rts_sorted = sorted(rts_valid)
    p95_idx = int(len(rts_sorted) * 0.95)
    print(f"{name:<20} {min(rts_valid):>12} {max(rts_valid):>12} {statistics.mean(rts_valid):>12.1f} {rts_sorted[p95_idx]:>12} {last_hits:>8}")
