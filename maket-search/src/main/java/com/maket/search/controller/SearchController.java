package com.maket.search.controller;

import com.maket.common.result.R;
import com.maket.search.service.SearchServiceInterface;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "搜索管理")
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchServiceInterface searchService;

    @Operation(summary = "商品搜索")
    @GetMapping
    public R<Map<String, Object>> search(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "sort", defaultValue = "default") String sort,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        return R.ok(searchService.search(keyword, categoryId, sort, page, size));
    }

    @Operation(summary = "搜索联想")
    @GetMapping("/suggest")
    public R<List<String>> suggest(@RequestParam("prefix") String prefix) {
        return R.ok(searchService.suggest(prefix));
    }

    @Operation(summary = "热搜词")
    @GetMapping("/hot")
    public R<List<String>> getHotKeywords() {
        return R.ok(searchService.getHotKeywords());
    }

    @Operation(summary = "ES 检索 RT 统计（压测埋点）")
    @GetMapping("/stats")
    public R<Map<String, Object>> getSearchStats() {
        return R.ok(searchService.getSearchStats());
    }
}
