package com.maket.pay.service;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.common.constant.MqConst;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.common.result.R;
import com.maket.common.utils.RedisUtil;
import com.maket.pay.entity.PayOrder;
import com.maket.pay.feign.OrderFeignClient;
import com.maket.pay.feign.UserFeign;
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
    private final UserFeign userFeign;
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
            R<java.util.Map<String, Object>> infoR = orderFeignClient.getPayInfo(orderSn);
            if (infoR == null || !infoR.isSuccess() || infoR.getData() == null) {
                throw new BizException(infoR != null && infoR.getMsg() != null ? infoR.getMsg() : "订单不存在");
            }
            java.util.Map<String, Object> info = infoR.getData();
            Long orderUserId = asLong(info.get("userId"));
            if (orderUserId == null || !orderUserId.equals(userId)) {
                throw new BizException(ErrorCode.ORDER_NOT_FOUND);
            }
            Integer status = asInt(info.get("status"));
            if (status == null || status != 0) {
                throw new BizException(ErrorCode.ORDER_STATUS_ERROR);
            }
            BigDecimal payAmount = money(info.get("payAmount"));
            if (amount != null && amount.compareTo(payAmount) != 0) {
                log.warn("忽略前端支付金额, orderSn={}, clientAmount={}, payAmount={}", orderSn, amount, payAmount);
            }

            // 检查是否已支付
            Long count = payOrderMapper.selectCount(
                    new LambdaQueryWrapper<PayOrder>()
                            .eq(PayOrder::getOrderSn, orderSn)
                            .eq(PayOrder::getStatus, 1));
            String remark = info.get("remark") == null ? "" : info.get("remark").toString();
            if (count > 0 && !remark.startsWith("预售尾款-")) {
                throw new BizException(ErrorCode.ORDER_ALREADY_PAID);
            }

            // 创建支付流水
            PayOrder payOrder = new PayOrder();
            payOrder.setPaySn("PAY" + SNOWFLAKE.nextIdStr());
            payOrder.setOrderSn(orderSn);
            payOrder.setUserId(userId);
            payOrder.setAmount(payAmount);
            payOrder.setPayChannel(payChannel);
            payOrder.setStatus(0);
            payOrderMapper.insert(payOrder);

            // 调用第三方支付接口（模拟）
            Map<String, Object> result = new HashMap<>();
            result.put("paySn", payOrder.getPaySn());
            result.put("orderSn", orderSn);
            result.put("amount", payOrder.getAmount());
            result.put("payChannel", payChannel);

            if (payChannel != null && payChannel == 2) {
                R<Void> deducted = userFeign.changeBalance(userId, payAmount, 2, "PAY:" + payOrder.getPaySn(), "余额支付");
                if (deducted == null || !deducted.isSuccess()) {
                    throw new BizException(deducted != null && deducted.getMsg() != null ? deducted.getMsg() : "余额扣减失败");
                }
                try {
                    R<Void> callback = orderFeignClient.payCallback(orderSn, payOrder.getPaySn(), payChannel);
                    if (callback == null || !callback.isSuccess()) {
                        throw new BizException(callback != null && callback.getMsg() != null ? callback.getMsg() : "订单状态更新失败");
                    }
                } catch (RuntimeException ex) {
                    try {
                        userFeign.changeBalance(userId, payAmount, 1, "PAY-ROLLBACK:" + payOrder.getPaySn(), "余额支付回滚");
                    } catch (Exception rollbackEx) {
                        log.error("余额回滚失败, paySn={}", payOrder.getPaySn(), rollbackEx);
                    }
                    throw ex;
                }
                payOrder.setStatus(1);
                payOrder.setTradeNo("BAL" + payOrder.getPaySn());
                payOrder.setPayTime(LocalDateTime.now());
                payOrderMapper.updateById(payOrder);
                result.put("paid", true);
                return result;
            }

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
                default -> throw new BizException("不支持的支付渠道");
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

        R<Void> callback;
        try {
            callback = orderFeignClient.payCallback(payOrder.getOrderSn(), payOrder.getPaySn(), payOrder.getPayChannel());
        } catch (Exception e) {
            publishPaySuccess(payOrder);
            throw new BizException("订单状态更新失败");
        }
        if (callback == null || !callback.isSuccess()) {
            publishPaySuccess(payOrder);
            throw new BizException(callback != null && callback.getMsg() != null ? callback.getMsg() : "订单状态更新失败");
        }

        payOrder.setStatus(1);
        payOrder.setTradeNo(tradeNo);
        payOrder.setPayTime(LocalDateTime.now());
        payOrder.setNotifyData(notifyData);
        payOrderMapper.updateById(payOrder);
        publishPaySuccess(payOrder);
        log.info("支付成功, paySn={}, orderSn={}", paySn, payOrder.getOrderSn());
        return "SUCCESS";
    }

    private void publishPaySuccess(PayOrder payOrder) {
        try {
            String json = String.format("{\"orderSn\":\"%s\",\"paySn\":\"%s\",\"payType\":%d}",
                    payOrder.getOrderSn(), payOrder.getPaySn(), payOrder.getPayChannel());
            rocketMQTemplate.convertAndSend(MqConst.TOPIC_PAY_SUCCESS, json);
        } catch (Exception e) {
            log.warn("发送支付成功补偿消息失败, orderSn={}", payOrder.getOrderSn(), e);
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
        if (refundAmount == null || payOrder.getAmount() == null
                || refundAmount.compareTo(payOrder.getAmount()) > 0) {
            throw new BizException("退款金额超过实付金额");
        }
        if (payOrder.getPayChannel() != null && payOrder.getPayChannel() == 2) {
            R<Void> credited = userFeign.changeBalance(payOrder.getUserId(), refundAmount, 1,
                    "REFUND:" + orderSn, reason);
            if (credited == null || !credited.isSuccess()) {
                throw new BizException(credited != null && credited.getMsg() != null ? credited.getMsg() : "余额退回失败");
            }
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

    private BigDecimal money(Object value) {
        if (value == null) {
            throw new BizException("订单金额缺失");
        }
        return new BigDecimal(value.toString());
    }

    private Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }

    private Integer asInt(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.parseInt(value.toString());
    }
}
