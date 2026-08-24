package com.maket.store.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.maket.store.entity.StoreBillItem;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface StoreBillItemMapper extends BaseMapper<StoreBillItem> {

    default List<StoreBillItem> selectByBillId(Long billId) {
        return selectList(new LambdaQueryWrapper<StoreBillItem>().eq(StoreBillItem::getBillId, billId));
    }
}