package com.maket.search.service;

import java.util.List;
import java.util.Map;

/**
 * 搜索服务接口
 */
public interface SearchServiceInterface {

    Map<String, Object> search(String keyword, Long categoryId, String sort,
                                int page, int size);

    List<String> suggest(String prefix);

    List<String> getHotKeywords();

    default Map<String, Object> getSearchStats() {
        return Map.of();
    }
}
