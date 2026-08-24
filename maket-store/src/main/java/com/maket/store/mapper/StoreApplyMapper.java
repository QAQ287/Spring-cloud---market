package com.maket.store.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.store.entity.StoreApply;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface StoreApplyMapper extends BaseMapper<StoreApply> {

    default List<StoreApply> selectPending() {
        return selectList(new LambdaQueryWrapper<StoreApply>()
                .eq(StoreApply::getStatus, 0)
                .orderByDesc(StoreApply::getCreateTime));
    }
}