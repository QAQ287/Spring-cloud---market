package com.maket.pay.service;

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
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.redisson.api.RLock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 支付回调单元测试 —— 验证支付通知的幂等性、异常处理和双保险机制
 * <p>
 * 覆盖场景：
 * 1. 正常支付回调 → 更新支付单 + Feign 通知订单 + MQ 通知
 * 2. 重复回调 → 幂等返回 SUCCESS
 * 3. 支付单不存在 → 返回 FAIL
 * 4. Feign 通知失败 → MQ 仍正常发送（双保险：单路故障不影响另一路）
 * 5. MQ 发送失败 → 不影响主流程，不抛异常
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("支付回调 - 单元测试")
class PayServiceTest {

    @Mock
    private PayOrderMapper payOrderMapper;

    @Mock
    private RedisUtil redisUtil;

    @Mock
    private RocketMQTemplate rocketMQTemplate;

    @Mock
    private OrderFeignClient orderFeignClient;

    @Mock
    private UserFeign userFeign;

    @InjectMocks
    private PayService payService;

    private static final String PAY_SN = "PAY20240601000001";
    private static final String ORDER_SN = "ORD20240601000001";
    private static final String TRADE_NO = "WX_TRADE_20240601";
    private static final String NOTIFY_DATA = "{\"transaction_id\":\"420000123456\"}";
    private static final Long USER_ID = 1001L;

    private PayOrder buildPayOrder(int status) {
        PayOrder order = new PayOrder();
        order.setPaySn(PAY_SN);
        order.setOrderSn(ORDER_SN);
        order.setUserId(USER_ID);
        order.setAmount(new BigDecimal("99.00"));
        order.setPayChannel(0); // 微信
        order.setStatus(status);
        order.setTradeNo(status == 0 ? null : TRADE_NO);
        order.setPayTime(status == 0 ? null : LocalDateTime.now());
        return order;
    }

    // ========================================================================
    // 正常场景
    // ========================================================================

    @Nested
    @DisplayName("正常支付回调")
    class NormalPayNotify {

        @Test
        @DisplayName("支付回调应更新支付单状态、通知订单服务、发送 MQ")
        void shouldHandlePayNotifySuccessfully() {
            PayOrder payOrder = buildPayOrder(0); // 待支付
            when(payOrderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(payOrder);
            when(orderFeignClient.payCallback(ORDER_SN, PAY_SN, 0)).thenReturn(R.ok());

            String result = payService.handlePayNotify(PAY_SN, TRADE_NO, NOTIFY_DATA);

            // 1. 返回 SUCCESS
            assertEquals("SUCCESS", result);

            // 2. 支付单状态已更新
            assertEquals(1, payOrder.getStatus());
            assertEquals(TRADE_NO, payOrder.getTradeNo());
            assertNotNull(payOrder.getPayTime());
            assertEquals(NOTIFY_DATA, payOrder.getNotifyData());
            verify(payOrderMapper).updateById(payOrder);

            // 3. Feign 同步通知订单服务
            verify(orderFeignClient).payCallback(ORDER_SN, PAY_SN, 0);

            // 4. MQ 异步通知（双保险）
            verify(rocketMQTemplate).convertAndSend(eq(MqConst.TOPIC_PAY_SUCCESS), contains(ORDER_SN));
            verify(rocketMQTemplate, never()).convertAndSend(eq(MqConst.TOPIC_ORDER_PAY), anyString());
        }
    }

    // ========================================================================
    // 幂等性场景（关键：防止重复通知导致重复发货）
    // ========================================================================

    @Nested
    @DisplayName("幂等性验证")
    class Idempotent {

