package com.maket.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.product.entity.ProductSku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ProductSkuMapper extends BaseMapper<ProductSku> {

    /**
     * 扣减库存（乐观锁方式）
     */
    @Update("UPDATE t_product_sku SET stock = stock - #{count}, lock_stock = lock_stock + #{count} " +
            "WHERE id = #{skuId} AND stock >= #{count} AND deleted = 0")
    int lockStock(@Param("skuId") Long skuId, @Param("count") int count);

    /**
     * 释放锁定库存
     */
    @Update("UPDATE t_product_sku SET stock = stock + #{count}, lock_stock = lock_stock - #{count} " +
            "WHERE id = #{skuId} AND lock_stock >= #{count} AND deleted = 0")
    int unlockStock(@Param("skuId") Long skuId, @Param("count") int count);

    /**
     * 确认扣减库存（支付后）
     */
    @Update("UPDATE t_product_sku SET lock_stock = lock_stock - #{count}, sales = sales + #{count} " +
            "WHERE id = #{skuId} AND lock_stock >= #{count} AND deleted = 0")
    int confirmStock(@Param("skuId") Long skuId, @Param("count") int count);

    /**
     * 回补库存（退款）
     */
    @Update("UPDATE t_product_sku SET stock = stock + #{count}, sales = sales - #{count} " +
            "WHERE id = #{skuId} AND deleted = 0")
    int restoreStock(@Param("skuId") Long skuId, @Param("count") int count);

    /**
     * 设置某SPU下所有SKU的库存为指定值（商家后台直接调整）
     */
    @Update("UPDATE t_product_sku SET stock = #{stock} WHERE spu_id = #{spuId} AND deleted = 0")
    int setStockBySpuId(@Param("spuId") Long spuId, @Param("stock") int stock);

    /**
     * 增加某SPU下所有SKU的库存
     */
    @Update("UPDATE t_product_sku SET stock = stock + #{count} WHERE spu_id = #{spuId} AND deleted = 0")
    int addStockBySpuId(@Param("spuId") Long spuId, @Param("count") int count);

    /**
     * 减少某SPU下所有SKU的库存（不低于0）
     */
    @Update("UPDATE t_product_sku SET stock = GREATEST(0, stock - #{count}) WHERE spu_id = #{spuId} AND deleted = 0")
    int reduceStockBySpuId(@Param("spuId") Long spuId, @Param("count") int count);
}
