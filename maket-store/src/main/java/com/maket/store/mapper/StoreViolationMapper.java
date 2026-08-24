package com.maket.store.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.store.entity.StoreViolation;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface StoreViolationMapper extends BaseMapper<StoreViolation> {

    default List<StoreViolation> selectByStoreId(Long storeId) {
        return selectList(new LambdaQueryWrapper<StoreViolation>()
                .eq(StoreViolation::getStoreId, storeId)
                .orderByDesc(StoreViolation::getCreateTime));
    }

    default List<StoreViolation> selectPending() {
        return selectList(new LambdaQueryWrapper<StoreViolation>()
                .eq(StoreViolation::getStatus, 0)
                .orderByDesc(StoreViolation::getCreateTime));
    }
}