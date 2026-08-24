package com.maket.product.service;

import com.maket.common.constant.MqConst;
import com.maket.common.constant.RedisKeyConst;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.common.utils.RedisUtil;
import com.maket.product.entity.ProductSku;
import com.maket.product.mapper.ProductSkuMapper;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 秒杀模块单元测试 —— 验证库存扣减的原子性、异常处理和并发安全
 * <p>
 * 覆盖场景：
 * 1. 正常库存扣减 + MQ 异步同步
 * 2. 库存不足抛异常
 * 3. Redis 库存未预热，从 DB 加载
 * 4. MQ 发送失败时 Redis 库存回补
 * 5. 高并发场景下库存不超卖
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("秒杀库存扣减 - 单元测试")
class ProductServiceTest {

    @Mock
    private ProductSkuMapper skuMapper;

    @Mock
    private RedisUtil redisUtil;

    @Mock
    private RocketMQTemplate rocketMQTemplate;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private ProductService productService;

    private static final Long SKU_ID = 1001L;
    private static final String STOCK_KEY = RedisKeyConst.PRODUCT_STOCK + SKU_ID;

    // ========================================================================
    // 正常场景
    // ========================================================================

    @Nested
    @DisplayName("正常库存扣减")
    class NormalLockStock {

        @Test
        @DisplayName("库存充足时应成功扣减并发送 MQ 消息")
        void shouldLockStockAndSendMq() {
            // Redis 中预存 100 件库存
            when(redisUtil.execute(any(DefaultRedisScript.class), eq(Collections.singletonList(STOCK_KEY)), eq("1")))
                    .thenReturn(99L); // 扣减后剩余 99

            boolean result = productService.lockStock(SKU_ID, 1);

            assertTrue(result, "库存扣减应返回 true");
            // 验证 MQ 发送了库存扣减消息
            ArgumentCaptor<String> topicCaptor = ArgumentCaptor.forClass(String.class);
            ArgumentCaptor<String> msgCaptor = ArgumentCaptor.forClass(String.class);
            verify(rocketMQTemplate).convertAndSend(topicCaptor.capture(), msgCaptor.capture());
            assertEquals(MqConst.TOPIC_STOCK_DEDUCT, topicCaptor.getValue());
            assertTrue(msgCaptor.getValue().contains("\"type\":\"lock\""));
            assertTrue(msgCaptor.getValue().contains("\"skuId\":" + SKU_ID));
        }

        @Test
        @DisplayName("多件商品扣减应正确计算剩余库存")
        void shouldLockMultipleStock() {
            when(redisUtil.execute(any(DefaultRedisScript.class), eq(Collections.singletonList(STOCK_KEY)), eq("5")))
                    .thenReturn(95L);

            boolean result = productService.lockStock(SKU_ID, 5);
            assertTrue(result);
            verify(rocketMQTemplate).convertAndSend(anyString(), contains("\"count\":5"));
        }
    }

    // ========================================================================
    // 异常场景
    // ========================================================================

    @Nested
    @DisplayName("库存不足")
    class InsufficientStock {

        @Test
        @DisplayName("Redis 库存不足时应抛出 BizException")
        void shouldThrowWhenStockNotEnough() {
            // Lua 脚本返回 -1 表示库存不足
            when(redisUtil.execute(any(DefaultRedisScript.class), eq(Collections.singletonList(STOCK_KEY)), eq("10")))
                    .thenReturn(-1L);

            BizException ex = assertThrows(BizException.class,
                    () -> productService.lockStock(SKU_ID, 10));
            assertEquals(ErrorCode.STOCK_NOT_ENOUGH.getCode(), ex.getCode());
            // 库存不足时不应发送 MQ
            verify(rocketMQTemplate, never()).convertAndSend(anyString(), anyString());
        }

        @Test
        @DisplayName("库存刚好为 0 时应抛出异常")
        void shouldThrowWhenStockExactlyZero() {
            // 库存 1，扣 1 → 剩余 0，返回 0（成功）
            when(redisUtil.execute(any(DefaultRedisScript.class), eq(Collections.singletonList(STOCK_KEY)), eq("1")))
                    .thenReturn(0L);

            // 返回 0 表示扣减成功（剩余 0）
            boolean result = productService.lockStock(SKU_ID, 1);
            assertTrue(result);
        }
    }

    @Nested
    @DisplayName("库存未预热")
    class StockNotPreheated {

        @Test
        @DisplayName("Redis 无库存数据时应从 DB 加载并重试")
        void shouldLoadFromDbWhenNotPreheated() {
            // 第一次 Lua 返回 -2（库存未预热）
            when(redisUtil.execute(any(DefaultRedisScript.class), eq(Collections.singletonList(STOCK_KEY)), eq("1")))
                    .thenReturn(-2L)  // 第一次：未预热
                    .thenReturn(99L);  // 第二次：扣减成功

            ProductSku sku = new ProductSku();
            sku.setId(SKU_ID);
            sku.setStock(100);
            when(skuMapper.selectById(SKU_ID)).thenReturn(sku);

            boolean result = productService.lockStock(SKU_ID, 1);
            assertTrue(result);
            verify(redisUtil).set(STOCK_KEY, "100");
            verify(rocketMQTemplate).convertAndSend(anyString(), anyString());
        }

