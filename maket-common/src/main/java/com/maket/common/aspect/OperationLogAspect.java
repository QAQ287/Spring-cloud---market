package com.maket.common.aspect;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.maket.common.annotation.OperationLogging;
import com.maket.common.entity.OperationLog;
import com.maket.common.mapper.OperationLogMapper;
import com.maket.common.utils.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 操作日志切面
 */
@Aspect
@Component
@ConditionalOnClass(name = "com.baomidou.mybatisplus.core.mapper.BaseMapper")
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLogAspect.class);

    private final Optional<OperationLogMapper> operationLogMapper;

    public OperationLogAspect(Optional<OperationLogMapper> operationLogMapper) {
        this.operationLogMapper = operationLogMapper;
    }

    @Pointcut("@annotation(com.maket.common.annotation.OperationLogging)")
    public void operationLogPointcut() {
    }

    @Around("operationLogPointcut()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        
        // 获取请求信息
        HttpServletRequest request = getRequest();
        OperationLogging annotation = getAnnotation(joinPoint);
        
        // 构建日志对象
        OperationLog operationLog = new OperationLog();
        operationLog.setUserId(UserContext.getUserId());
        operationLog.setUsername(UserContext.getUsername());
        operationLog.setUserRole(UserContext.getUserRole());
        operationLog.setModule(annotation.module());
        operationLog.setOperation(annotation.operation());
        operationLog.setMethod(request != null ? request.getMethod() : "");
        operationLog.setUrl(request != null ? request.getRequestURI() : "");
        operationLog.setParams(buildParams(joinPoint));
        operationLog.setIp(request != null ? getClientIp(request) : "");
        operationLog.setUserAgent(request != null ? request.getHeader("User-Agent") : "");
        operationLog.setCreateTime(LocalDateTime.now());

        Object result = null;
        try {
            // 执行目标方法
            result = joinPoint.proceed();
            operationLog.setStatus(1);
            operationLog.setResult(buildResult(result));
            return result;
        } catch (Throwable e) {
            operationLog.setStatus(0);
            operationLog.setErrorMsg(e.getMessage());
            throw e;
        } finally {
            // 计算执行时长
            operationLog.setDuration(System.currentTimeMillis() - startTime);
            // 异步保存日志
            saveLogAsync(operationLog);
        }
    }

    /**
     * 异步保存日志
     */
    @Async
    public void saveLogAsync(OperationLog operationLog) {
        operationLogMapper.ifPresent(mapper -> {
            try {
                mapper.insert(operationLog);
            } catch (Exception e) {
                log.error("保存操作日志失败", e);
            }
        });
    }

    /**
     * 获取注解
     */
    private OperationLogging getAnnotation(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        return method.getAnnotation(OperationLogging.class);
    }

    /**
     * 获取请求对象
     */
    private HttpServletRequest getRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes != null ? attributes.getRequest() : null;
    }

    /**
     * 构建请求参数
     */
    private String buildParams(ProceedingJoinPoint joinPoint) {
        try {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            String[] paramNames = signature.getParameterNames();
            Object[] args = joinPoint.getArgs();
            
            if (paramNames != null && args != null && paramNames.length > 0) {
                StringBuilder params = new StringBuilder();
                for (int i = 0; i < paramNames.length; i++) {
                    if (args[i] != null) {
                        // 过滤敏感参数
                        if (isSensitiveParam(paramNames[i])) {
                            params.append(paramNames[i]).append("=******;");
                        } else {
                            // 限制参数长度
                            String value = JSONUtil.toJsonStr(args[i]);
                            if (value.length() > 1000) {
                                value = value.substring(0, 1000) + "...";
                            }
                            params.append(paramNames[i]).append("=").append(value).append(";");
                        }
                    }
                }
                return params.toString();
            }
        } catch (Exception e) {
            log.warn("构建请求参数失败", e);
        }
        return "";
    }

    /**
     * 判断是否敏感参数
     */
    private boolean isSensitiveParam(String paramName) {
        String lowerName = paramName.toLowerCase();
        return lowerName.contains("password") || lowerName.contains("secret") 
                || lowerName.contains("token") || lowerName.contains("credential");
    }

    /**
     * 构建返回结果
     */
    private String buildResult(Object result) {
        if (result == null) {
            return "";
        }
        String json = JSONUtil.toJsonStr(result);
        // 限制结果长度
        return json.length() > 2000 ? json.substring(0, 2000) + "..." : json;
    }

    /**
     * 获取客户端IP
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 处理多IP情况
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}