package com.maket.marketing.controller;

import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.common.result.R;
import com.maket.marketing.dto.CreateComboDTO;
import com.maket.marketing.entity.*;
import com.maket.marketing.service.MarketingService;
import com.maket.marketing.vo.UserCouponVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "营销管理")
@RestController
@RequestMapping("/marketing")
@RequiredArgsConstructor
public class MarketingController {

    private final MarketingService marketingService;

    @Value("${maket.internal-token:maket-internal}")
    private String internalToken;

    // ==================== 优惠券 ====================
    @Operation(summary = "可领取优惠券列表")
    @GetMapping("/coupon/available")
    public R<List<Coupon>> getAvailableCoupons() {
        return R.ok(marketingService.getAvailableCoupons());
    }

    @Operation(summary = "领取优惠券")
    @PostMapping("/coupon/receive/{couponId}")
    public R<Void> receiveCoupon(@PathVariable("couponId") Long couponId) {
        marketingService.receiveCoupon(couponId);
        return R.ok();
    }

    @Operation(summary = "我的优惠券")
    @GetMapping("/coupon/mine")
    public R<List<UserCouponVO>> getUserCoupons(@RequestParam(value = "status", required = false) Integer status) {
        return R.ok(marketingService.getUserCoupons(status));
    }

    @Operation(summary = "使用优惠券")
    @PostMapping("/coupon/use/{couponId}")
    public R<BigDecimal> useCoupon(@PathVariable("couponId") Long couponId, @RequestParam("orderAmount") BigDecimal orderAmount) {
        return R.ok(marketingService.useCoupon(couponId, orderAmount));
    }

    @Operation(summary = "使用优惠券（内部调用，指定用户ID）")
    @PostMapping("/coupon/use/internal/{couponId}")
    public R<BigDecimal> useCouponInternal(@PathVariable("couponId") Long couponId,
                                            @RequestParam("orderAmount") BigDecimal orderAmount,
                                            @RequestParam("userId") Long userId) {
        return R.ok(marketingService.useCouponInternal(couponId, orderAmount, userId));
    }

    @GetMapping("/coupon/preview/internal/{couponId}")
    public R<BigDecimal> previewCoupon(@PathVariable("couponId") Long couponId,
                                       @RequestParam("orderAmount") BigDecimal orderAmount,
                                       @RequestParam("userId") Long userId) {
        return R.ok(marketingService.previewCoupon(couponId, orderAmount, userId));
    }

    // ==================== 红包 ====================
    @Operation(summary = "可领取红包列表")
    @GetMapping("/redpacket/available")
    public R<List<RedPacket>> getAvailableRedPackets() {
        return R.ok(marketingService.getAvailableRedPackets());
    }

    @Operation(summary = "领取红包")
    @PostMapping("/redpacket/receive/{redPacketId}")
    public R<Void> receiveRedPacket(@PathVariable("redPacketId") Long redPacketId) {
        marketingService.receiveRedPacket(redPacketId);
        return R.ok();
    }

    @Operation(summary = "我的红包")
    @GetMapping("/redpacket/mine")
    public R<List<UserRedPacket>> getUserRedPackets(@RequestParam(value = "status", required = false) Integer status) {
        return R.ok(marketingService.getUserRedPackets(status));
    }

    @Operation(summary = "使用红包")
    @PostMapping("/redpacket/use/{redPacketId}")
    public R<BigDecimal> useRedPacket(@PathVariable("redPacketId") Long redPacketId, @RequestParam("orderAmount") BigDecimal orderAmount) {
        return R.ok(marketingService.useRedPacket(redPacketId, orderAmount));
    }

    @Operation(summary = "使用红包（内部调用，指定用户ID）")
    @PostMapping("/redpacket/use/internal/{redPacketId}")
    public R<BigDecimal> useRedPacketInternal(@PathVariable("redPacketId") Long redPacketId,
                                               @RequestParam("orderAmount") BigDecimal orderAmount,
                                               @RequestParam("userId") Long userId) {
        return R.ok(marketingService.useRedPacketInternal(redPacketId, orderAmount, userId));
    }

    @GetMapping("/redpacket/preview/internal/{redPacketId}")
    public R<BigDecimal> previewRedPacket(@PathVariable("redPacketId") Long redPacketId,
                                          @RequestParam("orderAmount") BigDecimal orderAmount,
                                          @RequestParam("userId") Long userId) {
        return R.ok(marketingService.previewRedPacket(redPacketId, orderAmount, userId));
    }

