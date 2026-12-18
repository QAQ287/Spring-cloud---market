package com.maket.product.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.common.constant.RedisKeyConst;
import com.maket.common.annotation.ReadDataSource;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.common.result.PageResult;
import com.maket.common.utils.RedisUtil;
import com.maket.common.utils.UserContext;
import com.maket.product.entity.*;
import com.maket.product.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 商品服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductSpuMapper spuMapper;
    private final ProductSkuMapper skuMapper;
    private final ProductCategoryMapper categoryMapper;
    private final ProductBrandMapper brandMapper;
    private final ProductEvaluationMapper evaluationMapper;
    private final FreightTemplateMapper freightTemplateMapper;
    private final RedisUtil redisUtil;
    private final AuditService auditService;

    private static final String NULL_MARKER = "__NULL__";
    private static final Random RANDOM = new Random();

    // ====== 性能埋点（仅用于压测验证缓存命中率，可移除） ======
    private static final AtomicLong DETAIL_HIT = new AtomicLong();
    private static final AtomicLong DETAIL_MISS = new AtomicLong();
    private static final AtomicLong DETAIL_DB_QUERY = new AtomicLong();

    public Map<String, Long> getCacheStats() {
        long hit = DETAIL_HIT.get();
        long miss = DETAIL_MISS.get();
        long total = hit + miss;
        long hitRate = total == 0 ? 0 : hit * 100 / total;
        return Map.of(
            "hit", hit,
            "miss", miss,
            "dbQuery", DETAIL_DB_QUERY.get(),
            "hitRate%", hitRate
        );
    }

    // ==================== 商品查询（C端） ====================

    /**
     * 商品详情（带缓存，高并发优化）
     * - 穿透保护：缓存空标记5分钟
     * - 击穿保护：Redis互斥锁重建缓存
     * - 雪崩保护：TTL随机化（30min ± 20%）
     */
    @ReadDataSource
    public ProductSpu getProductDetail(Long productId) {
        // 1. 先查缓存
        String cacheKey = RedisKeyConst.PRODUCT_INFO + productId;
        String cacheStr = redisUtil.get(cacheKey);
        if (cacheStr != null) {
            DETAIL_HIT.incrementAndGet();
            return NULL_MARKER.equals(cacheStr) ? null : JSONUtil.toBean(cacheStr, ProductSpu.class);
        }
        DETAIL_MISS.incrementAndGet();

        // 2. 击穿保护：加 Redisson 互斥锁（WatchDog 自动续期），只让一个请求重建缓存
        String lockKey = RedisKeyConst.LOCK_PREFIX + "product:" + productId;
        RLock lock = redisUtil.tryGetLock(lockKey, 0, -1, TimeUnit.SECONDS);
        if (lock == null) {
            // 未获取锁，短暂等待后重试读缓存
            try { Thread.sleep(50); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            cacheStr = redisUtil.get(cacheKey);
            if (cacheStr != null) {
                return NULL_MARKER.equals(cacheStr) ? null : JSONUtil.toBean(cacheStr, ProductSpu.class);
            }
        }

        try {
            // 3. 查数据库
            DETAIL_DB_QUERY.incrementAndGet();
            ProductSpu spu = spuMapper.selectById(productId);
            if (spu == null) {
                // 穿透保护：空值缓存5分钟
                redisUtil.set(cacheKey, NULL_MARKER, 5, TimeUnit.MINUTES);
                return null;
            }
            // 4. 写入缓存（30min ± 20% 随机TTL，防雪崩）
            int ttl = 30 + RANDOM.nextInt(12) - 6; // 24~36分钟
            redisUtil.set(cacheKey, JSONUtil.toJsonStr(spu), ttl, TimeUnit.MINUTES);
            return spu;
        } finally {
            redisUtil.unlock(lock);
        }
    }

    /**
     * 获取商品SKU列表（带缓存防护）
     */
    @ReadDataSource
    public List<ProductSku> getSkuList(Long spuId) {
        String cacheKey = RedisKeyConst.PRODUCT_SKU + spuId;
        String cacheStr = redisUtil.get(cacheKey);
        if (cacheStr != null) {
            return NULL_MARKER.equals(cacheStr) ? List.of() : JSONUtil.toList(cacheStr, ProductSku.class);
        }

        // 击穿保护
        String lockKey = RedisKeyConst.LOCK_PREFIX + "sku:" + spuId;
        RLock lock = redisUtil.tryGetLock(lockKey, 0, -1, TimeUnit.SECONDS);
        if (lock == null) {
            try { Thread.sleep(50); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            cacheStr = redisUtil.get(cacheKey);
            if (cacheStr != null) {
                return NULL_MARKER.equals(cacheStr) ? List.of() : JSONUtil.toList(cacheStr, ProductSku.class);
            }
        }

        try {
            List<ProductSku> skuList = skuMapper.selectList(
                    new LambdaQueryWrapper<ProductSku>()
                            .eq(ProductSku::getSpuId, spuId)
                            .eq(ProductSku::getStatus, 1));
            if (CollUtil.isNotEmpty(skuList)) {
                int ttl = 30 + RANDOM.nextInt(12) - 6;
                redisUtil.set(cacheKey, JSONUtil.toJsonStr(skuList), ttl, TimeUnit.MINUTES);
            } else {
                // 穿透保护：空值缓存5分钟
                redisUtil.set(cacheKey, NULL_MARKER, 5, TimeUnit.MINUTES);
            }
            return skuList;
        } finally {
            redisUtil.unlock(lock);
        }
    }

    /**
     * 商品列表（分页）
     *
     * @param status 商品状态：null=不过滤（查所有状态，供商家后台使用）；非null=按指定状态过滤
     *               C端列表固定传 1（只查上架）
     */
    @ReadDataSource
    public PageResult<ProductSpu> getProductList(int page, int size, Long categoryId,
                                                  String keyword, String sort, Long storeId, Integer status) {
        Page<ProductSpu> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<ProductSpu> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(ProductSpu::getStatus, status);
        }
        if (storeId != null) {
            wrapper.eq(ProductSpu::getStoreId, storeId);
        }
        if (categoryId != null) {
            List<Long> categoryIds = getCategoryIds(categoryId);
            if (categoryIds.size() == 1) {
                wrapper.eq(ProductSpu::getCategoryId, categoryId);
            } else {
                wrapper.in(ProductSpu::getCategoryId, categoryIds);
            }
        }
        if (StrUtil.isNotBlank(keyword)) {
            wrapper.and(w -> w.like(ProductSpu::getName, keyword)
                    .or().like(ProductSpu::getSubtitle, keyword)
                    .or().like(ProductSpu::getKeywords, keyword));
        }
        // 排序
        if ("sales".equals(sort)) {
            wrapper.orderByDesc(ProductSpu::getSales);
        } else if ("price_asc".equals(sort)) {
            wrapper.orderByAsc(ProductSpu::getPrice);
        } else if ("price_desc".equals(sort)) {
            wrapper.orderByDesc(ProductSpu::getPrice);
        } else if ("new".equals(sort)) {
            wrapper.orderByDesc(ProductSpu::getCreateTime);
        } else {
            wrapper.orderByAsc(ProductSpu::getSort).orderByDesc(ProductSpu::getCreateTime);
        }
        Page<ProductSpu> result = spuMapper.selectPage(pageObj, wrapper);
        // 聚合SKU库存填充totalStock（前端库存管理页依赖此字段显示真实库存）
        List<ProductSpu> records = result.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> spuIds = records.stream().map(ProductSpu::getId).collect(Collectors.toList());
            List<ProductSku> skus = skuMapper.selectList(
                    new LambdaQueryWrapper<ProductSku>().in(ProductSku::getSpuId, spuIds));
            java.util.Map<Long, Integer> stockMap = skus.stream()
                    .collect(Collectors.groupingBy(ProductSku::getSpuId,
                            Collectors.summingInt(s -> s.getStock() == null ? 0 : s.getStock())));
            records.forEach(spu -> {
                spu.setTotalStock(stockMap.getOrDefault(spu.getId(), 0));
                spu.setWarningStock(10); // 默认预警阈值
            });
        }
        return PageResult.of(result);
    }

    /**
     * 首页推荐商品（带缓存防护）
     */
    @ReadDataSource
    public List<ProductSpu> getRecommendProducts(int limit) {
        // 先查缓存
        String cacheKey = RedisKeyConst.HOME_RECOMMEND;
        String cacheStr = redisUtil.get(cacheKey);
        if (cacheStr != null) {
            return NULL_MARKER.equals(cacheStr) ? List.of() : JSONUtil.toList(cacheStr, ProductSpu.class);
        }

        // 击穿保护
        String lockKey = RedisKeyConst.LOCK_PREFIX + "recommend";
        RLock lock = redisUtil.tryGetLock(lockKey, 0, -1, TimeUnit.SECONDS);
        if (lock == null) {
            try { Thread.sleep(50); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            cacheStr = redisUtil.get(cacheKey);
            if (cacheStr != null) {
                return NULL_MARKER.equals(cacheStr) ? List.of() : JSONUtil.toList(cacheStr, ProductSpu.class);
            }
        }

        try {
            Page<ProductSpu> page = new Page<>(1, limit);
            page.setSearchCount(false);
            Page<ProductSpu> result = spuMapper.selectPage(page,
                    new LambdaQueryWrapper<ProductSpu>()
                            .eq(ProductSpu::getStatus, 1)
                            .eq(ProductSpu::getIsRecommend, 1)
                            .orderByAsc(ProductSpu::getSort));
            List<ProductSpu> list = result.getRecords();
            if (CollUtil.isNotEmpty(list)) {
                int ttl = 10 + RANDOM.nextInt(4) - 2; // 8~12分钟 随机TTL
                redisUtil.set(cacheKey, JSONUtil.toJsonStr(list), ttl, TimeUnit.MINUTES);
            } else {
                // 穿透保护
                redisUtil.set(cacheKey, NULL_MARKER, 5, TimeUnit.MINUTES);
            }
            return list;
        } finally {
            redisUtil.unlock(lock);
        }
    }

    // ==================== 分类管理 ====================

    /**
     * 获取分类树（带缓存）
     */
    @ReadDataSource
    public List<ProductCategory> getCategoryTree() {
        String cacheStr = redisUtil.get(RedisKeyConst.CATEGORY_TREE);
        if (StrUtil.isNotBlank(cacheStr)) {
            return JSONUtil.toList(cacheStr, ProductCategory.class);
        }
        List<ProductCategory> allCategories = categoryMapper.selectList(
                new LambdaQueryWrapper<ProductCategory>()
                        .eq(ProductCategory::getStatus, 1)
                        .orderByAsc(ProductCategory::getSort));
        // 构建树形结构
        List<ProductCategory> tree = buildCategoryTree(allCategories, 0L);
        if (CollUtil.isNotEmpty(tree)) {
            redisUtil.set(RedisKeyConst.CATEGORY_TREE, JSONUtil.toJsonStr(tree), 1, TimeUnit.HOURS);
        }
        return tree;
    }

    private List<ProductCategory> buildCategoryTree(List<ProductCategory> all, Long parentId) {
        return all.stream()
                .filter(c -> c.getParentId().equals(parentId))
                .peek(c -> c.setChildren(buildCategoryTree(all, c.getId())))
                .collect(Collectors.toList());
    }

    // ==================== 库存管理（高并发场景，Redis预扣+MQ异步同步DB） ====================

    /** Lua脚本：原子预扣Redis库存，库存不足返回-1 */
    private static final String LOCK_STOCK_LUA =
            "local stock = redis.call('GET', KEYS[1]) " +
            "if not stock then " +
            "    return -2 " +  // 库存未预热
            "end " +
            "local n = tonumber(stock) - tonumber(ARGV[1]) " +
            "if n < 0 then return -1 end " +  // 库存不足
            "redis.call('SET', KEYS[1], n) " +
            "return n";

    /** Lua脚本：原子回补Redis库存 */
    private static final String UNLOCK_STOCK_LUA =
            "local stock = redis.call('GET', KEYS[1]) " +
            "if not stock then return -2 end " +
            "local n = tonumber(stock) + tonumber(ARGV[1]) " +
            "redis.call('SET', KEYS[1], n) " +
            "return n";

    /**
     * 锁定库存（下单时调用） - Redis预扣 + MQ异步同步DB
     * 性能提升：从 DB update + 分布式锁 → Redis Lua 原子操作 + MQ异步
     */
    public boolean lockStock(Long skuId, int count) {
        String stockKey = RedisKeyConst.PRODUCT_STOCK + skuId;
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(LOCK_STOCK_LUA, Long.class);
        Long remain = redisUtil.execute(script, Collections.singletonList(stockKey), String.valueOf(count));
        if (remain == null || remain == -2L) {
            // 库存未预热，从DB加载并重试一次
            ProductSku sku = skuMapper.selectById(skuId);
            if (sku == null) {
                throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
            }
            redisUtil.set(stockKey, String.valueOf(sku.getStock()));
            remain = redisUtil.execute(script, Collections.singletonList(stockKey), String.valueOf(count));
        }
        if (remain == null || remain == -1L) {
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        }
        if (remain == -2L) {
            throw new BizException("库存初始化失败");
        }
        int rows = skuMapper.lockStock(skuId, count);
        if (rows <= 0) {
            DefaultRedisScript<Long> unlockScript = new DefaultRedisScript<>(UNLOCK_STOCK_LUA, Long.class);
            redisUtil.execute(unlockScript, Collections.singletonList(stockKey), String.valueOf(count));
            throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        }
        return true;
    }

    /**
     * 释放库存（取消订单/超时）。数据库没有对应锁定记录时不加 Redis，避免把库存加多。
     */
    public void unlockStock(Long skuId, int count) {
        int rows = skuMapper.unlockStock(skuId, count);
        if (rows <= 0) {
            log.warn("DB无锁定库存可释放, skuId={}, count={}", skuId, count);
            return;
        }
        String stockKey = RedisKeyConst.PRODUCT_STOCK + skuId;
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(UNLOCK_STOCK_LUA, Long.class);
        Long remain = redisUtil.execute(script, Collections.singletonList(stockKey), String.valueOf(count));
        if (remain != null && remain == -2L) {
            ProductSku sku = skuMapper.selectById(skuId);
            if (sku != null && sku.getStock() != null) {
                redisUtil.set(stockKey, String.valueOf(sku.getStock()));
            }
        }
    }

    /**
     * 确认库存扣减（支付成功）
     */
    @Transactional(rollbackFor = Exception.class)
    public void confirmStock(Long skuId, int count) {
        int rows = skuMapper.confirmStock(skuId, count);
        if (rows <= 0) {
            throw new BizException("确认库存失败");
        }
        ProductSku sku = skuMapper.selectById(skuId);
        if (sku == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        spuMapper.addSales(sku.getSpuId(), count);
        redisUtil.delete(RedisKeyConst.HOME_RECOMMEND);
    }

    /**
     * 退款回补可售库存，并同步 Redis。
     */
    public void restoreStock(Long skuId, int count) {
        int rows = skuMapper.restoreStock(skuId, count);
        if (rows <= 0) {
            throw new BizException("回补库存失败");
        }
        String stockKey = RedisKeyConst.PRODUCT_STOCK + skuId;
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(UNLOCK_STOCK_LUA, Long.class);
        Long remain = redisUtil.execute(script, Collections.singletonList(stockKey), String.valueOf(count));
        if (remain != null && remain == -2L) {
            ProductSku sku = skuMapper.selectById(skuId);
            if (sku != null && sku.getStock() != null) {
                redisUtil.set(stockKey, String.valueOf(sku.getStock()));
            }
        }
    }

    /**
     * 下单计价使用的 SKU 快照。价格、店铺以数据库为准。
     */
    public Map<String, Object> getSkuQuote(Long skuId) {
        ProductSku sku = skuMapper.selectById(skuId);
        if (sku == null || (sku.getStatus() != null && sku.getStatus() != 1)) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        ProductSpu spu = spuMapper.selectById(sku.getSpuId());
        if (spu == null || spu.getStatus() == null || spu.getStatus() != 1) {
            throw new BizException("商品已下架");
        }
        Map<String, Object> quote = new java.util.HashMap<>();
        quote.put("skuId", sku.getId());
        quote.put("spuId", sku.getSpuId());
        quote.put("price", sku.getPrice());
        quote.put("image", sku.getImage() != null ? sku.getImage() : spu.getMainImage());
        quote.put("specValues", sku.getSpecValues());
        quote.put("productName", spu.getName());
        quote.put("storeId", spu.getStoreId());
        quote.put("freightFee", lookupFreight(spu.getFreightTemplateId()));
        return quote;
    }

    public List<FreightTemplate> listFreightTemplates() {
        UserContext.requireMerchantOrAdmin();
        return freightTemplateMapper.selectList(
                new LambdaQueryWrapper<FreightTemplate>().eq(FreightTemplate::getStatus, 1));
    }

    public Long saveFreightTemplate(String name, BigDecimal fee) {
        UserContext.requireMerchantOrAdmin();
        if (name == null || name.isBlank() || fee == null || fee.signum() < 0) {
            throw new BizException("运费模板参数不正确");
        }
        FreightTemplate template = new FreightTemplate();
        template.setName(name);
        template.setFee(fee.setScale(2, RoundingMode.HALF_UP));
        template.setStatus(1);
        long nextId = 1L;
        List<FreightTemplate> existing = freightTemplateMapper.selectList(null);
        if (existing != null) {
            for (FreightTemplate item : existing) {
                if (item.getId() != null && item.getId() >= nextId && item.getId() < Integer.MAX_VALUE) {
                    nextId = item.getId() + 1;
                }
            }
        }
        template.setId(nextId);
        freightTemplateMapper.insert(template);
        return template.getId();
    }

    private BigDecimal lookupFreight(Integer templateId) {
        if (templateId == null || templateId <= 0 || freightTemplateMapper == null) {
            return BigDecimal.ZERO;
        }
        try {
            FreightTemplate template = freightTemplateMapper.selectById(templateId.longValue());
            if (template == null || template.getFee() == null) {
                return BigDecimal.ZERO;
            }
            if (template.getStatus() != null && template.getStatus() != 1) {
                return BigDecimal.ZERO;
            }
            return template.getFee().setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            log.warn("读取运费模板失败, templateId={}", templateId, e);
            return BigDecimal.ZERO;
        }
    }

    /**
     * 初始化库存缓存
     */
    public void initStockCache(Long skuId, int stock) {
        redisUtil.set(RedisKeyConst.PRODUCT_STOCK + skuId, String.valueOf(stock));
    }

    // ==================== 商品管理（B端商家） ====================

    /**
     * 商家创建商品
     */
    @Transactional(rollbackFor = Exception.class)
    public Long createProduct(ProductSpu spu, List<ProductSku> skuList, Long storeId) {
        spu.setStoreId(storeId);
        spu.setStatus(2); // 待审核
        spu.setSales(0);
        // 前端字段映射
        mapSpuFrontendFields(spu);
        spuMapper.insert(spu);
        // 创建SKU
        if (CollUtil.isNotEmpty(skuList)) {
            skuList.forEach(sku -> {
                // 前端字段映射：specName → specValues, lockedStock → lockStock
                if (StrUtil.isNotBlank(sku.getSpecName()) && StrUtil.isBlank(sku.getSpecValues())) {
                    sku.setSpecValues(sku.getSpecName());
                }
                if (sku.getLockedStock() != null && sku.getLockStock() == null) {
                    sku.setLockStock(sku.getLockedStock());
                }
                sku.setSpuId(spu.getId());
                sku.setStatus(1);
                sku.setSales(0);
                if (sku.getLockStock() == null) sku.setLockStock(0);
                skuMapper.insert(sku);
                // 初始化库存缓存
                initStockCache(sku.getId(), sku.getStock());
            });
            // 设置SPU最低价
            spu.setPrice(skuList.stream().map(ProductSku::getPrice).min(java.math.BigDecimal::compareTo).orElse(null));
            spuMapper.updateById(spu);
        }
        // 自动创建审核记录：商品进入待审核状态，运营端审核通过后才上架
        Long submitterId = UserContext.getUserId();
        auditService.createAudit("product", spu.getId(), spu.getName(), storeId, submitterId);
        return spu.getId();
    }

    /**
     * 商家更新商品
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateProduct(ProductSpu spu, List<ProductSku> skuList, Long storeId) {
        ProductSpu existing = spuMapper.selectById(spu.getId());
        if (existing == null || !existing.getStoreId().equals(storeId)) {
            throw new BizException("商品不存在或无权操作");
        }
        mapSpuFrontendFields(spu);
        spuMapper.updateById(spu);
        // 更新SKU
        if (CollUtil.isNotEmpty(skuList)) {
            skuList.forEach(sku -> {
                // 前端字段映射
                if (StrUtil.isNotBlank(sku.getSpecName()) && StrUtil.isBlank(sku.getSpecValues())) {
                    sku.setSpecValues(sku.getSpecName());
                }
                if (sku.getLockedStock() != null && sku.getLockStock() == null) {
                    sku.setLockStock(sku.getLockedStock());
                }
                if (sku.getId() != null) {
                    skuMapper.updateById(sku);
                } else {
                    sku.setSpuId(spu.getId());
                    if (sku.getLockStock() == null) sku.setLockStock(0);
                    skuMapper.insert(sku);
                }
            });
        }
        // 清除缓存
        redisUtil.delete(RedisKeyConst.PRODUCT_INFO + spu.getId());
        redisUtil.delete(RedisKeyConst.PRODUCT_SKU + spu.getId());
    }

    /**
     * 商品上架/下架
     */
    @Transactional(rollbackFor = Exception.class)
    public void toggleProductStatus(Long productId, Integer status, Long storeId) {
        ProductSpu spu = spuMapper.selectById(productId);
        if (spu == null || !spu.getStoreId().equals(storeId)) {
            throw new BizException("商品不存在或无权操作");
        }
        spu.setStatus(status);
        spuMapper.updateById(spu);
        // 清除缓存
        redisUtil.delete(RedisKeyConst.PRODUCT_INFO + productId);
    }

    /**
     * 商家调整商品库存（设置某SPU的总库存，按SKU数量平均分配）
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateSpuStock(Long spuId, Integer totalStock, Long storeId) {
        ProductSpu spu = spuMapper.selectById(spuId);
        if (spu == null || !spu.getStoreId().equals(storeId)) {
            throw new BizException("商品不存在或无权操作");
        }
        if (totalStock == null || totalStock < 0) {
            throw new BizException("库存数量不合法");
        }
        // 获取该SPU下所有SKU，将总库存按比例分配
        List<ProductSku> skuList = skuMapper.selectList(
                new LambdaQueryWrapper<ProductSku>()
                        .eq(ProductSku::getSpuId, spuId)
                        .eq(ProductSku::getStatus, 1)
                        .eq(ProductSku::getDeleted, 0));
        if (CollUtil.isEmpty(skuList)) {
            throw new BizException("商品没有可用SKU");
        }
        // 平均分配库存：前 remainder 个SKU多分1个
        int skuCount = skuList.size();
        int baseStock = totalStock / skuCount;
        int remainder = totalStock % skuCount;
        for (int i = 0; i < skuCount; i++) {
            ProductSku sku = skuList.get(i);
            int newStock = baseStock + (i < remainder ? 1 : 0);
            sku.setStock(Math.max(0, newStock));
            skuMapper.updateById(sku);
        }
        // 清除SKU缓存
        redisUtil.delete(RedisKeyConst.PRODUCT_SKU + spuId);
    }

    /**
     * 商家删除商品（软删除：SPU + 关联SKU）
     * 校验 storeId 权限，防止越权删除其他商家商品
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteProduct(Long spuId, Long storeId) {
        ProductSpu spu = spuMapper.selectById(spuId);
        if (spu == null || !spu.getStoreId().equals(storeId)) {
            throw new BizException("商品不存在或无权操作");
        }
        // 软删除 SPU
        spuMapper.deleteById(spuId);
        // 软删除关联 SKU
        skuMapper.delete(new LambdaQueryWrapper<ProductSku>()
                .eq(ProductSku::getSpuId, spuId));
        // 清除缓存
        redisUtil.delete(RedisKeyConst.PRODUCT_INFO + spuId);
        redisUtil.delete(RedisKeyConst.PRODUCT_SKU + spuId);
    }

    /**
     * 批量调整库存 - 平均分配到各SKU
     * @param mode add增加 / reduce减少 / set设置
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateStock(List<Long> ids, String mode, Integer amount, Long storeId) {
        if (CollUtil.isEmpty(ids) || amount == null || amount < 0) {
            throw new BizException("参数不合法");
        }
        for (Long spuId : ids) {
            ProductSpu spu = spuMapper.selectById(spuId);
            if (spu == null || !spu.getStoreId().equals(storeId)) {
                continue; // 跳过无权操作的商品
            }
            List<ProductSku> skuList = skuMapper.selectList(
                    new LambdaQueryWrapper<ProductSku>()
                            .eq(ProductSku::getSpuId, spuId)
                            .eq(ProductSku::getStatus, 1)
                            .eq(ProductSku::getDeleted, 0));
            if (CollUtil.isEmpty(skuList)) continue;
            int skuCount = skuList.size();

            if ("set".equals(mode)) {
                int baseStock = amount / skuCount;
                int remainder = amount % skuCount;
                for (int i = 0; i < skuCount; i++) {
                    ProductSku sku = skuList.get(i);
                    sku.setStock(Math.max(0, baseStock + (i < remainder ? 1 : 0)));
                    skuMapper.updateById(sku);
                }
            } else if ("add".equals(mode)) {
                int baseAdd = amount / skuCount;
                int remainder = amount % skuCount;
                for (int i = 0; i < skuCount; i++) {
                    ProductSku sku = skuList.get(i);
                    int add = baseAdd + (i < remainder ? 1 : 0);
                    sku.setStock(Math.max(0, sku.getStock() + add));
                    skuMapper.updateById(sku);
                }
            } else if ("reduce".equals(mode)) {
                int baseReduce = amount / skuCount;
                int remainder = amount % skuCount;
                for (int i = 0; i < skuCount; i++) {
                    ProductSku sku = skuList.get(i);
                    int reduce = baseReduce + (i < remainder ? 1 : 0);
                    sku.setStock(Math.max(0, sku.getStock() - reduce));
                    skuMapper.updateById(sku);
                }
            }
            redisUtil.delete(RedisKeyConst.PRODUCT_SKU + spuId);
        }
    }

    // ==================== 评价管理 ====================

    /**
     * 获取商品评价列表
     */
    @ReadDataSource
    public PageResult<ProductEvaluation> getEvaluationList(Long productId, int page, int size) {
        Page<ProductEvaluation> pageObj = new Page<>(page, size);
        Page<ProductEvaluation> result = evaluationMapper.selectPage(pageObj,
                new LambdaQueryWrapper<ProductEvaluation>()
                        .eq(ProductEvaluation::getProductId, productId)
                        .eq(ProductEvaluation::getStatus, 1)
                        .orderByDesc(ProductEvaluation::getCreateTime));
        return PageResult.of(result);
    }

    /**
     * 提交商品评价
     */
    @Transactional
    public void submitEvaluation(ProductEvaluation evaluation) {
        Long userId = UserContext.requireUserId();
        evaluation.setUserId(userId);
        if (evaluation.getNickname() == null) {
            evaluation.setNickname("用户" + userId);
        }
        if (evaluation.getAvatar() == null) {
            evaluation.setAvatar("");
        }
        if (evaluation.getRating() == null || evaluation.getRating() < 1 || evaluation.getRating() > 5) {
            throw new BizException("评分必须在1-5之间");
        }
        if (StrUtil.isBlank(evaluation.getContent())) {
            throw new BizException("评价内容不能为空");
        }
        // 关键修复：根据 productId 回填 storeId，否则商家端按 storeId 查询评价列表会查不到
        if (evaluation.getStoreId() == null && evaluation.getProductId() != null) {
            ProductSpu spu = spuMapper.selectById(evaluation.getProductId());
            if (spu != null) {
                evaluation.setStoreId(spu.getStoreId());
            }
        }
        evaluation.setStatus(1); // 直接通过
        evaluation.setLikes(0);
        evaluation.setCreateTime(java.time.LocalDateTime.now());
        evaluation.setUpdateTime(java.time.LocalDateTime.now());
        evaluationMapper.insert(evaluation);

        // 清除商品缓存
        redisUtil.delete(RedisKeyConst.PRODUCT_INFO + evaluation.getProductId());
        log.info("用户提交评价: userId={}, productId={}, orderSn={}, storeId={}",
                userId, evaluation.getProductId(), evaluation.getOrderSn(), evaluation.getStoreId());
    }

    // ==================== 品牌管理 ====================

    /**
     * 前端字段映射到实体字段
     * 处理 mainImages/marketPrice/bannerImagesStr 等前端特有字段
     */
    private void mapSpuFrontendFields(ProductSpu spu) {
        // mainImages 数组 → images JSON
        if (CollUtil.isNotEmpty(spu.getMainImages()) && StrUtil.isBlank(spu.getImages())) {
            spu.setImages(JSONUtil.toJsonStr(spu.getMainImages()));
            spu.setMainImage(spu.getMainImages().get(0));
        }
        // marketPrice → originalPrice
        if (spu.getMarketPrice() != null && spu.getOriginalPrice() == null) {
            spu.setOriginalPrice(spu.getMarketPrice());
        }
        // bannerImagesStr → images
        if (StrUtil.isNotBlank(spu.getBannerImagesStr()) && StrUtil.isBlank(spu.getImages())) {
            String[] urls = spu.getBannerImagesStr().split(",");
            spu.setImages(JSONUtil.toJsonStr(java.util.Arrays.asList(urls)));
            if (urls.length > 0 && StrUtil.isBlank(spu.getMainImage())) {
                spu.setMainImage(urls[0].trim());
            }
        }
    }

    /**
     * 获取品牌列表
     */
    @ReadDataSource
    public List<ProductBrand> getBrandList() {
        return brandMapper.selectList(
                new LambdaQueryWrapper<ProductBrand>()
                        .eq(ProductBrand::getStatus, 1)
                        .orderByAsc(ProductBrand::getSort));
    }

    /**
     * 获取库存统计（低库存数、售罄数）
     */
    @ReadDataSource
    public Map<String, Object> getStockStats() {
        // 统计所有SKU的库存情况
        List<ProductSku> allSkus = skuMapper.selectList(
                new LambdaQueryWrapper<ProductSku>()
                        .eq(ProductSku::getStatus, 1));
        long lowStockCount = allSkus.stream()
                .filter(sku -> sku.getStock() != null && sku.getStock() <= 10 && sku.getStock() > 0)
                .map(ProductSku::getSpuId)
                .distinct()
                .count();
        long soldOutCount = allSkus.stream()
                .filter(sku -> sku.getStock() != null && sku.getStock() == 0)
                .map(ProductSku::getSpuId)
                .distinct()
                .count();

        Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("lowStockCount", lowStockCount);
        stats.put("soldOutCount", soldOutCount);
        return stats;
    }

    // ==================== 统计接口 ====================

    /**
     * 递归获取分类及其所有子分类ID
     */
    private List<Long> getCategoryIds(Long categoryId) {
        List<Long> result = CollUtil.newArrayList(categoryId);
        List<ProductCategory> children = categoryMapper.selectList(
                new LambdaQueryWrapper<ProductCategory>().eq(ProductCategory::getParentId, categoryId));
        for (ProductCategory child : children) {
            result.addAll(getCategoryIds(child.getId()));
        }
        return result;
    }

    /**
     * 获取总商品数
     */
    @ReadDataSource
    public Long getTotalProducts() {
        return spuMapper.countTotalProducts();
    }

    /**
     * 获取总销量
     */
    @ReadDataSource
    public Long getTotalSales() {
        return spuMapper.sumTotalSales();
    }

    /**
     * 获取热销商品排行 Top N
     */
    @ReadDataSource
    public List<Map<String, Object>> getTopSales(int limit) {
        return spuMapper.selectTopSales(limit);
    }

    /**
     * 商品分类占比（供运营大盘使用）
     */
    @ReadDataSource
    public List<Map<String, Object>> getCategoryDistribution() {
        return spuMapper.categoryDistribution();
    }

    // ==================== 商家评价管理 ====================

    @ReadDataSource
    public PageResult<ProductEvaluation> getStoreEvaluations(Long storeId, int page, int size,
                                                              Integer minScore, Integer maxScore, Boolean replied) {
        Page<ProductEvaluation> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<ProductEvaluation> wrapper = new LambdaQueryWrapper<ProductEvaluation>()
                .eq(ProductEvaluation::getStoreId, storeId);
        if (minScore != null) wrapper.ge(ProductEvaluation::getRating, minScore);
        if (maxScore != null) wrapper.le(ProductEvaluation::getRating, maxScore);
        if (Boolean.TRUE.equals(replied)) wrapper.isNotNull(ProductEvaluation::getReplyContent);
        wrapper.orderByDesc(ProductEvaluation::getCreateTime);
        Page<ProductEvaluation> result = evaluationMapper.selectPage(pageObj, wrapper);
        // 批量填充商品名称和图片
        if (CollUtil.isNotEmpty(result.getRecords())) {
            List<Long> productIds = result.getRecords().stream()
                    .map(ProductEvaluation::getProductId).distinct().toList();
            List<ProductSpu> spuList = spuMapper.selectBatchIds(productIds);
            Map<Long, ProductSpu> spuMap = spuList.stream()
                    .collect(Collectors.toMap(ProductSpu::getId, s -> s, (a, b) -> a));
            result.getRecords().forEach(ev -> {
                ProductSpu spu = spuMap.get(ev.getProductId());
                if (spu != null) {
                    ev.setProductName(spu.getName());
                    ev.setProductImage(spu.getMainImage());
                }
            });
        }
        return PageResult.of(result);
    }

    @Transactional
    public void replyEvaluation(Long evaluationId, Long storeId, String content) {
        ProductEvaluation ev = evaluationMapper.selectById(evaluationId);
        if (ev == null) throw new BizException("评价不存在");
        if (!storeId.equals(ev.getStoreId())) throw new BizException("无权操作该评价");
        ev.setReplyContent(content);
        ev.setReplyTime(java.time.LocalDateTime.now());
        evaluationMapper.updateById(ev);
    }

    @Transactional
    public void appealEvaluation(Long evaluationId, Long storeId, String reason) {
        ProductEvaluation ev = evaluationMapper.selectById(evaluationId);
        if (ev == null) throw new BizException("评价不存在");
        if (!storeId.equals(ev.getStoreId())) throw new BizException("无权操作该评价");
        ev.setAppealReason(reason);
        ev.setAppealStatus(1); // 申诉中
        evaluationMapper.updateById(ev);
    }
}
