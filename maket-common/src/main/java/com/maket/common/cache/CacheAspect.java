package com.maket.common.cache;

import cn.hutool.json.JSONUtil;
import com.maket.common.utils.RedisUtil;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * 缓存切面
 */
@Aspect
@Component
public class CacheAspect {

    private static final Logger log = LoggerFactory.getLogger(CacheAspect.class);

    private final RedisUtil redisUtil;

    public CacheAspect(RedisUtil redisUtil) {
        this.redisUtil = redisUtil;
    }

    @Pointcut("@annotation(com.maket.common.cache.Cacheable)")
    public void cacheablePointcut() {
    }

    @Pointcut("@annotation(com.maket.common.cache.CacheEvict)")
    public void cacheEvictPointcut() {
    }

    @Around("cacheablePointcut()")
    public Object cacheable(ProceedingJoinPoint joinPoint) throws Throwable {
        Method method = getMethod(joinPoint);
        Cacheable annotation = method.getAnnotation(Cacheable.class);
        
        String cacheKey = buildCacheKey(annotation.key(), joinPoint, annotation.useParams());
        
        // 先从缓存获取
        Object cachedValue = redisUtil.get(cacheKey);
        if (cachedValue != null) {
            log.debug("命中缓存: {}", cacheKey);
            Object deserialized = deserialize(cachedValue, method);
            // 反序列化成功则直接返回，失败则回源执行方法
            if (deserialized != null) {
                return deserialized;
            }
            log.warn("缓存反序列化失败，回源执行: {}", cacheKey);
        }
        
        // 执行方法
        Object result = joinPoint.proceed();
        
        // 写入缓存
        if (result != null) {
            redisUtil.set(cacheKey, JSONUtil.toJsonStr(result), annotation.expire(), annotation.unit());
            log.debug("写入缓存: {}", cacheKey);
        }
        
        return result;
    }

    @Around("cacheEvictPointcut()")
    public Object cacheEvict(ProceedingJoinPoint joinPoint) throws Throwable {
        Method method = getMethod(joinPoint);
        CacheEvict annotation = method.getAnnotation(CacheEvict.class);
        
        // 执行方法
        Object result = joinPoint.proceed();
        
        // 清除缓存
        for (String key : annotation.keys()) {
            redisUtil.delete(key);
            // 清除以该前缀开头的所有缓存
            redisUtil.deleteByPrefix(key);
            log.debug("清除缓存: {}", key);
        }
        
        return result;
    }

    private Method getMethod(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        return signature.getMethod();
    }

    private String buildCacheKey(String prefix, ProceedingJoinPoint joinPoint, boolean useParams) {
        StringBuilder key = new StringBuilder(prefix);
        if (useParams) {
            Object[] args = joinPoint.getArgs();
            if (args != null && args.length > 0) {
                for (Object arg : args) {
                    key.append(":").append(arg == null ? "null" : arg.toString());
                }
            }
        }
        return key.toString();
    }

    private Object deserialize(Object cachedValue, Method method) {
        try {
            if (cachedValue instanceof String) {
                String json = (String) cachedValue;
                // 优先使用 TypeReference 处理泛型返回类型（如 List<Banner>）
                java.lang.reflect.Type genericReturnType = method.getGenericReturnType();
                return cn.hutool.json.JSONUtil.parse(json).toBean(genericReturnType);
            }
            return cachedValue;
        } catch (Exception e) {
            log.warn("反序列化缓存失败", e);
            return null;
        }
    }
}