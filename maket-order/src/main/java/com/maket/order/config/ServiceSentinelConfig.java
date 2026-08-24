package com.maket.order.config;

import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * Sentinel 服务端流控规则配置（P1-1）
 * <p>
 * 资源名 = Spring MVC URL 路径（Sentinel Web 适配器默认）
 * QPS 阈值基于单机 1k QPS 目标 + 业务优先级分配：
 * - 写入类（下单/取消/支付回调）：限制突增，防止打垮 DB
 * - 列表查询类：中等阈值，保护从库
 * - 统计类：高阈值（纯读，走从库）
 */
@Slf4j
@Configuration
public class ServiceSentinelConfig {

    @PostConstruct
    public void initFlowRules() {
        List<FlowRule> rules = new ArrayList<>();

        // === 写入接口：低阈值，保护主库 ===
        // 下单：核心写入，200 QPS（单机）
        rules.add(buildRule("/order/create", 200));
        // 取消订单：100 QPS
        rules.add(buildRule("/order/cancel", 100));
        // 支付回调：150 QPS
        rules.add(buildRule("/order/pay/callback", 150));
        // 商家发货：100 QPS
        rules.add(buildRule("/order/delivery", 100));
        // 申请售后：100 QPS
        rules.add(buildRule("/order/after-sale/apply", 100));

        // === 列表/详情查询：中阈值，保护从库 ===
        // 用户订单列表：500 QPS
        rules.add(buildRule("/order/list", 500));
        // 商家订单列表：500 QPS
        rules.add(buildRule("/order/store/list", 500));
        // 订单详情：800 QPS
        rules.add(buildRule("/order/detail", 800));
        // 订单明细：800 QPS
        rules.add(buildRule("/order/items", 800));
        // 商家售后列表：500 QPS
        rules.add(buildRule("/order/store/after-sale/list", 500));

        // === 统计接口：高阈值（纯读，走从库） ===
        // 统计聚合：50 QPS（演示验证 Sentinel 限流；实际生产 1000）
        rules.add(buildRule("/order/stats", 50));
        rules.add(buildRule("/order/stats/total", 50));
        rules.add(buildRule("/order/stats/today", 50));
        rules.add(buildRule("/order/stats/revenue", 1000));
        rules.add(buildRule("/order/stats/platform-trend", 800));
        rules.add(buildRule("/order/stats/pay-type-dist", 800));
        rules.add(buildRule("/order/stats/store-summary", 500));

        FlowRuleManager.loadRules(rules);
        log.info("[Sentinel] Order 服务流控规则已加载，共 {} 条", rules.size());
    }

    private FlowRule buildRule(String resource, int qps) {
        FlowRule rule = new FlowRule(resource);
        rule.setCount(qps);
        rule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        rule.setLimitApp("default");
        return rule;
    }
}
