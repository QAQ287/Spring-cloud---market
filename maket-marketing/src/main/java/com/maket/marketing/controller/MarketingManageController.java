package com.maket.marketing.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.common.result.R;
import com.maket.common.utils.UserContext;
import com.maket.marketing.entity.*;
import com.maket.marketing.mapper.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 商家端营销管理控制器
 * 为商家提供优惠券、满减、秒杀、拼团、预售、套餐、分销的CRUD操作
 */
@Slf4j
@Tag(name = "商家营销管理")
@RestController
@RequiredArgsConstructor
public class MarketingManageController {

    private final CouponMapper couponMapper;
    private final FullReductionMapper fullReductionMapper;
    private final SeckillActivityMapper seckillMapper;
    private final GroupBuyActivityMapper groupBuyMapper;
    private final PresaleActivityMapper presaleMapper;
    private final ComboActivityMapper comboMapper;
    private final ComboProductMapper comboProductMapper;
    private final DistributionActivityMapper distributionMapper;

    // ==================== 优惠券管理 ====================

    @Operation(summary = "商家优惠券列表")
    @GetMapping("/marketing/coupon/list")
    public R<Page<Coupon>> couponList(@RequestParam(defaultValue = "1") Integer page,
                                       @RequestParam(defaultValue = "10") Integer size) {
        Long storeId = UserContext.getStoreId();
        Page<Coupon> p = couponMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Coupon>()
                        .eq(storeId != null, Coupon::getStoreId, storeId)
                        .orderByDesc(Coupon::getCreateTime));
        return R.ok(p);
    }

    @Operation(summary = "创建优惠券")
    @PostMapping("/marketing/coupon/create")
    @Transactional
    public R<Long> couponCreate(@RequestBody Map<String, Object> params) {
        Long storeId = UserContext.getStoreId();
        if (storeId == null) storeId = parseLong(params.get("storeId"));
        Coupon coupon = new Coupon();
        coupon.setName((String) params.get("name"));
        coupon.setStoreId(storeId);
        coupon.setStatus(1);
        coupon.setReceivedCount(0);
        coupon.setUsedCount(0);

        // 处理时间
        List<String> activityTime = (List<String>) params.get("activityTime");
        if (activityTime != null && activityTime.size() == 2) {
            coupon.setStartTime(LocalDateTime.parse(activityTime.get(0).replace(" ", "T")));
            coupon.setEndTime(LocalDateTime.parse(activityTime.get(1).replace(" ", "T")));
        }
        // 也支持直接的 startTime/endTime
        if (params.get("startTime") != null) {
            coupon.setStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
        }
        if (params.get("endTime") != null) {
            coupon.setEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));
        }

        // 优惠类型: couponType='discount' -> 折扣券(1), 'reduce' -> 满减券(0)
        String couponType = (String) params.get("couponType");
        if ("discount".equals(couponType)) {
            coupon.setType(1); // 折扣券
            Object value = params.get("value");
            BigDecimal discountRate = value != null ? new BigDecimal(value.toString()) : BigDecimal.ZERO;
            // 前端传8折=8.0, 转为0.80
            coupon.setDiscountRate(discountRate.divide(new BigDecimal("10"), 2, java.math.RoundingMode.HALF_UP));
        } else {
            coupon.setType(0); // 满减券 (默认)
            Object value = params.get("value");
            coupon.setDiscountAmount(value != null ? new BigDecimal(value.toString()) : BigDecimal.ZERO);
        }

        Object threshold = params.get("threshold");
        coupon.setMinAmount(threshold != null ? new BigDecimal(threshold.toString()) : BigDecimal.ZERO);

        Object totalCount = params.get("totalCount");
        coupon.setTotalCount(totalCount != null ? Integer.parseInt(totalCount.toString()) : 100);

        Object limitPerUser = params.get("limitPerUser");
        coupon.setPerLimit(limitPerUser != null ? Integer.parseInt(limitPerUser.toString()) : 1);

        coupon.setUseScope(0); // 全场
        if (params.get("description") != null) coupon.setDescription((String) params.get("description"));

        couponMapper.insert(coupon);
        log.info("商家创建优惠券: storeId={}, couponId={}, name={}", storeId, coupon.getId(), coupon.getName());
        return R.ok(coupon.getId());
    }

    @Operation(summary = "更新优惠券")
    @PutMapping("/marketing/coupon/list/update")
    @Transactional
    public R<Void> couponUpdate(@RequestBody Map<String, Object> params) {
        Long storeId = UserContext.getStoreId();
        Long id = parseLong(params.get("id"));
        Coupon coupon = couponMapper.selectById(id);
        if (coupon == null || (storeId != null && !storeId.equals(coupon.getStoreId()))) {
            return R.fail("优惠券不存在");
        }

        if (params.get("name") != null) coupon.setName((String) params.get("name"));
        if (params.get("startTime") != null)
            coupon.setStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
        if (params.get("endTime") != null)
            coupon.setEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));

        String couponType = (String) params.get("couponType");
        if ("discount".equals(couponType)) {
            coupon.setType(1);
            Object value = params.get("value");
            if (value != null) {
                BigDecimal discountRate = new BigDecimal(value.toString());
                coupon.setDiscountRate(discountRate.divide(new BigDecimal("10"), 2, java.math.RoundingMode.HALF_UP));
            }
        } else if ("reduce".equals(couponType)) {
            coupon.setType(0);
            Object value = params.get("value");
            if (value != null) coupon.setDiscountAmount(new BigDecimal(value.toString()));
        }

        if (params.get("threshold") != null)
            coupon.setMinAmount(new BigDecimal(params.get("threshold").toString()));
        if (params.get("totalCount") != null)
            coupon.setTotalCount(Integer.parseInt(params.get("totalCount").toString()));
        if (params.get("limitPerUser") != null)
            coupon.setPerLimit(Integer.parseInt(params.get("limitPerUser").toString()));
        if (params.get("description") != null) coupon.setDescription((String) params.get("description"));

        couponMapper.updateById(coupon);
        return R.ok();
    }

    @Operation(summary = "切换优惠券状态")
    @PutMapping("/marketing/coupon/list/status/{id}")
    public R<Void> couponToggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        Long storeId = UserContext.getStoreId();
        Coupon coupon = couponMapper.selectById(id);
        if (coupon == null || (storeId != null && !storeId.equals(coupon.getStoreId()))) {
            return R.fail("优惠券不存在");
        }
        coupon.setStatus(status);
        couponMapper.updateById(coupon);
        return R.ok();
    }

    @Operation(summary = "删除优惠券")
    @DeleteMapping("/marketing/coupon/list/{id}")
    public R<Void> couponDelete(@PathVariable Long id) {
        Long storeId = UserContext.getStoreId();
        Coupon coupon = couponMapper.selectById(id);
        if (coupon == null || (storeId != null && !storeId.equals(coupon.getStoreId()))) {
            return R.fail("优惠券不存在");
        }
        couponMapper.deleteById(id);
        return R.ok();
    }

    // ==================== 满减活动管理 ====================

    @Operation(summary = "商家满减活动列表")
    @GetMapping("/marketing/full-reduction/list")
    public R<Page<FullReduction>> fullReductionList(@RequestParam(defaultValue = "1") Integer page,
                                                     @RequestParam(defaultValue = "10") Integer size) {
        Long storeId = UserContext.getStoreId();
        Page<FullReduction> p = fullReductionMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<FullReduction>()
                        .eq(storeId != null, FullReduction::getStoreId, storeId)
                        .orderByDesc(FullReduction::getCreateTime));
        return R.ok(p);
    }

    @Operation(summary = "创建满减活动")
    @PostMapping("/marketing/full-reduction/create")
    @Transactional
    public R<Long> fullReductionCreate(@RequestBody Map<String, Object> params) {
        Long storeId = UserContext.getStoreId();
        FullReduction entity = new FullReduction();
        entity.setName((String) params.get("name"));
        entity.setStoreId(storeId);
        entity.setStatus(1);
        entity.setUseScope(0);
        entity.setStackable(1);

        List<String> activityTime = (List<String>) params.get("activityTime");
        if (activityTime != null && activityTime.size() == 2) {
            entity.setStartTime(LocalDateTime.parse(activityTime.get(0).replace(" ", "T")));
            entity.setEndTime(LocalDateTime.parse(activityTime.get(1).replace(" ", "T")));
        }
        if (params.get("startTime") != null)
            entity.setStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
        if (params.get("endTime") != null)
            entity.setEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));

        // 处理阶梯规则: 取第一条规则作为主规则
        List<Map<String, Object>> rules = (List<Map<String, Object>>) params.get("rules");
        if (rules != null && !rules.isEmpty()) {
            Map<String, Object> firstRule = rules.get(0);
            Object full = firstRule.get("full");
            Object reduce = firstRule.get("reduce");
            entity.setMeetAmount(full != null ? new BigDecimal(full.toString()) : BigDecimal.ZERO);
            entity.setReduceAmount(reduce != null ? new BigDecimal(reduce.toString()) : BigDecimal.ZERO);
            entity.setType(0); // 满减
        } else {
            entity.setMeetAmount(BigDecimal.ZERO);
            entity.setReduceAmount(BigDecimal.ZERO);
            entity.setType(0);
        }

        if (params.get("description") != null) entity.setDescription((String) params.get("description"));

        fullReductionMapper.insert(entity);
        log.info("商家创建满减活动: storeId={}, id={}, name={}", storeId, entity.getId(), entity.getName());
        return R.ok(entity.getId());
    }

    @Operation(summary = "更新满减活动")
    @PutMapping("/marketing/full-reduction/list/update")
    @Transactional
    public R<Void> fullReductionUpdate(@RequestBody Map<String, Object> params) {
        Long storeId = UserContext.getStoreId();
        Long id = parseLong(params.get("id"));
        FullReduction entity = fullReductionMapper.selectById(id);
        if (entity == null || (storeId != null && !storeId.equals(entity.getStoreId()))) {
            return R.fail("满减活动不存在");
        }

        if (params.get("name") != null) entity.setName((String) params.get("name"));
        if (params.get("startTime") != null)
            entity.setStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
        if (params.get("endTime") != null)
            entity.setEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));

        List<Map<String, Object>> rules = (List<Map<String, Object>>) params.get("rules");
        if (rules != null && !rules.isEmpty()) {
            Map<String, Object> firstRule = rules.get(0);
            Object full = firstRule.get("full");
            Object reduce = firstRule.get("reduce");
            entity.setMeetAmount(full != null ? new BigDecimal(full.toString()) : entity.getMeetAmount());
            entity.setReduceAmount(reduce != null ? new BigDecimal(reduce.toString()) : entity.getReduceAmount());
        }
        if (params.get("description") != null) entity.setDescription((String) params.get("description"));

        fullReductionMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "切换满减活动状态")
    @PutMapping("/marketing/full-reduction/list/status/{id}")
    public R<Void> fullReductionToggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        Long storeId = UserContext.getStoreId();
        FullReduction entity = fullReductionMapper.selectById(id);
        if (entity == null || (storeId != null && !storeId.equals(entity.getStoreId()))) {
            return R.fail("满减活动不存在");
        }
        entity.setStatus(status);
        fullReductionMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "删除满减活动")
    @DeleteMapping("/marketing/full-reduction/list/{id}")
    public R<Void> fullReductionDelete(@PathVariable Long id) {
        Long storeId = UserContext.getStoreId();
        FullReduction entity = fullReductionMapper.selectById(id);
        if (entity == null || (storeId != null && !storeId.equals(entity.getStoreId()))) {
            return R.fail("满减活动不存在");
        }
        fullReductionMapper.deleteById(id);
        return R.ok();
    }

    // ==================== 秒杀活动管理 ====================

    @Operation(summary = "商家秒杀活动列表")
    @GetMapping("/marketing/seckill/list")
    public R<Page<SeckillActivity>> seckillList(@RequestParam(defaultValue = "1") Integer page,
                                                 @RequestParam(defaultValue = "10") Integer size) {
        Long storeId = UserContext.getStoreId();
        Page<SeckillActivity> p = seckillMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<SeckillActivity>()
                        .eq(storeId != null, SeckillActivity::getStoreId, storeId)
                        .orderByDesc(SeckillActivity::getCreateTime));
        return R.ok(p);
    }

    @Operation(summary = "创建秒杀活动")
    @PostMapping("/marketing/seckill/create")
    @Transactional
    public R<Long> seckillCreate(@RequestBody Map<String, Object> params) {
        Long storeId = UserContext.getStoreId();
        SeckillActivity entity = new SeckillActivity();
        entity.setName((String) params.get("name"));
        entity.setStoreId(storeId);
        entity.setStatus(1);
        entity.setLimitPerUser(1);

        List<String> activityTime = (List<String>) params.get("activityTime");
        if (activityTime != null && activityTime.size() == 2) {
            entity.setStartTime(LocalDateTime.parse(activityTime.get(0).replace(" ", "T")));
            entity.setEndTime(LocalDateTime.parse(activityTime.get(1).replace(" ", "T")));
        }
        if (params.get("startTime") != null)
            entity.setStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
        if (params.get("endTime") != null)
            entity.setEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));

        Object productId = params.get("productId");
        entity.setProductId(productId != null ? parseLong(productId) : 0L);
        entity.setSkuId(0L); // 默认SKU

        Object seckillPrice = params.get("seckillPrice");
        entity.setSeckillPrice(seckillPrice != null ? new BigDecimal(seckillPrice.toString()) : BigDecimal.ZERO);

        Object seckillStock = params.get("seckillStock");
        int stock = seckillStock != null ? Integer.parseInt(seckillStock.toString()) : 100;
        entity.setTotalStock(stock);
        entity.setAvailableStock(stock);

        if (params.get("description") != null) entity.setDescription((String) params.get("description"));

        seckillMapper.insert(entity);
        log.info("商家创建秒杀活动: storeId={}, id={}, name={}", storeId, entity.getId(), entity.getName());
        return R.ok(entity.getId());
    }

    @Operation(summary = "更新秒杀活动")
    @PutMapping("/marketing/seckill/list/update")
    @Transactional
    public R<Void> seckillUpdate(@RequestBody Map<String, Object> params) {
        Long storeId = UserContext.getStoreId();
        Long id = parseLong(params.get("id"));
        SeckillActivity entity = seckillMapper.selectById(id);
        if (entity == null || (storeId != null && !storeId.equals(entity.getStoreId()))) {
            return R.fail("秒杀活动不存在");
        }

        if (params.get("name") != null) entity.setName((String) params.get("name"));
        if (params.get("startTime") != null)
            entity.setStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
        if (params.get("endTime") != null)
            entity.setEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));
        if (params.get("productId") != null) entity.setProductId(parseLong(params.get("productId")));
        if (params.get("seckillPrice") != null)
            entity.setSeckillPrice(new BigDecimal(params.get("seckillPrice").toString()));
        if (params.get("seckillStock") != null) {
            int stock = Integer.parseInt(params.get("seckillStock").toString());
            entity.setTotalStock(stock);
            entity.setAvailableStock(stock);
        }
        if (params.get("description") != null) entity.setDescription((String) params.get("description"));

        seckillMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "切换秒杀活动状态")
    @PutMapping("/marketing/seckill/list/status/{id}")
    public R<Void> seckillToggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        Long storeId = UserContext.getStoreId();
        SeckillActivity entity = seckillMapper.selectById(id);
        if (entity == null || (storeId != null && !storeId.equals(entity.getStoreId()))) {
            return R.fail("秒杀活动不存在");
        }
        entity.setStatus(status);
        seckillMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "删除秒杀活动")
    @DeleteMapping("/marketing/seckill/list/{id}")
    public R<Void> seckillDelete(@PathVariable Long id) {
        Long storeId = UserContext.getStoreId();
        SeckillActivity entity = seckillMapper.selectById(id);
        if (entity == null || (storeId != null && !storeId.equals(entity.getStoreId()))) {
            return R.fail("秒杀活动不存在");
        }
        seckillMapper.deleteById(id);
        return R.ok();
    }

    // ==================== 拼团活动管理 ====================

    @Operation(summary = "商家拼团活动列表")
    @GetMapping("/marketing/group-buy/list")
    public R<Page<GroupBuyActivity>> groupBuyList(@RequestParam(defaultValue = "1") Integer page,
                                                   @RequestParam(defaultValue = "10") Integer size) {
        Long storeId = UserContext.getStoreId();
        Page<GroupBuyActivity> p = groupBuyMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<GroupBuyActivity>()
                        .eq(storeId != null, GroupBuyActivity::getStoreId, storeId)
                        .orderByDesc(GroupBuyActivity::getCreateTime));
        return R.ok(p);
    }

    @Operation(summary = "创建拼团活动")
    @PostMapping("/marketing/group-buy/create")
    @Transactional
    public R<Long> groupBuyCreate(@RequestBody Map<String, Object> params) {
        Long storeId = UserContext.getStoreId();
        GroupBuyActivity entity = new GroupBuyActivity();
        entity.setName((String) params.get("name"));
        entity.setStoreId(storeId);
        entity.setStatus(1);
        entity.setCurrentGroup(0);
        entity.setMaxGroup(1000);

        List<String> activityTime = (List<String>) params.get("activityTime");
        if (activityTime != null && activityTime.size() == 2) {
            entity.setStartTime(LocalDateTime.parse(activityTime.get(0).replace(" ", "T")));
            entity.setEndTime(LocalDateTime.parse(activityTime.get(1).replace(" ", "T")));
        }
        if (params.get("startTime") != null)
            entity.setStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
        if (params.get("endTime") != null)
            entity.setEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));

        Object groupSize = params.get("groupSize");
        entity.setGroupSize(groupSize != null ? Integer.parseInt(groupSize.toString()) : 2);

        Object expireHours = params.get("expireHours");
        entity.setExpireHours(expireHours != null ? Integer.parseInt(expireHours.toString()) : 24);

        Object groupPrice = params.get("groupPrice");
        entity.setGroupPrice(groupPrice != null ? new BigDecimal(groupPrice.toString()) : BigDecimal.ZERO);

        if (params.get("description") != null) entity.setDescription((String) params.get("description"));

        // 必填字段默认值
        entity.setProductId(0L);
        entity.setSkuId(0L);

        groupBuyMapper.insert(entity);
        log.info("商家创建拼团活动: storeId={}, id={}, name={}", storeId, entity.getId(), entity.getName());
        return R.ok(entity.getId());
    }

    @Operation(summary = "更新拼团活动")
    @PutMapping("/marketing/group-buy/list/update")
    @Transactional
    public R<Void> groupBuyUpdate(@RequestBody Map<String, Object> params) {
        Long storeId = UserContext.getStoreId();
        Long id = parseLong(params.get("id"));
        GroupBuyActivity entity = groupBuyMapper.selectById(id);
        if (entity == null || (storeId != null && !storeId.equals(entity.getStoreId()))) {
            return R.fail("拼团活动不存在");
        }

        if (params.get("name") != null) entity.setName((String) params.get("name"));
        if (params.get("startTime") != null)
            entity.setStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
        if (params.get("endTime") != null)
            entity.setEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));
        if (params.get("groupSize") != null)
            entity.setGroupSize(Integer.parseInt(params.get("groupSize").toString()));
        if (params.get("expireHours") != null)
            entity.setExpireHours(Integer.parseInt(params.get("expireHours").toString()));
        if (params.get("groupPrice") != null)
            entity.setGroupPrice(new BigDecimal(params.get("groupPrice").toString()));
        if (params.get("description") != null) entity.setDescription((String) params.get("description"));

        groupBuyMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "切换拼团活动状态")
    @PutMapping("/marketing/group-buy/list/status/{id}")
    public R<Void> groupBuyToggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        Long storeId = UserContext.getStoreId();
        GroupBuyActivity entity = groupBuyMapper.selectById(id);
        if (entity == null || (storeId != null && !storeId.equals(entity.getStoreId()))) {
            return R.fail("拼团活动不存在");
        }
        entity.setStatus(status);
        groupBuyMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "删除拼团活动")
    @DeleteMapping("/marketing/group-buy/list/{id}")
    public R<Void> groupBuyDelete(@PathVariable Long id) {
        Long storeId = UserContext.getStoreId();
        GroupBuyActivity entity = groupBuyMapper.selectById(id);
        if (entity == null || (storeId != null && !storeId.equals(entity.getStoreId()))) {
            return R.fail("拼团活动不存在");
        }
        groupBuyMapper.deleteById(id);
        return R.ok();
    }

    // ==================== 预售活动管理 ====================

    @Operation(summary = "商家预售活动列表")
    @GetMapping("/marketing/presale/list")
    public R<Page<PresaleActivity>> presaleList(@RequestParam(defaultValue = "1") Integer page,
                                                 @RequestParam(defaultValue = "10") Integer size) {
        // PresaleActivity 没有storeId字段，按创建时间倒序返回（后期可扩展）
        Page<PresaleActivity> p = presaleMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<PresaleActivity>()
                        .orderByDesc(PresaleActivity::getCreateTime));
        return R.ok(p);
    }

    @Operation(summary = "创建预售活动")
    @PostMapping("/marketing/presale/create")
    @Transactional
    public R<Long> presaleCreate(@RequestBody Map<String, Object> params) {
        PresaleActivity entity = new PresaleActivity();
        entity.setActivityName((String) params.get("name"));
        entity.setStatus(1);
        entity.setTotalStock(1000);
        entity.setSoldCount(0);

        List<String> activityTime = (List<String>) params.get("activityTime");
        if (activityTime != null && activityTime.size() == 2) {
            entity.setPresaleStartTime(LocalDateTime.parse(activityTime.get(0).replace(" ", "T")));
            entity.setPresaleEndTime(LocalDateTime.parse(activityTime.get(1).replace(" ", "T")));
            // 尾款支付时间默认在预售结束后
            entity.setFinalPaymentStartTime(entity.getPresaleEndTime());
            entity.setFinalPaymentEndTime(entity.getPresaleEndTime().plusDays(3));
        }
        if (params.get("startTime") != null) {
            entity.setPresaleStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
            entity.setPresaleEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));
            entity.setFinalPaymentStartTime(entity.getPresaleEndTime());
            entity.setFinalPaymentEndTime(entity.getPresaleEndTime().plusDays(3));
        }

        Object deposit = params.get("deposit");
        entity.setDepositAmount(deposit != null ? new BigDecimal(deposit.toString()) : BigDecimal.ZERO);

        Object finalPayment = params.get("finalPayment");
        entity.setFinalPaymentAmount(finalPayment != null ? new BigDecimal(finalPayment.toString()) : BigDecimal.ZERO);

        entity.setPresalePrice(entity.getDepositAmount().add(entity.getFinalPaymentAmount()));

        if (params.get("description") != null) entity.setDescription((String) params.get("description"));

        presaleMapper.insert(entity);
        log.info("商家创建预售活动: id={}, name={}", entity.getId(), entity.getActivityName());
        return R.ok(entity.getId());
    }

    @Operation(summary = "更新预售活动")
    @PutMapping("/marketing/presale/list/update")
    @Transactional
    public R<Void> presaleUpdate(@RequestBody Map<String, Object> params) {
        Long id = parseLong(params.get("id"));
        PresaleActivity entity = presaleMapper.selectById(id);
        if (entity == null) {
            return R.fail("预售活动不存在");
        }

        if (params.get("name") != null) entity.setActivityName((String) params.get("name"));
        if (params.get("startTime") != null) {
            entity.setPresaleStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
            entity.setPresaleEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));
        }
        if (params.get("deposit") != null)
            entity.setDepositAmount(new BigDecimal(params.get("deposit").toString()));
        if (params.get("finalPayment") != null)
            entity.setFinalPaymentAmount(new BigDecimal(params.get("finalPayment").toString()));
        if (params.get("description") != null) entity.setDescription((String) params.get("description"));

        presaleMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "切换预售活动状态")
    @PutMapping("/marketing/presale/list/status/{id}")
    public R<Void> presaleToggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        PresaleActivity entity = presaleMapper.selectById(id);
        if (entity == null) {
            return R.fail("预售活动不存在");
        }
        entity.setStatus(status);
        presaleMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "删除预售活动")
    @DeleteMapping("/marketing/presale/list/{id}")
    public R<Void> presaleDelete(@PathVariable Long id) {
        PresaleActivity entity = presaleMapper.selectById(id);
        if (entity == null) {
            return R.fail("预售活动不存在");
        }
        presaleMapper.deleteById(id);
        return R.ok();
    }

    // ==================== 组合套餐管理 ====================

    @Operation(summary = "商家套餐列表")
    @GetMapping("/marketing/combo/list")
    public R<Page<ComboActivity>> comboList(@RequestParam(defaultValue = "1") Integer page,
                                             @RequestParam(defaultValue = "10") Integer size) {
        Page<ComboActivity> p = comboMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<ComboActivity>()
                        .orderByDesc(ComboActivity::getCreateTime));
        return R.ok(p);
    }

    @Operation(summary = "更新套餐")
    @PutMapping("/marketing/combo/list/update")
    @Transactional
    public R<Void> comboUpdate(@RequestBody Map<String, Object> params) {
        Long id = parseLong(params.get("id"));
        ComboActivity entity = comboMapper.selectById(id);
        if (entity == null) {
            return R.fail("套餐不存在");
        }

        if (params.get("name") != null) entity.setActivityName((String) params.get("name"));
        if (params.get("startTime") != null) {
            entity.setStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
            entity.setEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));
        }
        if (params.get("comboPrice") != null)
            entity.setComboPrice(new BigDecimal(params.get("comboPrice").toString()));
        if (params.get("description") != null) entity.setDescription((String) params.get("description"));

        comboMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "切换套餐状态")
    @PutMapping("/marketing/combo/list/status/{id}")
    public R<Void> comboToggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        ComboActivity entity = comboMapper.selectById(id);
        if (entity == null) {
            return R.fail("套餐不存在");
        }
        entity.setStatus(status);
        comboMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "删除套餐")
    @DeleteMapping("/marketing/combo/list/{id}")
    public R<Void> comboDelete(@PathVariable Long id) {
        ComboActivity entity = comboMapper.selectById(id);
        if (entity == null) {
            return R.fail("套餐不存在");
        }
        comboMapper.deleteById(id);
        // 删除关联商品
        comboProductMapper.delete(new LambdaQueryWrapper<ComboProduct>().eq(ComboProduct::getComboId, id));
        return R.ok();
    }

    // ==================== 分销活动管理 ====================

    @Operation(summary = "商家分销活动列表")
    @GetMapping("/marketing/distribution/list")
    public R<Page<DistributionActivity>> distributionList(@RequestParam(defaultValue = "1") Integer page,
                                                           @RequestParam(defaultValue = "10") Integer size) {
        Page<DistributionActivity> p = distributionMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<DistributionActivity>()
                        .orderByDesc(DistributionActivity::getCreateTime));
        return R.ok(p);
    }

    @Operation(summary = "创建分销活动")
    @PostMapping("/marketing/distribution/create")
    @Transactional
    public R<Long> distributionCreate(@RequestBody Map<String, Object> params) {
        DistributionActivity entity = new DistributionActivity();
        entity.setActivityName((String) params.get("name"));
        entity.setStatus(1);

        List<String> activityTime = (List<String>) params.get("activityTime");
        if (activityTime != null && activityTime.size() == 2) {
            entity.setStartTime(LocalDateTime.parse(activityTime.get(0).replace(" ", "T")));
            entity.setEndTime(LocalDateTime.parse(activityTime.get(1).replace(" ", "T")));
        }
        if (params.get("startTime") != null)
            entity.setStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
        if (params.get("endTime") != null)
            entity.setEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));

        Object commissionRate = params.get("commissionRate");
        if (commissionRate != null) {
            BigDecimal rate = new BigDecimal(commissionRate.toString());
            // commissionRate在实体中是BigDecimal，前端传百分比如10，转为0.10
            entity.setCommissionRate(rate.divide(new BigDecimal("100"), 4, java.math.RoundingMode.HALF_UP));
        }

        Object distributionLevel = params.get("distributionLevel");
        entity.setMinLevel(distributionLevel != null ? Integer.parseInt(distributionLevel.toString()) : 1);

        if (params.get("description") != null) entity.setDescription((String) params.get("description"));

        distributionMapper.insert(entity);
        log.info("商家创建分销活动: id={}, name={}", entity.getId(), entity.getActivityName());
        return R.ok(entity.getId());
    }

    @Operation(summary = "更新分销活动")
    @PutMapping("/marketing/distribution/list/update")
    @Transactional
    public R<Void> distributionUpdate(@RequestBody Map<String, Object> params) {
        Long id = parseLong(params.get("id"));
        DistributionActivity entity = distributionMapper.selectById(id);
        if (entity == null) {
            return R.fail("分销活动不存在");
        }

        if (params.get("name") != null) entity.setActivityName((String) params.get("name"));
        if (params.get("startTime") != null) {
            entity.setStartTime(LocalDateTime.parse(params.get("startTime").toString().replace(" ", "T")));
            entity.setEndTime(LocalDateTime.parse(params.get("endTime").toString().replace(" ", "T")));
        }
        if (params.get("commissionRate") != null) {
            BigDecimal rate = new BigDecimal(params.get("commissionRate").toString());
            entity.setCommissionRate(rate.divide(new BigDecimal("100"), 4, java.math.RoundingMode.HALF_UP));
        }
        if (params.get("distributionLevel") != null)
            entity.setMinLevel(Integer.parseInt(params.get("distributionLevel").toString()));
        if (params.get("description") != null) entity.setDescription((String) params.get("description"));

        distributionMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "切换分销活动状态")
    @PutMapping("/marketing/distribution/list/status/{id}")
    public R<Void> distributionToggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        DistributionActivity entity = distributionMapper.selectById(id);
        if (entity == null) {
            return R.fail("分销活动不存在");
        }
        entity.setStatus(status);
        distributionMapper.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "删除分销活动")
    @DeleteMapping("/marketing/distribution/list/{id}")
    public R<Void> distributionDelete(@PathVariable Long id) {
        DistributionActivity entity = distributionMapper.selectById(id);
        if (entity == null) {
            return R.fail("分销活动不存在");
        }
        distributionMapper.deleteById(id);
        return R.ok();
    }

    // ==================== 工具方法 ====================

    private Long parseLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).longValue();
        return Long.parseLong(value.toString());
    }
}
