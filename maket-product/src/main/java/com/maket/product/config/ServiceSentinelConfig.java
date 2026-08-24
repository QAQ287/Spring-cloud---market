package com.maket.product.config;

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
 * 商品服务接口分级限流：
 * - 写入类（库存锁定/解锁/确认）：低阈值，保护 DB
 * - 商家管理类（创建/更新/上下架）：中阈值
 * - C 端查询类（详情/列表/推荐/分类）：高阈值，走从库
 */
@Slf4j
@Configuration
public class ServiceSentinelConfig {

    @PostConstruct
    public void initFlowRules() {
        List<FlowRule> rules = new ArrayList<>();

        // 压测期间所有阈值临时调大到 10000 以测量系统真实容量
        // 原阈值：stock/lock/unlock/confirm=300, merchant/*=100-150, detail/sku=800, list/recommend/evaluation=500, category-tree/brand=1000, stats/*=800

        // === 库存写入接口 ===
        rules.add(buildRule("/product/stock/lock", 10000));
        rules.add(buildRule("/product/stock/unlock", 10000));
        rules.add(buildRule("/product/stock/confirm", 10000));

        // === 商家管理接口 ===
        rules.add(buildRule("/product/merchant/create", 10000));
        rules.add(buildRule("/product/merchant/update", 10000));
        rules.add(buildRule("/product/merchant/status", 10000));
        rules.add(buildRule("/product/merchant/stock", 10000));
        rules.add(buildRule("/product/stock/batch-update", 10000));

        // === C 端查询接口 ===
        rules.add(buildRule("/product/detail", 10000));
        rules.add(buildRule("/product/sku", 10000));
        rules.add(buildRule("/product/list", 10000));
        rules.add(buildRule("/product/recommend", 10000));
        rules.add(buildRule("/product/category/tree", 10000));
        rules.add(buildRule("/product/brand/list", 10000));
        rules.add(buildRule("/product/evaluation", 10000));

        // === 统计接口 ===
        rules.add(buildRule("/product/stats/total", 10000));
        rules.add(buildRule("/product/stats/stock", 10000));
        rules.add(buildRule("/product/stats/sales", 10000));
        rules.add(buildRule("/product/stats/category-dist", 10000));

        FlowRuleManager.loadRules(rules);
        log.info("[Sentinel] Product 服务流控规则已加载（压测模式全 10000 QPS），共 {} 条", rules.size());
    }

    private FlowRule buildRule(String resource, int qps) {
        FlowRule rule = new FlowRule(resource);
        rule.setCount(qps);
        rule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        rule.setLimitApp("default");
        return rule;
    }
}
