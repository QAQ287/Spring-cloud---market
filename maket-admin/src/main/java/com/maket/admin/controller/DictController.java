package com.maket.admin.controller;

import com.maket.admin.entity.SysDict;
import com.maket.admin.service.DictService;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "字典管理")
@RestController
@RequestMapping("/admin/dict")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    @Operation(summary = "字典列表")
    @GetMapping("/list")
    public R<List<SysDict>> getDictList(@RequestParam(value = "dictCode", required = false) String dictCode) {
        return R.ok(dictService.getDictList(dictCode));
    }

    @Operation(summary = "字典项列表（供下拉框使用）")
    @GetMapping("/items/{dictCode}")
    public R<List<SysDict>> getDictItems(@PathVariable String dictCode) {
        return R.ok(dictService.getDictItems(dictCode));
    }

    @Operation(summary = "字典详情")
    @GetMapping("/{id}")
    public R<SysDict> getDictById(@PathVariable Long id) {
        return R.ok(dictService.getDictById(id));
    }

    @Operation(summary = "创建字典")
    @PostMapping
    public R<Void> createDict(@RequestBody SysDict dict) {
        dictService.createDict(dict);
        return R.ok();
    }

    @Operation(summary = "更新字典")
    @PutMapping
    public R<Void> updateDict(@RequestBody SysDict dict) {
        dictService.updateDict(dict);
        return R.ok();
    }

    @Operation(summary = "删除字典")
    @DeleteMapping("/{id}")
    public R<Void> deleteDict(@PathVariable Long id) {
        dictService.deleteDict(id);
        return R.ok();
    }
}
