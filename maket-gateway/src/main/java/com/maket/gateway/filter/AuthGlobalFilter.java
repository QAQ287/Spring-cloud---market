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

    // 前缀白名单。评价、搜索、Banner 按方法和精确路径单独判断，避免写接口被公开。
    private static final List<String> WHITE_LIST = List.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/sms/send",
            "/api/auth/captcha",
            "/api/product/list",
            "/api/product/detail",
            "/api/product/sku",
            "/api/product/recommend",
            "/api/product/search",
            "/api/product/category",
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

        if (isPublic(path, method)) {
            return chain.filter(exchange);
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

        // 传递用户信息到下游服务。客户端自带的内部令牌一律丢掉，只允许服务间 Feign 自己带上。
        ServerHttpRequest.Builder mutateBuilder = request.mutate()
                .headers(headers -> headers.remove("X-Internal-Token"))
                .header("X-User-Id", String.valueOf(loginId));

        // 从 Sa-Token session 读取店铺ID并下发给下游（商家登录时由 auth 服务绑定到 session）
        // 说明：各业务服务使用不同的 Redis database，Sa-Token session 跨服务不共享，
        // 必须由网关统一从 session 读取并通过请求头下发给下游，否则 B 端接口拿不到 storeId。
        try {
            var session = StpUtil.getSessionByLoginId(loginId);
            Object storeId = session.get("X-Store-Id");
            if (storeId != null) {
                mutateBuilder.header("X-Store-Id", String.valueOf(storeId));
            }
            Object userType = session.get("userType");
            if (userType != null) {
                mutateBuilder.header("X-User-Type", String.valueOf(userType));
            }
            Object role = session.get("role");
            if (role != null) {
                mutateBuilder.header("X-User-Role", String.valueOf(role));
            }
        } catch (Exception e) {
            log.warn("[Auth] 读取登录会话失败, loginId={}, err={}", loginId, e.getMessage());
        }

        ServerHttpRequest mutateRequest = mutateBuilder.build();
        return chain.filter(exchange.mutate().request(mutateRequest).build());
    }

    /**
     * 未登录可访问的路径。写接口和统计接口不在此列。
     */
    private boolean isPublic(String path, HttpMethod method) {
        if (method == HttpMethod.POST && (
                "/api/auth/password/reset".equals(path)
                        || "/api/auth/staff/activate".equals(path)
                        || "/api/pay/notify/wechat".equals(path)
                        || "/api/pay/notify/alipay".equals(path))) {
            return true;
        }
        if (method == HttpMethod.GET) {
            if ("/api/admin/banner/list".equals(path)
                    || "/api/search".equals(path)
                    || "/api/search/suggest".equals(path)
                    || "/api/search/hot".equals(path)) {
                return true;
            }
            String evalPrefix = "/api/product/evaluation/";
            if (path.startsWith(evalPrefix)) {
                String id = path.substring(evalPrefix.length());
                return !id.isEmpty() && id.chars().allMatch(Character::isDigit);
            }
        }
        for (String white : WHITE_LIST) {
            if (path.startsWith(white)) {
                return true;
            }
        }
        return false;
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