    // ==================== 满减 ====================
    @Operation(summary = "进行中的满减活动")
    @GetMapping("/full-reduction/active")
    public R<List<FullReduction>> getActiveFullReductions() {
        return R.ok(marketingService.getActiveFullReductions());
    }

    @Operation(summary = "计算满减优惠")
    @GetMapping("/full-reduction/calculate")
    public R<BigDecimal> calculateFullReduction(@RequestParam("orderAmount") BigDecimal orderAmount,
                                                 @RequestParam(value = "storeId", required = false) Long storeId) {
        return R.ok(marketingService.calculateFullReduction(orderAmount, storeId));
    }

    // ==================== 预售 ====================
    @Operation(summary = "进行中的预售活动")
    @GetMapping("/presale/active")
    public R<List<PresaleActivity>> getActivePresales() {
        return R.ok(marketingService.getActivePresales());
    }

    @Operation(summary = "预售下单")
    @PostMapping("/presale/{activityId}")
    public R<String> presaleOrder(@PathVariable("activityId") Long activityId) {
        return R.ok(marketingService.presaleOrder(activityId));
    }

    @Operation(summary = "支付尾款")
    @PostMapping("/presale/final-payment")
    public R<Void> payFinalPayment(@RequestParam("activityId") Long activityId, @RequestParam("orderId") Long orderId) {
        marketingService.payFinalPayment(activityId, orderId);
        return R.ok();
    }

    @Operation(summary = "回补预售库存")
    @PostMapping("/presale/stock/restore/{activityId}")
    public R<Void> restorePresaleStock(@PathVariable("activityId") Long activityId, HttpServletRequest request) {
        String token = request.getHeader("X-Internal-Token");
        if (token == null || !token.equals(internalToken)) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        marketingService.restorePresaleStock(activityId);
        return R.ok();
    }

    // ==================== 组合套餐 ====================
    @Operation(summary = "进行中的套餐活动")
    @GetMapping("/combo/active")
    public R<List<ComboActivity>> getActiveCombos() {
        return R.ok(marketingService.getActiveCombos());
    }

    @Operation(summary = "套餐商品列表")
    @GetMapping("/combo/{comboId}/products")
    public R<List<ComboProduct>> getComboProducts(@PathVariable("comboId") Long comboId) {
        return R.ok(marketingService.getComboProducts(comboId));
    }

    @Operation(summary = "创建套餐活动")
    @PostMapping("/combo")
    public R<Long> createCombo(@RequestBody CreateComboDTO dto) {
        return R.ok(marketingService.createCombo(dto.getCombo(), dto.getProducts()));
    }

    // ==================== 分销 ====================
    @Operation(summary = "进行中的分销活动")
    @GetMapping("/distribution/active")
    public R<List<DistributionActivity>> getActiveDistributions() {
        return R.ok(marketingService.getActiveDistributions());
    }

    @Operation(summary = "创建分销订单")
    @PostMapping("/distribution/order")
    public R<Void> createDistributionOrder(@RequestParam("activityId") Long activityId,
                                            @RequestParam("orderId") Long orderId,
                                            @RequestParam("buyerId") Long buyerId,
                                            @RequestParam("orderAmount") BigDecimal orderAmount) {
        marketingService.createDistributionOrder(activityId, orderId, buyerId, orderAmount);
        return R.ok();
    }

    // ==================== 秒杀 ====================
    @Operation(summary = "进行中的秒杀活动")
    @GetMapping("/seckill/active")
    public R<List<SeckillActivity>> getActiveSeckills() {
        return R.ok(marketingService.getActiveSeckills());
    }

    @Operation(summary = "秒杀下单")
    @PostMapping("/seckill/{activityId}")
    public R<String> seckill(@PathVariable("activityId") Long activityId) {
        return R.ok(marketingService.seckill(activityId));
    }

    @Operation(summary = "预热秒杀库存到Redis")
    @PostMapping("/seckill/stock/restore/{activityId}")
    public R<Void> restoreSeckillStock(@PathVariable("activityId") Long activityId) {
        marketingService.restoreSeckillStock(activityId);
        return R.ok();
    }

    @PostMapping("/seckill/{activityId}/warmup")
    public R<Void> warmUpSeckillStock(@PathVariable("activityId") Long activityId) {
        marketingService.initSeckillStock(activityId);
        return R.ok();
    }

    // ==================== 拼团 ====================
    @Operation(summary = "进行中的拼团活动")
    @GetMapping("/group-buy/active")
    public R<List<GroupBuyActivity>> getActiveGroupBuys() {
        return R.ok(marketingService.getActiveGroupBuys());
    }
}
