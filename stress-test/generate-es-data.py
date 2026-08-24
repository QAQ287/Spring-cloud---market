"""
批量生成并导入 ES 测试数据。
用法：python generate-es-data.py --count 100000
"""
import argparse
import json
import random
import time
import urllib.request
import urllib.error
import sys

BRANDS = ["华为", "小米", "Apple", "OPPO", "vivo", "三星", "联想", "戴尔", "惠普", "索尼"]
CATEGORIES = [
    (1, "手机"), (2, "笔记本"), (3, "耳机"), (4, "平板"),
    (5, "智能穿戴"), (6, "家电"), (7, "相机"), (8, "配件"),
]
NOUNS = ["Pro", "Max", "Plus", "Lite", "Ultra", "Mini", "SE", "X", "Z", "Note",
         "Air", "Book", "Pad", "Watch", "Buds", "Fit"]
ADJS = ["旗舰", "经典", "新款", "热销", "尊享", "高清", "轻薄", "长续航", "高速", "强芯"]

def gen_doc(i: int) -> dict:
    cat = CATEGORIES[i % len(CATEGORIES)]
    brand = BRANDS[i % len(BRANDS)]
    noun = NOUNS[i % len(NOUNS)]
    adj = ADJS[i % len(ADJS)]
    cat_id, cat_name = cat
    name = f"{brand} {adj} {cat_name} {noun} {i}"
    subtitle = f"{adj} {cat_name} - {brand} 原装正品，价格优惠，质量保证，型号 {i}"
    price = round(99.0 + (i % 9000), 2)
    sales = (i * 7) % 100000
    return {
        "id": i,
        "name": name,
        "subtitle": subtitle,
        "categoryId": cat_id,
        "categoryName": cat_name,
        "brandId": (i % 10) + 1,
        "brandName": brand,
        "storeId": 1,
        "storeName": "Maket旗舰店",
        "mainImage": f"https://cdn.maket.com/img/product_{i}.jpg",
        "price": price,
        "sales": sales,
        "status": 1,
        "isRecommend": 1 if i % 10 == 0 else 0,
        "createTime": "2025-08-01T10:00:00.000",
        "updateTime": "2026-08-20T10:00:00.000",
    }

def bulk_import(es_url: str, index: str, count: int, batch: int = 2000) -> tuple[int, int]:
    """分批生成并导入，返回 (success, failed)"""
    success = 0
    failed = 0
    total_batches = (count + batch - 1) // batch
    t0 = time.time()

    for b in range(total_batches):
        start = b * batch + 1
        end = min((b + 1) * batch, count)
        lines = []
        for i in range(start, end + 1):
            doc = gen_doc(i)
            lines.append(json.dumps({"index": {"_index": index, "_id": i}}, ensure_ascii=False))
            lines.append(json.dumps(doc, ensure_ascii=False))
        body = "\n".join(lines) + "\n"
        body_bytes = body.encode("utf-8")

        url = f"{es_url}/_bulk?refresh=false"
        req = urllib.request.Request(
            url,
            data=body_bytes,
            headers={"Content-Type": "application/x-ndjson"},
            method="POST",
        )
        try:
            with urllib.request.urlopen(req, timeout=60) as resp:
                result = json.loads(resp.read().decode("utf-8"))
                if result.get("errors"):
                    failed_items = [it for it in result.get("items", []) if it.get("index", {}).get("error")]
                    failed += len(failed_items)
                    success += (end - start + 1 - len(failed_items))
                    if failed_items[:1]:
                        print(f"  批 {b+1} 部分失败: {failed_items[0]}", file=sys.stderr)
                else:
                    success += (end - start + 1)
        except urllib.error.URLError as e:
            failed += (end - start + 1)
            print(f"  批 {b+1} 网络异常: {e}", file=sys.stderr)

        if (b + 1) % 10 == 0 or b + 1 == total_batches:
            elapsed = time.time() - t0
            rate = success / elapsed if elapsed > 0 else 0
            print(f"  批 {b+1}/{total_batches} 完成, 累计 {success} 条, 速率 {rate:.0f} docs/s, 耗时 {elapsed:.1f}s")

    return success, failed

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--count", type=int, default=100000)
    parser.add_argument("--es-url", default="http://localhost:9200")
    parser.add_argument("--index", default="product_index")
    parser.add_argument("--batch", type=int, default=2000)
    args = parser.parse_args()

    print(f"[{time.strftime('%H:%M:%S')}] 开始生成并导入 {args.count} 条 ES 文档...")
    success, failed = bulk_import(args.es_url, args.index, args.count, args.batch)
    print(f"[{time.strftime('%H:%M:%S')}] 完成: 成功 {success} / 失败 {failed}")

    # 等待索引刷新并查询总数
    import time as t
    t.sleep(2)
    try:
        with urllib.request.urlopen(f"{args.es_url}/{args.index}/_count", timeout=10) as resp:
            count_result = json.loads(resp.read().decode("utf-8"))
            print(f"[{time.strftime('%H:%M:%S')}] ES 索引 {args.index} 文档总数: {count_result.get('count')}")
    except Exception as e:
        print(f"查询总数失败: {e}", file=sys.stderr)

if __name__ == "__main__":
    main()
