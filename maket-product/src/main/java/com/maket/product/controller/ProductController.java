package com.maket.product.controller;

import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.product.entity.FreightTemplate;
import com.maket.common.utils.UserContext;
import com.maket.product.config.ProductBlockHandlers;
import com.maket.product.entity.*;
import com.maket.product.service.ProductService;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import cn.hutool.core.collection.CollUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 商品控制器
 */
@Tag(name = "商品管理")
@RestController
@RequestMapping("/product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    // ==================== C端接口 ====================

    @Operation(summary = "缓存命中率统计（压测埋点）")
    @GetMapping("/cache-stats")
    public R<Map<String, Long>> getCacheStats() {
        return R.ok(productService.getCacheStats());
    }

    @Operation(summary = "商品详情（含SKU列表，编辑回显用）")
    @GetMapping("/detail/{id}")
    @SentinelResource(value = "productDetail", blockHandler = "productDetailBlockHandler", blockHandlerClass = ProductBlockHandlers.class)
    public R<ProductDetailVO> getDetail(@PathVariable("id") Long id) {
        ProductSpu spu = productService.getProductDetail(id);
        if (spu == null) {
            return R.fail(404, "商品不存在");
        }
        List<ProductSku> skuList = productService.getSkuList(id);
        ProductDetailVO vo = new ProductDetailVO();
        // 拷贝 SPU 字段
        vo.setId(spu.getId());
        vo.setName(spu.getName());
        vo.setSubtitle(spu.getSubtitle());
        vo.setKeywords(spu.getKeywords());
        vo.setCategoryId(spu.getCategoryId());
        vo.setBrandId(spu.getBrandId());
        vo.setStoreId(spu.getStoreId());
        vo.setMainImage(spu.getMainImage());
        vo.setImages(spu.getImages());
        vo.setDetail(spu.getDetail());
        vo.setPrice(spu.getPrice());
        vo.setOriginalPrice(spu.getOriginalPrice());
        vo.setSales(spu.getSales());
        vo.setStatus(spu.getStatus());
        vo.setIsRecommend(spu.getIsRecommend());
        vo.setIsNew(spu.getIsNew());
        vo.setSort(spu.getSort());
        vo.setSpecValues(spu.getSpecValues());
        vo.setFreightTemplateId(spu.getFreightTemplateId());
        vo.setCreateTime(spu.getCreateTime());
        vo.setUpdateTime(spu.getUpdateTime());
        // 补充 SKU 列表
        vo.setSkuList(skuList);
        // 计算总库存
        int totalStock = skuList != null ? skuList.stream().mapToInt(s -> s.getStock() != null ? s.getStock() : 0).sum() : 0;
        vo.setTotalStock(totalStock);
        // 规格参数回显
        vo.setSpecParams(spu.getSpecValues());
        return R.ok(vo);
    }

    @Operation(summary = "SKU成交价快照（下单计价）")
    @GetMapping("/sku/item/{skuId}")
    public R<Map<String, Object>> getSkuQuote(@PathVariable("skuId") Long skuId) {
        return R.ok(productService.getSkuQuote(skuId));
    }

    @Operation(summary = "获取商品SKU列表")
    @GetMapping("/sku/{spuId}")
    @SentinelResource(value = "skuList", blockHandler = "skuListBlockHandler", blockHandlerClass = ProductBlockHandlers.class)
    public R<List<ProductSku>> getSkuList(@PathVariable("spuId") Long spuId) {
        return R.ok(productService.getSkuList(spuId));
    }

    @Operation(summary = "商品列表")
    @GetMapping("/list")
    public R<PageResult<ProductSpu>> getProductList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "sort", defaultValue = "default") String sort,
            @RequestParam(value = "storeId", required = false) Long storeId) {
        // C端列表固定只查上架商品
        return R.ok(productService.getProductList(page, size, categoryId, keyword, sort, storeId, 1));
    }

    @Operation(summary = "首页推荐商品")
    @GetMapping("/recommend")
    public R<List<ProductSpu>> getRecommendProducts(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        return R.ok(productService.getRecommendProducts(limit));
    }

    @Operation(summary = "获取分类树")
    @GetMapping("/category/tree")
    public R<List<ProductCategory>> getCategoryTree() {
        return R.ok(productService.getCategoryTree());
    }

    @Operation(summary = "获取品牌列表")
    @GetMapping("/brand/list")
    public R<List<ProductBrand>> getBrandList() {
        return R.ok(productService.getBrandList());
    }

    @Operation(summary = "商品评价列表")
    @GetMapping("/evaluation/{productId}")
    public R<PageResult<ProductEvaluation>> getEvaluationList(
            @PathVariable("productId") Long productId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return R.ok(productService.getEvaluationList(productId, page, size));
    }

    @Operation(summary = "提交商品评价")
    @PostMapping("/evaluation/submit")
    public R<Void> submitEvaluation(@Valid @RequestBody ProductEvaluation evaluation) {
        productService.submitEvaluation(evaluation);
        return R.ok();
    }

    // ==================== B端商家接口 ====================

    @Operation(summary = "商家商品列表")
    @GetMapping("/merchant/list")
    public R<PageResult<ProductSpu>> getMerchantProductList(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "sort", defaultValue = "default") String sort) {
        Long storeId = UserContext.getStoreId();
        // status 为 null 时不过滤状态（查所有状态），供商家后台查看下架/审核中商品
        return R.ok(productService.getProductList(page, size, categoryId, keyword, sort, storeId, status));
    }

    @Operation(summary = "商家创建商品")
    @PostMapping("/merchant/create")
    public R<Long> createProduct(@Valid @RequestBody ProductSaveDTO dto) {
        Long storeId = UserContext.getStoreId();
        return R.ok(productService.createProduct(dto, buildSkuListForCreate(dto), storeId));
    }

    @Operation(summary = "商家更新商品")
    @PutMapping("/merchant/update")
    public R<Void> updateProduct(@Valid @RequestBody ProductSaveDTO dto) {
        Long storeId = UserContext.getStoreId();
        // 编辑时传了skuList才更新SKU；未传则只更新SPU字段（如库存调整走专用接口）
        productService.updateProduct(dto, dto.getSkuList(), storeId);
        return R.ok();
    }

    @Operation(summary = "运费模板列表")
    @GetMapping("/merchant/freight/list")
    public R<List<FreightTemplate>> listFreightTemplates() {
        return R.ok(productService.listFreightTemplates());
    }

    @Operation(summary = "新增运费模板")
    @PostMapping("/merchant/freight")
    public R<Long> saveFreightTemplate(@RequestParam("name") String name,
                                       @RequestParam("fee") BigDecimal fee) {
        return R.ok(productService.saveFreightTemplate(name, fee));
    }

    @Operation(summary = "商家调整商品库存")
    @PutMapping("/merchant/stock/{spuId}")
    public R<Void> updateStock(@PathVariable("spuId") Long spuId,
                               @RequestParam("stock") Integer stock) {
        Long storeId = UserContext.getStoreId();
        productService.updateSpuStock(spuId, stock, storeId);
        return R.ok();
    }

    @Operation(summary = "商家删除商品（软删除）")
    @DeleteMapping("/merchant/{id}")
    public R<Void> deleteProduct(@PathVariable("id") Long id) {
        Long storeId = UserContext.getStoreId();
        productService.deleteProduct(id, storeId);
        return R.ok();
    }

    @Operation(summary = "批量调整库存")
    @PostMapping("/stock/batch-update")
    public R<Void> batchUpdateStock(@RequestBody BatchStockUpdateDTO dto) {
        Long storeId = UserContext.getStoreId();
        productService.batchUpdateStock(dto.getIds(), dto.getMode(), dto.getAmount(), storeId);
        return R.ok();
    }

    /**
     * 创建商品时构造SKU列表
     * 有SKU用SKU；无SKU但totalStock>0时生成默认SKU，保证库存可存
     */
    private List<ProductSku> buildSkuListForCreate(ProductSaveDTO dto) {
        if (CollUtil.isNotEmpty(dto.getSkuList())) {
            return dto.getSkuList();
        }
        Integer totalStock = dto.getTotalStock();
        if (totalStock != null && totalStock > 0) {
            ProductSku defaultSku = new ProductSku();
            defaultSku.setSkuCode("DEFAULT-" + System.currentTimeMillis());
            defaultSku.setSpecValues("默认");
            defaultSku.setPrice(dto.getPrice());
            defaultSku.setStock(totalStock);
            defaultSku.setStatus(1);
            return List.of(defaultSku);
        }
        return null;
    }

    @Operation(summary = "商品上架/下架")
    @PutMapping("/merchant/status/{id}")
    public R<Void> toggleStatus(@PathVariable("id") Long id, @RequestParam(value = "status") Integer status) {
        Long storeId = UserContext.getStoreId();
        productService.toggleProductStatus(id, status, storeId);
        return R.ok();
    }

    // ==================== 统计接口（运营后台调用） ====================

    @Operation(summary = "总商品数")
    @GetMapping("/stats/total")
    public R<Long> getTotalProducts() {
        return R.ok(productService.getTotalProducts());
    }

    @Operation(summary = "库存统计（低库存数、售罄数）")
    @GetMapping("/stats/stock")
    public R<Map<String, Object>> getStockStats() {
        return R.ok(productService.getStockStats());
    }

    @Operation(summary = "热销商品排行")
    @GetMapping("/stats/sales")
    public R<List<Map<String, Object>>> getTopSales(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        return R.ok(productService.getTopSales(limit));
    }

    @Operation(summary = "商品分类占比（供运营大盘使用）")
    @GetMapping("/stats/category-dist")
    public R<List<Map<String, Object>>> getCategoryDistribution() {
        return R.ok(productService.getCategoryDistribution());
    }

    // ==================== 库存操作接口（内部调用） ====================

    @Operation(summary = "锁定库存")
    @PostMapping("/stock/lock/{skuId}")
    public R<Void> lockStock(@PathVariable("skuId") Long skuId, @RequestParam("count") int count) {
        productService.lockStock(skuId, count);
        return R.ok();
    }

    @Operation(summary = "释放库存")
    @PostMapping("/stock/unlock/{skuId}")
    public R<Void> unlockStock(@PathVariable("skuId") Long skuId, @RequestParam("count") int count) {
        productService.unlockStock(skuId, count);
        return R.ok();
    }

    @Operation(summary = "确认库存扣减（支付成功，同时更新销量）")
    @PostMapping("/stock/confirm/{skuId}")
    public R<Void> confirmStock(@PathVariable("skuId") Long skuId, @RequestParam("count") int count) {
        productService.confirmStock(skuId, count);
        return R.ok();
    }

    @Operation(summary = "退款回补库存")
    @PostMapping("/stock/restore/{skuId}")
    public R<Void> restoreStock(@PathVariable("skuId") Long skuId, @RequestParam("count") int count) {
        productService.restoreStock(skuId, count);
        return R.ok();
    }

    @Operation(summary = "累计销量")
    @GetMapping("/stats/sales-total")
    public R<Long> getSalesTotal() {
        return R.ok(productService.getTotalSales());
    }

    // ==================== 商家评价管理 ====================

    @Operation(summary = "商家评价列表")
    @GetMapping("/evaluation/store")
    public R<PageResult<ProductEvaluation>> getStoreEvaluations(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "minScore", required = false) Integer minScore,
            @RequestParam(value = "maxScore", required = false) Integer maxScore,
            @RequestParam(value = "replied", required = false) Boolean replied) {
        Long storeId = com.maket.common.utils.UserContext.getStoreId();
        return R.ok(productService.getStoreEvaluations(storeId, page, size, minScore, maxScore, replied));
    }

    @Operation(summary = "回复评价")
    @PutMapping("/evaluation/reply/{id}")
    public R<Void> replyEvaluation(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Long storeId = com.maket.common.utils.UserContext.getStoreId();
        productService.replyEvaluation(id, storeId, body.get("content"));
        return R.ok();
    }

    @Operation(summary = "申诉评价")
    @PostMapping("/evaluation/appeal/{id}")
    public R<Void> appealEvaluation(@PathVariable Long id, @RequestParam String reason) {
        Long storeId = com.maket.common.utils.UserContext.getStoreId();
        productService.appealEvaluation(id, storeId, reason);
        return R.ok();
    }
}