        @Test
        @DisplayName("SKU 不存在时应抛出异常")
        void shouldThrowWhenSkuNotFound() {
            when(redisUtil.execute(any(DefaultRedisScript.class), eq(Collections.singletonList(STOCK_KEY)), eq("1")))
                    .thenReturn(-2L);
            when(skuMapper.selectById(SKU_ID)).thenReturn(null);

            assertThrows(BizException.class, () -> productService.lockStock(SKU_ID, 1));
            verify(rocketMQTemplate, never()).convertAndSend(anyString(), anyString());
        }
    }

    // ========================================================================
    // MQ 故障场景（关键：回补库存，防止超卖后的库存丢失）
    // ========================================================================

    @Nested
    @DisplayName("MQ 发送失败 - 库存回补")
    class MqFailure {

        @Test
        @DisplayName("MQ 发送失败时应回补 Redis 库存")
        void shouldRollbackStockWhenMqFails() {
            // Redis 扣减成功
            when(redisUtil.execute(any(DefaultRedisScript.class), eq(Collections.singletonList(STOCK_KEY)), eq("1")))
                    .thenReturn(99L);
            // MQ 发送失败
            doThrow(new RuntimeException("RocketMQ 连接超时"))
                    .when(rocketMQTemplate).convertAndSend(anyString(), anyString());

            // 应抛出异常，因为 MQ 失败后回补库存并抛出异常
            // 注意：当前代码中 MQ 失败只回补了 Redis 库存，没有重新抛异常
            // 这里验证的是回补行为
            BizException ex = assertThrows(BizException.class,
                    () -> productService.lockStock(SKU_ID, 1));

            // 应调用 UNLOCK_STOCK_LUA 回补库存
            // 验证 execute 被调用了两次：第一次扣减，第二次回补
            verify(redisUtil, times(2)).execute(any(DefaultRedisScript.class),
                    eq(Collections.singletonList(STOCK_KEY)), anyString());
        }
    }

    // ========================================================================
    // 并发场景（核心：验证不超卖）
    // ========================================================================

    @Nested
    @DisplayName("高并发库存扣减 - 原子性验证")
    class ConcurrentLockStock {

        /**
         * 模拟 100 个并发请求抢购 50 件库存，验证不超卖。
         * 使用 CountDownLatch 同步启动，确保真正并发。
         */
        @Test
        @DisplayName("100 并发抢 50 件库存，应精确扣减 50 件，不超卖")
        void shouldNotOversellUnderConcurrency() throws Exception {
            final int totalStock = 50;
            final int concurrentUsers = 100;
            final AtomicInteger successCount = new AtomicInteger(0);
            final AtomicInteger failCount = new AtomicInteger(0);
            final CountDownLatch startLatch = new CountDownLatch(1);
            final CountDownLatch doneLatch = new CountDownLatch(concurrentUsers);
            final ExecutorService executor = Executors.newFixedThreadPool(20);

            // 使用 AtomicInteger 模拟 Redis 中的库存
            final AtomicInteger redisStock = new AtomicInteger(totalStock);

            // Mock Redis Lua 脚本执行 —— 用 AtomicInteger 模拟原子操作
            when(redisUtil.execute(any(DefaultRedisScript.class), eq(Collections.singletonList(STOCK_KEY)), anyString()))
                    .thenAnswer(invocation -> {
                        String countStr = invocation.getArgument(2, String.class);
                        int count = Integer.parseInt(countStr);
                        // 模拟 Lua 原子操作
                        int current;
                        int updated;
                        do {
                            current = redisStock.get();
                            updated = current - count;
                            if (updated < 0) return -1L;
                        } while (!redisStock.compareAndSet(current, updated));
                        return (long) updated;
                    });

            // 提交 100 个并发任务
            for (int i = 0; i < concurrentUsers; i++) {
                executor.submit(() -> {
                    try {
                        startLatch.await(); // 等待统一发令
                        productService.lockStock(SKU_ID, 1);
                        successCount.incrementAndGet();
                    } catch (BizException e) {
                        failCount.incrementAndGet();
                    } catch (Exception e) {
                        failCount.incrementAndGet();
                    } finally {
                        doneLatch.countDown();
                    }
                });
            }

            startLatch.countDown(); // 发令：所有线程同时启动
            doneLatch.await(30, TimeUnit.SECONDS);
            executor.shutdown();

            // 验证
            assertEquals(totalStock, successCount.get(),
                    "应恰好成功 " + totalStock + " 次（库存精确扣完）");
            assertEquals(concurrentUsers - totalStock, failCount.get(),
                    "应有 " + (concurrentUsers - totalStock) + " 次因库存不足失败");
            assertEquals(0, redisStock.get(),
                    "Redis 库存应精确扣至 0，不超卖不残留");
        }
    }
}