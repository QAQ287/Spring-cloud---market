package com.maket.marketing.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.marketing.entity.ComboProduct;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ComboProductMapper extends BaseMapper<ComboProduct> {

    default List<ComboProduct> selectByComboId(Long comboId) {
        return selectList(new LambdaQueryWrapper<ComboProduct>()
                .eq(ComboProduct::getComboId, comboId)
                .orderByAsc(ComboProduct::getSortOrder));
    }
}