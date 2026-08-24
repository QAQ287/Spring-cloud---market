package com.maket.common.cache;

import java.lang.annotation.*;

/**
 * 缓存清除注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CacheEvict {

    /**
     * 要清除的缓存键前缀
     */
    String[] keys();
}