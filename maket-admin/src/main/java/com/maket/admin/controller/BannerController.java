package com.maket.admin.controller;

import com.maket.admin.entity.Banner;
import com.maket.admin.service.BannerService;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 轮播图控制器
 */
@Tag(name = "轮播图管理")
@RestController
@RequestMapping("/admin/banner")
@RequiredArgsConstructor
public class BannerController {

    private final BannerService bannerService;

    /**
     * 获取启用的Banner列表（前端展示用）
     */
    @Operation(summary = "获取启用的Banner列表")
    @GetMapping("/list")
    public R<List<Banner>> getBannerList(
            @RequestParam(value = "position", required = false) String position) {
        return R.ok(bannerService.getEnabledBanners(position));
    }

    /**
     * 管理端：获取所有Banner
     */
    @Operation(summary = "获取所有Banner")
    @GetMapping("/all")
    public R<List<Banner>> getAllBanners() {
        return R.ok(bannerService.list());
    }

    /**
     * 管理端：根据ID获取Banner
     */
    @Operation(summary = "获取Banner详情")
    @GetMapping("/{id}")
    public R<Banner> getBannerById(@PathVariable Long id) {
        return R.ok(bannerService.getById(id));
    }

    /**
     * 管理端：新增Banner
     */
    @Operation(summary = "新增Banner")
    @PostMapping
    public R<Void> addBanner(@RequestBody Banner banner) {
        // 检查数量限制
        if (banner.getPosition() != null && bannerService.checkBannerLimit(banner.getPosition())) {
            return R.fail("首页Banner数量不能超过10个");
        }
        bannerService.saveBanner(banner);
        return R.ok();
    }

    /**
     * 管理端：更新Banner
     */
    @Operation(summary = "更新Banner")
    @PutMapping
    public R<Void> updateBanner(@RequestBody Banner banner) {
        if (banner.getId() == null) {
            return R.fail("Banner ID不能为空");
        }
        bannerService.saveBanner(banner);
        return R.ok();
    }

    /**
     * 管理端：删除Banner
     */
    @Operation(summary = "删除Banner")
    @DeleteMapping("/{id}")
    public R<Void> deleteBanner(@PathVariable Long id) {
        bannerService.removeById(id);
        return R.ok();
    }

    /**
     * 管理端：更新Banner状态
     */
    @Operation(summary = "更新Banner状态")
    @PutMapping("/{id}/status")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        Banner banner = bannerService.getById(id);
        if (banner == null) {
            return R.fail("Banner不存在");
        }
        banner.setStatus(status);
        bannerService.updateById(banner);
        return R.ok();
    }
}
