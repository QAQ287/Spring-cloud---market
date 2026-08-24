package com.maket.search.service;

import cn.hutool.core.util.StrUtil;
import com.maket.common.constant.RedisKeyConst;
import com.maket.common.utils.RedisUtil;
import com.maket.search.document.ProductDocument;
import com.maket.search.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.*;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 搜索服务实现（Elasticsearch）
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "spring.elasticsearch", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SearchService implements SearchServiceInterface {

    private final ProductRepository productRepository;
    private final ElasticsearchOperations esOperations;
    private final RedisUtil redisUtil;

    // ====== 性能埋点（仅用于压测验证 ES RT，可移除） ======
    private static final AtomicLong SEARCH_COUNT = new AtomicLong();
    private static final AtomicLong SEARCH_TOTAL_MS = new AtomicLong();
    private static final AtomicLong SEARCH_MAX_MS = new AtomicLong();
    private static final AtomicLong SUGGEST_COUNT = new AtomicLong();
    private static final AtomicLong SUGGEST_TOTAL_MS = new AtomicLong();

    public Map<String, Object> getSearchStats() {
        long count = SEARCH_COUNT.get();
        long totalMs = SEARCH_TOTAL_MS.get();
        long avgMs = count == 0 ? 0 : totalMs / count;
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("searchCount", count);
        stats.put("totalMs", totalMs);
        stats.put("avgMs", avgMs);
        stats.put("maxMs", SEARCH_MAX_MS.get());
        stats.put("suggestCount", SUGGEST_COUNT.get());
        stats.put("suggestAvgMs", SUGGEST_COUNT.get() == 0 ? 0 : SUGGEST_TOTAL_MS.get() / SUGGEST_COUNT.get());
        return stats;
    }

    /**
     * 全文搜索商品
     */
    @Override
    public Map<String, Object> search(String keyword, Long categoryId, String sort,
                                       int page, int size) {
        NativeQueryBuilder queryBuilder = NativeQuery.builder()
                .withPageable(PageRequest.of(page - 1, size));

        // 构建查询条件
        BoolQuery.Builder boolBuilder = new BoolQuery.Builder();
        boolBuilder.must(m -> m.term(t -> t.field("status").value(1)));

        if (StrUtil.isNotBlank(keyword)) {
            boolBuilder.must(m -> m.multiMatch(mm -> mm
                    .fields("name^3", "subtitle", "categoryName")
                    .query(keyword)));
        }
        if (categoryId != null) {
            boolBuilder.filter(f -> f.term(t -> t.field("categoryId").value(categoryId)));
        }
        queryBuilder.withQuery(q -> q.bool(boolBuilder.build()));

        // 排序
        if ("sales".equals(sort)) {
            queryBuilder.withSort(s -> s.field(f -> f.field("sales").order(SortOrder.Desc)));
        } else if ("price_asc".equals(sort)) {
            queryBuilder.withSort(s -> s.field(f -> f.field("price").order(SortOrder.Asc)));
        } else if ("price_desc".equals(sort)) {
            queryBuilder.withSort(s -> s.field(f -> f.field("price").order(SortOrder.Desc)));
        } else if ("new".equals(sort)) {
            queryBuilder.withSort(s -> s.field(f -> f.field("createTime").order(SortOrder.Desc)));
        } else {
            queryBuilder.withSort(s -> s.score(sc -> sc.order(SortOrder.Desc)));
        }

        Query query = queryBuilder.build();
        long t0 = System.currentTimeMillis();
        SearchHits<ProductDocument> hits = esOperations.search(query, ProductDocument.class);
        long cost = System.currentTimeMillis() - t0;
        SEARCH_COUNT.incrementAndGet();
        SEARCH_TOTAL_MS.addAndGet(cost);
        SEARCH_MAX_MS.accumulateAndGet(cost, Math::max);
        if (cost > 100) {
            log.warn("ES search slow, cost={}ms, keyword={}", cost, keyword);
        } else {
            log.info("ES search cost={}ms, keyword={}", cost, keyword);
        }

        // 记录搜索热词
        if (StrUtil.isNotBlank(keyword)) {
            recordHotKeyword(keyword);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("total", hits.getTotalHits());
        result.put("records", hits.getSearchHits().stream()
                .map(h -> h.getContent())
                .collect(Collectors.toList()));
        // aggregations对象无法被Jackson序列化，转换为简单Map结构
        result.put("aggregations", null);
        return result;
    }

    /**
     * 搜索联想/自动补全
     */
    @Override
    public List<String> suggest(String prefix) {
        if (StrUtil.isBlank(prefix)) return Collections.emptyList();

        NativeQuery query = NativeQuery.builder()
                .withQuery(q -> q.matchPhrasePrefix(m -> m
                        .field("name")
                        .query(prefix)
                        .maxExpansions(10)))
                .withPageable(PageRequest.of(0, 10))
                .build();

        long t0 = System.currentTimeMillis();
        SearchHits<ProductDocument> hits = esOperations.search(query, ProductDocument.class);
        long cost = System.currentTimeMillis() - t0;
        SUGGEST_COUNT.incrementAndGet();
        SUGGEST_TOTAL_MS.addAndGet(cost);
        log.info("ES suggest cost={}ms, prefix={}", cost, prefix);
        return hits.getSearchHits().stream()
                .map(h -> h.getContent().getName())
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 获取热搜词
     */
    @Override
    public List<String> getHotKeywords() {
        String cacheStr = redisUtil.get(RedisKeyConst.HOT_SEARCH);
        if (StrUtil.isNotBlank(cacheStr)) {
            return Arrays.asList(cacheStr.split(","));
        }
        return List.of("手机", "iPhone", "华为", "笔记本", "空调", "冰箱");
    }

    /**
     * 记录热搜词
     */
    private void recordHotKeyword(String keyword) {
        // 简单实现：存入Redis有序集合
        // 生产环境应使用更复杂的统计方案
        redisUtil.set(RedisKeyConst.HOT_SEARCH + ":" + keyword,
                String.valueOf(System.currentTimeMillis()), 7, TimeUnit.DAYS);
    }

    /**
     * 同步商品到ES
     */
    public void syncProduct(ProductDocument doc) {
        productRepository.save(doc);
        log.info("同步商品到ES成功, id={}", doc.getId());
    }

    /**
     * 批量同步
     */
    public void batchSync(List<ProductDocument> docs) {
        productRepository.saveAll(docs);
        log.info("批量同步商品到ES成功, count={}", docs.size());
    }

    /**
     * 删除商品文档
     */
    public void deleteProduct(Long id) {
        productRepository.deleteById(id);
    }
}
