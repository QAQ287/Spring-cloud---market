package com.maket.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.product.entity.ProductSpu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface ProductSpuMapper extends BaseMapper<ProductSpu> {

    /**
     * 增加销量
     */
    @Update("UPDATE t_product_spu SET sales = sales + #{count} WHERE id = #{productId}")
    int addSales(@Param("productId") Long productId, @Param("count") int count);

    /**
     * 统计总商品数
     */
    @Select("SELECT COUNT(*) FROM t_product_spu WHERE deleted = 0")
    long countTotalProducts();

    /**
     * 统计总销量
     */
    @Select("SELECT COALESCE(SUM(sales), 0) FROM t_product_spu WHERE deleted = 0")
    long sumTotalSales();

    /**
     * 获取热销商品排行 Top N
     */
    @Select("SELECT id, name, sales, price, main_image AS mainImage FROM t_product_spu WHERE deleted = 0 AND status = 1 ORDER BY sales DESC LIMIT #{limit}")
    List<Map<String, Object>> selectTopSales(@Param("limit") int limit);

    /**
     * 商品分类占比（供运营大盘使用）
     * 返回每行：categoryId, name, count
     */
    @Select("SELECT s.category_id AS categoryId, COALESCE(c.name, '未分类') AS name, COUNT(*) AS count " +
            "FROM t_product_spu s LEFT JOIN t_product_category c ON c.id = s.category_id " +
            "WHERE s.deleted = 0 GROUP BY s.category_id, c.name ORDER BY count DESC")
    List<Map<String, Object>> categoryDistribution();
}
