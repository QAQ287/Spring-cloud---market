package com.maket.pay.controller;

import com.maket.common.result.R;
import com.maket.common.utils.UserContext;
import com.maket.pay.entity.PayOrder;
import com.maket.pay.service.PayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@Tag(name = "支付管理")
@RestController
@RequestMapping("/pay")
@RequiredArgsConstructor
public class PayController {

    private final PayService payService;

    @Operation(summary = "创建支付单")
    @PostMapping("/create")
    public R<Map<String, Object>> createPayOrder(
            @RequestParam("orderSn") String orderSn,
            @RequestParam("amount") BigDecimal amount,
            @RequestParam(value = "payChannel", defaultValue = "0") Integer payChannel) {
        Long userId = UserContext.requireUserId();
        return R.ok(payService.createPayOrder(orderSn, amount, payChannel, userId));
    }

    @Operation(summary = "微信支付回调")
    @PostMapping("/notify/wechat")
    public R<String> wechatNotify(@RequestParam("paySn") String paySn,
                                  @RequestParam("tradeNo") String tradeNo,
                                  @RequestBody String notifyData) {
        return R.ok(payService.handlePayNotify(paySn, tradeNo, notifyData));
    }

    @Operation(summary = "支付宝支付回调")
    @PostMapping("/notify/alipay")
    public R<String> alipayNotify(@RequestParam("paySn") String paySn,
                                  @RequestParam("tradeNo") String tradeNo,
                                  @RequestBody String notifyData) {
        return R.ok(payService.handlePayNotify(paySn, tradeNo, notifyData));
    }

    @Operation(summary = "退款")
    @PostMapping("/refund")
    public R<Void> refund(@RequestParam("orderSn") String orderSn,
                           @RequestParam("refundAmount") BigDecimal refundAmount,
                           @RequestParam("reason") String reason) {
        payService.refund(orderSn, refundAmount, reason);
        return R.ok();
    }

    @Operation(summary = "查询支付状态")
    @GetMapping("/status/{orderSn}")
    public R<PayOrder> getPayStatus(@PathVariable("orderSn") String orderSn) {
        return R.ok(payService.getPayStatus(orderSn));
    }
}
