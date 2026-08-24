package com.maket.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.admin.entity.SysDict;
import com.maket.admin.mapper.SysDictMapper;
import com.maket.common.cache.CacheEvict;
import com.maket.common.cache.Cacheable;
import com.maket.common.constant.RedisKeyConst;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 字典管理服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DictService {

    private final SysDictMapper dictMapper;

    public List<SysDict> getDictList(String dictCode) {
        LambdaQueryWrapper<SysDict> wrapper = new LambdaQueryWrapper<>();
        if (dictCode != null && !dictCode.isEmpty()) {
            wrapper.eq(SysDict::getDictCode, dictCode);
        }
        wrapper.orderByAsc(SysDict::getDictCode, SysDict::getSort);
        return dictMapper.selectList(wrapper);
    }

    @Cacheable(key = RedisKeyConst.SYSTEM_DICT, expire = 1800, useParams = true)
    public List<SysDict> getDictItems(String dictCode) {
        return dictMapper.selectList(new LambdaQueryWrapper<SysDict>()
                .eq(SysDict::getDictCode, dictCode)
                .eq(SysDict::getStatus, 1)
                .orderByAsc(SysDict::getSort));
    }

    public SysDict getDictById(Long id) {
        return dictMapper.selectById(id);
    }

    @CacheEvict(keys = {RedisKeyConst.SYSTEM_DICT})
    public void createDict(SysDict dict) {
        dictMapper.insert(dict);
    }

    @CacheEvict(keys = {RedisKeyConst.SYSTEM_DICT})
    public void updateDict(SysDict dict) {
        dictMapper.updateById(dict);
    }

    @CacheEvict(keys = {RedisKeyConst.SYSTEM_DICT})
    public void deleteDict(Long id) {
        dictMapper.deleteById(id);
    }
}
