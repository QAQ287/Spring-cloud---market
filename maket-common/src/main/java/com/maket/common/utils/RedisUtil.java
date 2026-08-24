package com.maket.common.utils;

import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.Optional;

/**
 * Redis 工具类
 */
@Slf4j
@Component
public class RedisUtil {

    private final Optional<StringRedisTemplate> redisTemplate;
    private final Optional<RedissonClient> redissonClient;

    public RedisUtil(Optional<StringRedisTemplate> redisTemplate,
                     Optional<RedissonClient> redissonClient) {
        this.redisTemplate = redisTemplate;
        this.redissonClient = redissonClient;
    }

    /**
     * 执行 Lua 脚本（高并发原子操作）
     */
    public <T> T execute(RedisScript<T> script, List<String> keys, Object... args) {
        return redisTemplate.map(rt -> rt.execute(script, keys, args)).orElse(null);
    }

    /**
     * 获取原生 StringRedisTemplate（高级操作）
     */
    public Optional<StringRedisTemplate> getRedisTemplate() {
        return redisTemplate;
    }

    public void set(String key, String value) {
        redisTemplate.ifPresentOrElse(
            rt -> rt.opsForValue().set(key, value),
            () -> log.warn("Redis not available, skipping set: {}", key)
        );
    }

    public void set(String key, String value, long timeout, TimeUnit unit) {
        redisTemplate.ifPresentOrElse(
            rt -> rt.opsForValue().set(key, value, timeout, unit),
            () -> log.warn("Redis not available, skipping set with timeout: {}", key)
        );
    }

    public String get(String key) {
        return redisTemplate.map(rt -> rt.opsForValue().get(key)).orElse(null);
    }

    public Boolean delete(String key) {
        return redisTemplate.map(rt -> rt.delete(key)).orElse(false);
    }

    public Boolean hasKey(String key) {
        return redisTemplate.map(rt -> rt.hasKey(key)).orElse(false);
    }

    public Boolean expire(String key, long timeout, TimeUnit unit) {
        return redisTemplate.map(rt -> rt.expire(key, timeout, unit)).orElse(false);
    }

    public Long increment(String key) {
        return redisTemplate.map(rt -> rt.opsForValue().increment(key)).orElse(null);
    }

    public Long increment(String key, long delta) {
        return redisTemplate.map(rt -> rt.opsForValue().increment(key, delta)).orElse(null);
    }

    public Long decrement(String key) {
        return redisTemplate.map(rt -> rt.opsForValue().decrement(key)).orElse(null);
    }

    // ==================== Redisson 分布式锁 ====================

    /**
     * 获取 Redisson 分布式锁（推荐使用）
     * <p>
     * leaseTime 语义：
     * - leaseTime = -1：启用 WatchDog 自动续期（默认 30s，每 10s 续期），适合业务时间不可控场景（缓存重建）
     * - leaseTime > 0：固定租约时间，到期自动释放，适合幂等锁（防重复提交）
     * <p>
     * waitTime 语义：
     * - waitTime = 0：不等待，抢不到立即返回 null
     * - waitTime > 0：最多等待 N 个时间单位
     *
     * @return 获取成功返回 RLock，失败返回 null
     */
    public RLock tryGetLock(String key, long waitTime, long leaseTime, TimeUnit unit) {
        return redissonClient.map(client -> {
            RLock lock = client.getLock(key);
            try {
                boolean acquired = lock.tryLock(waitTime, leaseTime, unit);
                return acquired ? lock : null;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("获取 Redisson 锁被中断, key={}", key);
                return null;
            }
        }).orElse(null);
    }

    /**
     * 释放 Redisson 分布式锁
     * 内部通过 Lua 脚本原子校验线程 ID 后释放，避免误删他人锁
     */
    public void unlock(RLock lock) {
        if (lock == null) {
            return;
        }
        try {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        } catch (Exception e) {
            log.warn("释放 Redisson 锁失败: {}", e.getMessage());
        }
    }

    // ==================== 兼容旧 API（已废弃，请迁移到 tryGetLock） ====================

    /**
     * @deprecated 使用 {@link #tryGetLock} 替代
     * 旧 SETNX 实现存在锁误删和无法续期缺陷
     */
    @Deprecated
    public Boolean tryLock(String key, String value, long timeout, TimeUnit unit) {
        return redisTemplate.map(rt -> rt.opsForValue().setIfAbsent(key, value, timeout, unit)).orElse(false);
    }

    /**
     * @deprecated 使用 {@link #unlock(RLock)} 替代
     */
    @Deprecated
    public void unlock(String key) {
        redisTemplate.ifPresentOrElse(
            rt -> rt.delete(key),
            () -> log.warn("Redis not available, skipping unlock: {}", key)
        );
    }

    /**
     * 按前缀删除缓存
     */
    public void deleteByPrefix(String prefix) {
        redisTemplate.ifPresentOrElse(rt -> {
            java.util.Set<String> keys = rt.keys(prefix + "*");
            if (keys != null && !keys.isEmpty()) {
                rt.delete(keys);
            }
        }, () -> log.warn("Redis not available, skipping deleteByPrefix: {}", prefix));
    }
}
