package com.maket.common.annotation;

import java.lang.annotation.*;

/**
 * 读数据源注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ReadDataSource {
}