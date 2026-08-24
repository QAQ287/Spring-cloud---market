package com.maket.user.controller;

import com.maket.user.entity.MemberBenefit;
import com.maket.user.entity.User;
import com.maket.user.service.MemberBenefitService;
import com.maket.user.service.UserService;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.common.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 会员权益控制器
 */
@Tag(name = "会员权益管理")
@RestController
@RequestMapping("/member")
@RequiredArgsConstructor
public class MemberController {

    private final MemberBenefitService benefitService;
    private final UserService userService;

    // ==================== 权益配置管理 ====================

    @Operation(summary = "添加权益配置")
    @PostMapping("/benefit")
    public R<Void> addBenefit(@RequestBody MemberBenefit benefit) {
        benefitService.addBenefit(benefit);
        return R.ok();
    }

    @Operation(summary = "更新权益配置")
    @PutMapping("/benefit")
    public R<Void> updateBenefit(@RequestBody MemberBenefit benefit) {
        benefitService.updateBenefit(benefit);
        return R.ok();
    }

    @Operation(summary = "删除权益配置")
    @DeleteMapping("/benefit/{id}")
    public R<Void> deleteBenefit(@PathVariable("id") Long id) {
        benefitService.deleteBenefit(id);
        return R.ok();
    }

    @Operation(summary = "获取权益列表")
    @GetMapping("/benefit/list")
    public R<PageResult<MemberBenefit>> getBenefitList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "level", required = false) Integer level) {
        return R.ok(benefitService.getBenefitList(page, size, level));
    }

    @Operation(summary = "获取权益详情")
    @GetMapping("/benefit/{id}")
    public R<MemberBenefit> getBenefitById(@PathVariable("id") Long id) {
        return R.ok(benefitService.getBenefitById(id));
    }

    // ==================== 用户权益查询 ====================

    @Operation(summary = "获取我的权益")
    @GetMapping("/my-benefits")
    public R<Map<String, Object>> getMyBenefits() {
        Long userId = UserContext.requireUserId();
        User user = userService.getUserById(userId);
        return R.ok(benefitService.getUserBenefits(userId, user));
    }

    @Operation(summary = "获取指定等级权益")
    @GetMapping("/benefits/level/{level}")
    public R<List<MemberBenefit>> getBenefitsByLevel(@PathVariable("level") Integer level) {
        return R.ok(benefitService.getBenefitsByLevel(level));
    }
}