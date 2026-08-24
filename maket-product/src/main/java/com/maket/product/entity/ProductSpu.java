package com.maket.product.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;

/**
 * 商品SPU实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_product_spu")
public class ProductSpu extends BaseEntity {

    private String name;
    private String subtitle; // 副标题
    private String keywords; // 搜索关键词，逗号分隔
    private Long categoryId;
    private Long brandId;
    private Long storeId; // 所属商家
    private String mainImage;
    private String images; // 多图JSON
    private String detail; // 商品详情HTML
    private BigDecimal price; // 最低价（展示用）
    private BigDecimal originalPrice; // 原价
    private Integer sales; // 总销量
    private Integer status; // 0下架 1上架 2审核中
    private Integer isRecommend; // 是否推荐 0否 1是
    private Integer isNew; // 是否新品 0否 1是
    private Integer sort; // 排序值
    private String specValues; // 规格JSON [{name:"颜色",values:["红","蓝"]}]
    private Integer freightTemplateId; // 运费模板ID

    @Version
    private Integer version; // 乐观锁

    /** 总库存（聚合t_product_sku.stock，不入库，供前端库存页显示） */
    @TableField(exist = false)
    private Integer totalStock;

    /** 库存预警阈值（不入库，前端默认10） */
    @TableField(exist = false)
    private Integer warningStock;

    // ==================== 前端字段映射（不入库） ====================

    /** 前端主图数组（与images字段互通），保存时自动序列化到images */
    @TableField(exist = false)
    private List<String> mainImages;

    public List<String> getMainImages() {
        if (this.mainImages != null && !this.mainImages.isEmpty()) {
            return this.mainImages;
        }
        if (this.images != null && !this.images.isEmpty()) {
            try {
                return cn.hutool.json.JSONUtil.toList(this.images, String.class);
            } catch (Exception e) {
                return List.of(this.images);
            }
        }
        if (this.mainImage != null && !this.mainImage.isEmpty()) {
            List<String> list = new java.util.ArrayList<>();
            list.add(this.mainImage);
            return list;
        }
        return new java.util.ArrayList<>();
    }

    public void setMainImages(List<String> mainImages) {
        this.mainImages = mainImages;
        if (mainImages != null && !mainImages.isEmpty()) {
            this.images = cn.hutool.json.JSONUtil.toJsonStr(mainImages);
            this.mainImage = mainImages.get(0);
        }
    }

    /** 前端市场价格字段（与originalPrice互通） */
    @TableField(exist = false)
    private BigDecimal marketPrice;

    public BigDecimal getMarketPrice() {
        return this.originalPrice;
    }

    public void setMarketPrice(BigDecimal marketPrice) {
        this.marketPrice = marketPrice;
        this.originalPrice = marketPrice;
    }

    /** 前端成本价字段（与ProductSku.costPrice不同，此处仅做透传） */
    @TableField(exist = false)
    private BigDecimal costPrice;

    /** 前端轮播图字符串（逗号分隔，与images字段互通） */
    @TableField(exist = false)
    private String bannerImagesStr;

    public String getBannerImagesStr() {
        return this.bannerImagesStr;
    }

    public void setBannerImagesStr(String bannerImagesStr) {
        this.bannerImagesStr = bannerImagesStr;
        if (bannerImagesStr != null && !bannerImagesStr.isEmpty()) {
            String[] urls = bannerImagesStr.split(",");
            this.images = cn.hutool.json.JSONUtil.toJsonStr(java.util.Arrays.asList(urls));
            if (urls.length > 0 && (this.mainImage == null || this.mainImage.isEmpty())) {
                this.mainImage = urls[0].trim();
            }
        }
    }
}
