package com.maket.gateway.config;

import com.alibaba.csp.sentinel.adapter.gateway.common.SentinelGatewayConstants;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiDefinition;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiPathPredicateItem;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.ApiPredicateItem;
import com.alibaba.csp.sentinel.adapter.gateway.common.api.GatewayApiDefinitionManager;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayFlowRule;
import com.alibaba.csp.sentinel.adapter.gateway.common.rule.GatewayRuleManager;
import com.alibaba.csp.sentinel.adapter.gateway.sc.SentinelGatewayFilter;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * Sentinel 网关限流配置
 * 只对秒杀/优惠券领取/下单/支付等高并发接口进行限流
 */
@Configuration
public class SentinelGatewayConfig {

    @PostConstruct
    public void initGatewayRules() {
        Set<ApiDefinition> apiDefs = new HashSet<>();

        Set<ApiPredicateItem> seckillItems = new HashSet<>();
        seckillItems.add(new ApiPathPredicateItem().setPattern("/api/marketing/seckill/**"));
        apiDefs.add(new ApiDefinition("maket-seckill-api").setPredicateItems(seckillItems));

        Set<ApiPredicateItem> couponItems = new HashSet<>();
        couponItems.add(new ApiPathPredicateItem().setPattern("/api/marketing/coupon/receive/**"));
        apiDefs.add(new ApiDefinition("maket-coupon-api").setPredicateItems(couponItems));

        Set<ApiPredicateItem> orderItems = new HashSet<>();
        orderItems.add(new ApiPathPredicateItem().setPattern("/api/order/create"));
        apiDefs.add(new ApiDefinition("maket-order-api").setPredicateItems(orderItems));

        Set<ApiPredicateItem> payItems = new HashSet<>();
        payItems.add(new ApiPathPredicateItem().setPattern("/api/pay/**"));
        apiDefs.add(new ApiDefinition("maket-pay-api").setPredicateItems(payItems));

        GatewayApiDefinitionManager.loadApiDefinitions(apiDefs);

        Set<GatewayFlowRule> rules = new HashSet<>();
        // 压测期间阈值临时调大到 10000 以测量系统真实容量（原值：seckill=50, coupon=30, order=100, pay=80）
        rules.add(new GatewayFlowRule("maket-seckill-api")
                .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME)
                .setCount(10000).setIntervalSec(1));
        rules.add(new GatewayFlowRule("maket-coupon-api")
                .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME)
                .setCount(10000).setIntervalSec(1));
        rules.add(new GatewayFlowRule("maket-order-api")
                .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME)
                .setCount(10000).setIntervalSec(1));
        rules.add(new GatewayFlowRule("maket-pay-api")
                .setResourceMode(SentinelGatewayConstants.RESOURCE_MODE_CUSTOM_API_NAME)
                .setCount(10000).setIntervalSec(1));
        GatewayRuleManager.loadRules(rules);
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public SentinelGatewayFilter sentinelGatewayFilter() {
        return new SentinelGatewayFilter();
    }

    /**
     * Sentinel 流控异常处理 —— 只捕获 BlockException
     * 非 Sentinel 异常（如 404、500）交由框架默认处理，不再误拦截
     */
    @Bean
    @Order(-2)
    public WebExceptionHandler sentinelBlockExceptionHandler() {
        return (ServerWebExchange exchange, Throwable ex) -> {
            // 只处理 Sentinel 流控/降级异常，其他异常不拦截
            if (!BlockException.isBlockException(ex)) {
                return Mono.error(ex);
            }
            exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
            String body = "{\"code\":429,\"msg\":\"系统繁忙，请稍后重试\",\"data\":null}";
            return exchange.getResponse()
                    .writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8))));
        };
    }
}
