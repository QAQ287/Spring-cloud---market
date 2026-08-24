package com.maket.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.product.entity.ProductQuestion;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ProductQuestionMapper extends BaseMapper<ProductQuestion> {

    default Page<ProductQuestion> selectBySpuId(Long spuId, Page<ProductQuestion> page) {
        return selectPage(page, new LambdaQueryWrapper<ProductQuestion>()
                .eq(ProductQuestion::getSpuId, spuId)
                .orderByDesc(ProductQuestion::getCreateTime));
    }

    default List<ProductQuestion> selectNeedReview() {
        return selectList(new LambdaQueryWrapper<ProductQuestion>()
                .eq(ProductQuestion::getStatus, 0)
                .orderByDesc(ProductQuestion::getCreateTime));
    }
}