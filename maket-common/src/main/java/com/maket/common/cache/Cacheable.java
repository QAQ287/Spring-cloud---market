package com.maket.common.cache;

import java.lang.annotation.*;
import java.util.concurrent.TimeUnit;

/**
 * 缓存注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Cacheable {

    /**
     * 缓存键前缀
     */
    String key();

    /**
     * 过期时间
     */
    long expire() default 3600;

    /**
     * 时间单位
     */
    TimeUnit unit() default TimeUnit.SECONDS;

    /**
     * 是否使用参数作为键的一部分
     */
    boolean useParams() default true;
}