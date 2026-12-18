package com.maket.common.config;

import cn.dev33.satoken.stp.StpUtil;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Feign 拦截器配置 - 传递用户上下文到下游服务
 */
@Configuration
public class FeignConfig {

    @Value("${maket.internal-token:maket-internal}")
    private String internalToken;

    @Bean
    public RequestInterceptor requestInterceptor() {
        return new RequestInterceptor() {
            @Override
            public void apply(RequestTemplate template) {
                ServletRequestAttributes attributes = (ServletRequestAttributes)
                        RequestContextHolder.getRequestAttributes();
                if (attributes != null) {
                    HttpServletRequest request = attributes.getRequest();
                    // 传递用户ID（请求头没有时回退到当前登录ID，确保登录流程中Feign调用能传递用户标识）
                    String userId = request.getHeader("X-User-Id");
                    if (userId == null || userId.isEmpty()) {
                        try {
                            userId = String.valueOf(StpUtil.getLoginIdAsLong());
                        } catch (Exception ignored) {
                            // 当前线程无登录上下文
                        }
                    }
                    if (userId != null && !userId.isEmpty()) {
                        template.header("X-User-Id", userId);
                    }
                    // 传递用户角色和用户类型
                    String userRole = request.getHeader("X-User-Role");
                    if (userRole != null) {
                        template.header("X-User-Role", userRole);
                    }
                    String userType = request.getHeader("X-User-Type");
                    if (userType != null) {
                        template.header("X-User-Type", userType);
                    }
                    if (internalToken != null && !internalToken.isEmpty()) {
                        template.header("X-Internal-Token", internalToken);
                    }
                    // 传递店铺ID
                    String storeId = request.getHeader("X-Store-Id");
                    if (storeId != null) {
                        template.header("X-Store-Id", storeId);
                    }
                    // 传递Token（请求头没有时回退到当前登录Token，确保登录流程中新创建的Token能传递给下游）
                    String token = request.getHeader("satoken");
                    if (token == null || token.isEmpty()) {
                        try {
                            token = StpUtil.getTokenValue();
                        } catch (Exception ignored) {
                            // 当前线程无登录上下文
                        }
                    }
                    if (token != null && !token.isEmpty()) {
                        template.header("satoken", token);
                    }
                    // 传递请求来源
                    String traceId = request.getHeader("X-Trace-Id");
                    if (traceId != null) {
                        template.header("X-Trace-Id", traceId);
                    }
                }
            }
        };
    }
}
