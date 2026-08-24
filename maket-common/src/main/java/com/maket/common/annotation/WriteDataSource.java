package com.maket.common.annotation;

import java.lang.annotation.*;

/**
 * 写数据源注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface WriteDataSource {
}