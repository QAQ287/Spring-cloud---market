package com.maket.product.config;

import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowItem;
import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowRuleManager;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * Sentinel 热点参数限流配置（P1-3）
 * <p>
 * 对 @SentinelResource 标记的资源按方法参数做精细化限流：
 * - 默认阈值：100 QPS（单参数）
 * - 热门参数特定阈值：防止爆款商品 SKU/SPU 单独打爆缓存层
 * <p>
 * 应用场景：
 * - 双11爆款商品 ID 流量倾斜
 * - 黄牛刷单防护
 * - 缓存击穿保护（即使缓存击穿，单 SKU 也无法压垮 DB）
 */
@Slf4j
@Configuration
public class HotParamFlowConfig {

    /** 热门商品 ID 列表（实际项目应从配置中心或 Redis 动态加载，此处为示例） */
    private static final Long[] HOT_PRODUCT_IDS = {1001L, 1002L, 1003L};
    private static final Long[] HOT_SPU_IDS = {1001L, 1002L};

    @PostConstruct
    public void initHotParamRules() {
        List<ParamFlowRule> rules = new ArrayList<>();

        // 压测期间阈值临时调大到 10000 以测量系统真实容量（原值：默认 100 QPS，热门商品 30 QPS）

        // 1. 商品详情热点参数限流（参数索引 0 = productId）
        ParamFlowRule productDetailRule = new ParamFlowRule("productDetail")
                .setParamIdx(0);
        productDetailRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        productDetailRule.setCount(10000);
        productDetailRule.setLimitApp("default");
        for (Long hotId : HOT_PRODUCT_IDS) {
            ParamFlowItem item = new ParamFlowItem();
            item.setObject(String.valueOf(hotId));
            item.setClassType(Long.class.getName());
            item.setCount(10000);
            productDetailRule.getParamFlowItemList().add(item);
        }
        rules.add(productDetailRule);

        // 2. SKU 查询热点参数限流（参数索引 0 = spuId）
        ParamFlowRule skuListRule = new ParamFlowRule("skuList")
                .setParamIdx(0);
        skuListRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        skuListRule.setCount(10000);
        skuListRule.setLimitApp("default");
        for (Long hotId : HOT_SPU_IDS) {
            ParamFlowItem item = new ParamFlowItem();
            item.setObject(String.valueOf(hotId));
            item.setClassType(Long.class.getName());
            item.setCount(10000);
            skuListRule.getParamFlowItemList().add(item);
        }
        rules.add(skuListRule);

        ParamFlowRuleManager.loadRules(rules);
        log.info("[Sentinel] Product 服务热点参数限流规则已加载（压测模式全 10000 QPS），共 {} 条", rules.size());
    }
}
