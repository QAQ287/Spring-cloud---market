package com.maket.pay.service;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.common.constant.MqConst;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.common.utils.RedisUtil;
import com.maket.pay.entity.PayOrder;
import com.maket.pay.feign.OrderFeignClient;
import com.maket.pay.mapper.PayOrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 支付服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayService {

    private final PayOrderMapper payOrderMapper;
    private final RedisUtil redisUtil;
    private final RocketMQTemplate rocketMQTemplate;
    private final OrderFeignClient orderFeignClient;
    private static final Snowflake SNOWFLAKE = IdUtil.getSnowflake(2, 1);

    /**
     * 创建支付单
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createPayOrder(String orderSn, BigDecimal amount, Integer payChannel, Long userId) {
        log.info("创建支付单, orderSn={}, amount={}, payChannel={}, userId={}", orderSn, amount, payChannel, userId);
        // 防重复支付（Redisson 幂等锁，5s 固定租约）
        String lockKey = "pay:lock:" + orderSn;
        RLock payLock = redisUtil.tryGetLock(lockKey, 0, 5, TimeUnit.SECONDS);
        if (payLock == null) {
            log.warn("获取支付锁失败, orderSn={}", orderSn);
            throw new BizException(ErrorCode.PAY_REPEAT);
        }

        try {
            // 检查是否已支付
            Long count = payOrderMapper.selectCount(
                    new LambdaQueryWrapper<PayOrder>()
                            .eq(PayOrder::getOrderSn, orderSn)
                            .eq(PayOrder::getStatus, 1));
            if (count > 0) {
                throw new BizException(ErrorCode.ORDER_ALREADY_PAID);
            }

            // 创建支付流水
            PayOrder payOrder = new PayOrder();
            payOrder.setPaySn("PAY" + SNOWFLAKE.nextIdStr());
            payOrder.setOrderSn(orderSn);
            payOrder.setUserId(userId);
            payOrder.setAmount(amount);
            payOrder.setPayChannel(payChannel);
            payOrder.setStatus(0);
            payOrderMapper.insert(payOrder);

            // 调用第三方支付接口（模拟）
            Map<String, Object> result = new HashMap<>();
            result.put("paySn", payOrder.getPaySn());
            result.put("orderSn", orderSn);
            result.put("amount", amount);
            result.put("payChannel", payChannel);

            switch (payChannel) {
                case 0 -> {
                    // 微信支付 - 调用统一下单API
                    result.put("prepayId", "wx_prepay_" + payOrder.getPaySn());
                    result.put("payUrl", "weixin://wxpay/bizpayurl?pr=xxx");
                }
                case 1 -> {
                    // 支付宝 - 调用交易创建API
                    result.put("tradeNo", "ali_" + payOrder.getPaySn());
                    result.put("payUrl", "https://openapi.alipay.com/gateway.do?xxx");
                }
                case 2 -> {
                    // 余额支付 - 直接扣款
                    handleBalancePay(payOrder);
                }
            }
            return result;
        } finally {
            redisUtil.unlock(payLock);
        }
    }

    /**
     * 支付回调处理（微信/支付宝）
     */
    @Transactional(rollbackFor = Exception.class)
    public String handlePayNotify(String paySn, String tradeNo, String notifyData) {
        PayOrder payOrder = payOrderMapper.selectOne(
                new LambdaQueryWrapper<PayOrder>().eq(PayOrder::getPaySn, paySn));
        if (payOrder == null) {
            log.error("支付回调: 支付单不存在, paySn={}", paySn);
            return "FAIL";
        }
        if (payOrder.getStatus() != 0) {
            log.warn("支付回调: 支付单状态异常, paySn={}, status={}", paySn, payOrder.getStatus());
            return "SUCCESS"; // 幂等处理
        }

        // 更新支付单
        payOrder.setStatus(1);
        payOrder.setTradeNo(tradeNo);
        payOrder.setPayTime(LocalDateTime.now());
        payOrder.setNotifyData(notifyData);
        payOrderMapper.updateById(payOrder);

        // 同步通知订单服务更新订单状态
        notifyOrderPaySuccess(payOrder);

        // 发送支付成功消息
        try {
            rocketMQTemplate.convertAndSend(MqConst.TOPIC_PAY_SUCCESS, payOrder.getOrderSn());
            // 同时发送订单支付消息给消息服务（用于推送通知）
            sendOrderPayMessage(payOrder);
        } catch (Exception e) {
            log.warn("发送支付成功消息失败, orderSn={}", payOrder.getOrderSn(), e);
        }
        log.info("支付成功, paySn={}, orderSn={}", paySn, payOrder.getOrderSn());
        return "SUCCESS";
    }

    private void notifyOrderPaySuccess(PayOrder payOrder) {
        try {
            orderFeignClient.payCallback(payOrder.getOrderSn(), payOrder.getPaySn(), payOrder.getPayChannel());
        } catch (Exception e) {
            log.warn("同步通知订单服务支付状态失败, orderSn={}", payOrder.getOrderSn(), e);
        }
    }

    /**
     * 退款
     */
    @Transactional(rollbackFor = Exception.class)
    public void refund(String orderSn, BigDecimal refundAmount, String reason) {
        PayOrder payOrder = payOrderMapper.selectOne(
                new LambdaQueryWrapper<PayOrder>()
                        .eq(PayOrder::getOrderSn, orderSn)
                        .eq(PayOrder::getStatus, 1));
        if (payOrder == null) {
            throw new BizException(ErrorCode.REFUND_FAILED);
        }

        // 调用第三方退款API（模拟）
        payOrder.setStatus(3); // 已退款
        payOrderMapper.updateById(payOrder);

        // 发送退款成功消息
        rocketMQTemplate.convertAndSend(MqConst.TOPIC_REFUND, orderSn);
        log.info("退款成功, orderSn={}, amount={}", orderSn, refundAmount);
    }

    /**
     * 查询支付状态
     */
    public PayOrder getPayStatus(String orderSn) {
        return payOrderMapper.selectOne(
                new LambdaQueryWrapper<PayOrder>()
                        .eq(PayOrder::getOrderSn, orderSn)
                        .orderByDesc(PayOrder::getCreateTime)
                        .last("LIMIT 1"));
    }

    /**
     * 余额支付
     */
    private void handleBalancePay(PayOrder payOrder) {
        // TODO: 调用用户余额扣款接口
        payOrder.setStatus(1);
        payOrder.setTradeNo("BALANCE_" + payOrder.getPaySn());
        payOrder.setPayTime(LocalDateTime.now());
        payOrderMapper.updateById(payOrder);

        // 同步通知订单服务更新订单状态
        notifyOrderPaySuccess(payOrder);

        // 发送支付成功消息
        try {
            rocketMQTemplate.convertAndSend(MqConst.TOPIC_PAY_SUCCESS, payOrder.getOrderSn());
            // 同时发送订单支付消息给消息服务（用于推送通知）
            sendOrderPayMessage(payOrder);
        } catch (Exception e) {
            log.warn("发送支付成功消息失败, orderSn={}", payOrder.getOrderSn(), e);
        }
    }

    /**
     * 发送订单支付消息（JSON格式），供消息服务消费
     */
    private void sendOrderPayMessage(PayOrder payOrder) {
        try {
            String jsonMsg = String.format(
                "{\"userId\":%d,\"orderSn\":\"%s\",\"payAmount\":%s}",
                payOrder.getUserId(), payOrder.getOrderSn(), payOrder.getAmount().toString());
            rocketMQTemplate.convertAndSend(MqConst.TOPIC_ORDER_PAY, jsonMsg);
            log.info("已发送订单支付通知消息: orderSn={}, userId={}", payOrder.getOrderSn(), payOrder.getUserId());
        } catch (Exception e) {
            log.warn("发送订单支付通知消息失败: orderSn={}", payOrder.getOrderSn(), e);
        }
    }
}
