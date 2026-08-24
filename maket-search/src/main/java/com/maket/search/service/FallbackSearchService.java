package com.maket.search.service;

import cn.hutool.core.util.StrUtil;
import com.maket.common.constant.RedisKeyConst;
import com.maket.common.utils.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 搜索服务降级实现（Elasticsearch不可用时使用）
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "spring.elasticsearch", name = "enabled", havingValue = "false")
public class FallbackSearchService implements SearchServiceInterface {

    private final RedisUtil redisUtil;

    /**
     * 降级搜索：返回空结果
     */
    public Map<String, Object> search(String keyword, Long categoryId, String sort,
                                       int page, int size) {
        log.warn("Elasticsearch not available, returning empty search results");
        Map<String, Object> result = new HashMap<>();
        result.put("total", 0);
        result.put("records", Collections.emptyList());
        result.put("aggregations", null);
        return result;
    }

    /**
     * 降级联想：返回空列表
     */
    public List<String> suggest(String prefix) {
        log.warn("Elasticsearch not available, returning empty suggestions");
        return Collections.emptyList();
    }

    /**
     * 热搜词（仍可从Redis获取）
     */
    public List<String> getHotKeywords() {
        String cacheStr = redisUtil.get(RedisKeyConst.HOT_SEARCH);
        if (StrUtil.isNotBlank(cacheStr)) {
            return Arrays.asList(cacheStr.split(","));
        }
        return List.of("手机", "笔记本", "耳机", "衣服", "零食", "化妆品");
    }
}