        @Test
        @DisplayName("已支付订单重复回调应幂等返回 SUCCESS")
        void shouldReturnSuccessWhenAlreadyPaid() {
            PayOrder payOrder = buildPayOrder(1); // 已支付
            when(payOrderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(payOrder);

            String result = payService.handlePayNotify(PAY_SN, TRADE_NO, NOTIFY_DATA);

            assertEquals("SUCCESS", result, "已支付订单应返回 SUCCESS（幂等）");
            // 不应重复更新支付单
            verify(payOrderMapper, never()).updateById(any());
            // 不应重复通知订单服务
            verify(orderFeignClient, never()).payCallback(anyString(), anyString(), anyInt());
            // 不应重复发送 MQ
            verify(rocketMQTemplate, never()).convertAndSend(anyString(), anyString());
        }

        @Test
        @DisplayName("已退款订单重复回调应幂等返回 SUCCESS")
        void shouldReturnSuccessWhenAlreadyRefunded() {
            PayOrder payOrder = buildPayOrder(3); // 已退款
            when(payOrderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(payOrder);

            String result = payService.handlePayNotify(PAY_SN, TRADE_NO, NOTIFY_DATA);

            assertEquals("SUCCESS", result);
            verify(payOrderMapper, never()).updateById(any());
        }
    }

    // ========================================================================
    // 异常场景
    // ========================================================================

    @Nested
    @DisplayName("异常场景")
    class ExceptionCases {

        @Test
        @DisplayName("支付单不存在时应返回 FAIL")
        void shouldReturnFailWhenPayOrderNotFound() {
            when(payOrderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

            String result = payService.handlePayNotify(PAY_SN, TRADE_NO, NOTIFY_DATA);

            assertEquals("FAIL", result, "支付单不存在应返回 FAIL");
            verify(payOrderMapper, never()).updateById(any());
            verify(orderFeignClient, never()).payCallback(anyString(), anyString(), anyInt());
        }
    }

    // ========================================================================
    // 双保险机制验证（关键：Feign 失败不影响 MQ 发送）
    // ========================================================================

    @Nested
    @DisplayName("双保险机制 - Feign 失败不影响 MQ")
    class DualInsurance {

        @Test
        @DisplayName("Feign 通知订单服务失败时，MQ 仍应正常发送")
        void shouldStillSendMqWhenFeignFails() {
            PayOrder payOrder = buildPayOrder(0);
            when(payOrderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(payOrder);
            // Feign 调用抛出异常（模拟网络抖动）
            doThrow(new RuntimeException("Order service unavailable"))
                    .when(orderFeignClient).payCallback(ORDER_SN, PAY_SN, 0);

            assertThrows(BizException.class, () -> payService.handlePayNotify(PAY_SN, TRADE_NO, NOTIFY_DATA));
            verify(payOrderMapper, never()).updateById(any());
            verify(rocketMQTemplate).convertAndSend(eq(MqConst.TOPIC_PAY_SUCCESS), contains(ORDER_SN));
            verify(rocketMQTemplate, never()).convertAndSend(eq(MqConst.TOPIC_ORDER_PAY), anyString());
        }

        @Test
        @DisplayName("MQ 发送失败时不应抛出异常，不影响支付单状态更新")
        void shouldNotThrowWhenMqFails() {
            PayOrder payOrder = buildPayOrder(0);
            when(payOrderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(payOrder);
            when(orderFeignClient.payCallback(ORDER_SN, PAY_SN, 0)).thenReturn(R.ok());
            doThrow(new RuntimeException("RocketMQ broker down"))
                    .when(rocketMQTemplate).convertAndSend(anyString(), anyString());

            // 不应抛出异常（当前代码中 catch 了 MQ 异常）
            String result = payService.handlePayNotify(PAY_SN, TRADE_NO, NOTIFY_DATA);

            assertEquals("SUCCESS", result, "MQ 失败不应影响支付回调结果");
            // 支付单状态已更新
            assertEquals(1, payOrder.getStatus());
            verify(payOrderMapper).updateById(payOrder);
            // Feign 通知正常
            verify(orderFeignClient).payCallback(ORDER_SN, PAY_SN, 0);
        }
    }

    // ========================================================================
    // 创建支付单 - 防重复
    // ========================================================================

    @Nested
    @DisplayName("创建支付单 - 防重复支付")
    class CreatePayOrder {

        @Test
        @DisplayName("并发创建支付单时应通过分布式锁防重复")
        void shouldPreventDuplicatePayOrder() {
            // 获取 Redisson 锁失败（已有其他请求在处理）
            when(redisUtil.tryGetLock(eq("pay:lock:" + ORDER_SN), eq(0L), eq(5L), eq(TimeUnit.SECONDS)))
                    .thenReturn(null);

            BizException ex = assertThrows(BizException.class,
                    () -> payService.createPayOrder(ORDER_SN, new BigDecimal("99.00"), 0, USER_ID));

            assertEquals(ErrorCode.PAY_REPEAT.getCode(), ex.getCode());
            verify(payOrderMapper, never()).insert(any());
        }

        @Test
        @DisplayName("已支付的订单不应重复创建支付单")
        void shouldRejectAlreadyPaidOrder() {
            RLock mockLock = mock(RLock.class);
            when(redisUtil.tryGetLock(eq("pay:lock:" + ORDER_SN), eq(0L), eq(5L), eq(TimeUnit.SECONDS)))
                    .thenReturn(mockLock);
            when(orderFeignClient.getPayInfo(ORDER_SN)).thenReturn(R.ok(Map.of(
                    "userId", USER_ID,
                    "status", 0,
                    "payAmount", new BigDecimal("99.00"))));
            when(payOrderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

            BizException ex = assertThrows(BizException.class,
                    () -> payService.createPayOrder(ORDER_SN, new BigDecimal("99.00"), 0, USER_ID));

            assertEquals(ErrorCode.ORDER_ALREADY_PAID.getCode(), ex.getCode());
            verify(payOrderMapper, never()).insert(any());
            verify(redisUtil).unlock(mockLock);
        }
    }
}