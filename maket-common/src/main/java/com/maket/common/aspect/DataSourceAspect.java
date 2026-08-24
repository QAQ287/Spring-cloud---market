package com.maket.common.aspect;

import com.maket.common.annotation.ReadDataSource;
import com.maket.common.annotation.WriteDataSource;
import com.maket.common.config.DataSourceContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;

/**
 * 数据源切换切面
 */
@Aspect
@Component
public class DataSourceAspect {

    private static final Logger log = LoggerFactory.getLogger(DataSourceAspect.class);

    @Pointcut("@annotation(com.maket.common.annotation.ReadDataSource)")
    public void readPointcut() {
    }

    @Pointcut("@annotation(com.maket.common.annotation.WriteDataSource)")
    public void writePointcut() {
    }

    @Before("readPointcut()")
    public void setReadDataSource() {
        DataSourceContextHolder.setDataSourceType(DataSourceContextHolder.DataSourceType.SLAVE);
        log.debug("切换到读数据源");
    }

    @Before("writePointcut()")
    public void setWriteDataSource() {
        DataSourceContextHolder.setDataSourceType(DataSourceContextHolder.DataSourceType.MASTER);
        log.debug("切换到写数据源");
    }

    @After("readPointcut() || writePointcut()")
    public void clearDataSource() {
        DataSourceContextHolder.clearDataSourceType();
        log.debug("清除数据源类型");
    }
}