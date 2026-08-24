package com.maket.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.product.entity.ProductAnswer;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ProductAnswerMapper extends BaseMapper<ProductAnswer> {

    default List<ProductAnswer> selectByQuestionId(Long questionId) {
        return selectList(new LambdaQueryWrapper<ProductAnswer>()
                .eq(ProductAnswer::getQuestionId, questionId)
                .orderByDesc(ProductAnswer::getCreateTime));
    }

    default int countByQuestionId(Long questionId) {
        return Math.toIntExact(selectCount(new LambdaQueryWrapper<ProductAnswer>().eq(ProductAnswer::getQuestionId, questionId)));
    }
}