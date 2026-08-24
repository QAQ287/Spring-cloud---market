package com.maket.common.controller;

import com.maket.common.result.R;
import com.maket.common.service.RegionService;
import com.maket.common.vo.RegionTreeNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 省市区控制器
 */
@Tag(name = "省市区管理")
@RestController
@RequestMapping("/common/region")
@RequiredArgsConstructor
public class RegionController {

    private final RegionService regionService;

    /**
     * 获取省市区树（缓存）
     */
    @Operation(summary = "获取省市区树")
    @GetMapping("/tree")
    public R<List<RegionTreeNode>> getRegionTree() {
        return R.ok(regionService.getRegionTree());
    }

    /**
     * 根据编码获取名称
     */
    @Operation(summary = "根据编码获取名称")
    @GetMapping("/name")
    public R<String> getRegionName(@RequestParam String code) {
        return R.ok(regionService.getRegionName(code));
    }

    /**
     * 校验地址是否有效
     */
    @Operation(summary = "校验地址有效性")
    @GetMapping("/validate")
    public R<Boolean> validateRegion(
            @RequestParam String provinceCode,
            @RequestParam String cityCode,
            @RequestParam String districtCode) {
        return R.ok(regionService.validateRegion(provinceCode, cityCode, districtCode));
    }

    /**
     * 获取完整地址名称
     */
    @Operation(summary = "获取完整地址名称")
    @GetMapping("/full-name")
    public R<String> getFullRegionName(
            @RequestParam String provinceCode,
            @RequestParam String cityCode,
            @RequestParam String districtCode) {
        return R.ok(regionService.getFullRegionName(provinceCode, cityCode, districtCode));
    }
}
