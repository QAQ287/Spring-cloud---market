package com.maket.common.aspect;

import com.maket.common.monitor.MetricsCollector;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 指标监控切面
 */
@Aspect
@Component
public class MetricsAspect {

    private static final Logger log = LoggerFactory.getLogger(MetricsAspect.class);

    private final MetricsCollector metricsCollector;

    public MetricsAspect(MetricsCollector metricsCollector) {
        this.metricsCollector = metricsCollector;
    }

    @Pointcut("execution(* com.maket..controller.*.*(..))")
    public void controllerPointcut() {
    }

    @Around("controllerPointcut()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        String endpoint = getEndpoint();
        
        metricsCollector.recordRequestStart(endpoint);
        
        try {
            Object result = joinPoint.proceed();
            metricsCollector.recordRequestEnd(endpoint, System.currentTimeMillis() - startTime, true);
            return result;
        } catch (Throwable e) {
            metricsCollector.recordRequestEnd(endpoint, System.currentTimeMillis() - startTime, false);
            throw e;
        }
    }

    private String getEndpoint() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                return request.getMethod() + " " + request.getRequestURI();
            }
        } catch (Exception e) {
            log.warn("获取请求端点失败", e);
        }
        return "unknown";
    }
}