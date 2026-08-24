package com.maket.gateway.filter;

import cn.dev33.satoken.stp.StpUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 全局鉴权过滤器
 */
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(AuthGlobalFilter.class);

    private final StringRedisTemplate redisTemplate;

    public AuthGlobalFilter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // 白名单路径 - 不需要登录
    private static final List<String> WHITE_LIST = List.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/sms/send",
            "/api/auth/captcha",
            "/api/product/list",
            "/api/product/detail",
            "/api/product/sku",
            "/api/product/evaluation",
            "/api/product/recommend",
            "/api/product/search",
            "/api/product/category",
            "/api/search",
            "/api/admin/banner",
            "/api/question/list",
            "/api/store/info",
            "/api/home",
            "/api/file/view"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        // OPTIONS 预检请求放行（CORS preflight 由 CorsWebFilter 处理）
        if (method == HttpMethod.OPTIONS) {
            return chain.filter(exchange);
        }

        // 白名单放行
        for (String white : WHITE_LIST) {
            if (path.startsWith(white)) {
                return chain.filter(exchange);
            }
        }

        // 从请求头读取 token 并校验登录状态
        String token = request.getHeaders().getFirst("satoken");
        if (token == null || token.isEmpty()) {
            log.warn("[Auth] missing satoken, path={}", path);
            return writeUnauthorized(exchange, "未登录或登录已过期");
        }

        // 使用 Sa-Token 校验 token 有效性
        Object loginId;
        try {
            loginId = StpUtil.getLoginIdByToken(token);
        } catch (Exception e) {
            log.warn("[Auth] token校验失败, path={}, error={}", path, e.getMessage());
            return writeUnauthorized(exchange, "登录凭证无效");
        }
        if (loginId == null) {
            log.warn("[Auth] token已过期, path={}", path);
            return writeUnauthorized(exchange, "登录已过期，请重新登录");
        }

        // 传递用户信息到下游服务
        ServerHttpRequest.Builder mutateBuilder = request.mutate()
                .header("X-User-Id", String.valueOf(loginId));

        // 从 Sa-Token session 读取店铺ID并下发给下游（商家登录时由 auth 服务绑定到 session）
        // 说明：各业务服务使用不同的 Redis database，Sa-Token session 跨服务不共享，
        // 必须由网关统一从 session 读取并通过请求头下发给下游，否则 B 端接口拿不到 storeId。
        try {
            Object storeId = StpUtil.getSessionByLoginId(loginId).get("X-Store-Id");
            if (storeId != null) {
                mutateBuilder.header("X-Store-Id", String.valueOf(storeId));
            }
        } catch (Exception e) {
            log.warn("[Auth] 读取店铺ID失败, loginId={}, err={}", loginId, e.getMessage());
        }

        ServerHttpRequest mutateRequest = mutateBuilder.build();
        return chain.filter(exchange.mutate().request(mutateRequest).build());
    }

    /**
     * 返回401 JSON响应
     */
    private Mono<Void> writeUnauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String body = String.format(
                "{\"code\":401,\"msg\":\"%s\",\"data\":null,\"timestamp\":%d}",
                message, System.currentTimeMillis()
        );
        DataBuffer buffer = response.bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
