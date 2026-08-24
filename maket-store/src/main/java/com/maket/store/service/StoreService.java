package com.maket.store.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.common.cache.CacheEvict;
import com.maket.common.cache.Cacheable;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.common.utils.UserContext;
import com.maket.store.entity.Store;
import com.maket.store.entity.StoreStaff;
import com.maket.store.mapper.StoreMapper;
import com.maket.store.mapper.StoreStaffMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 商家服务实现
 *
 * 说明：商家数据看板已统一迁移至 StoreManageController.getDashboard()，
 * 该方法通过 OrderFeign + ProductFeign 获取真实数据，避免重复维护。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreMapper storeMapper;
    private final StoreStaffMapper storeStaffMapper;

    /**
     * 获取店铺信息（缓存5分钟）
     */
    @Cacheable(key = "store:info:", expire = 300, useParams = true)
    public Store getStoreInfo(Long storeId) {
        Store store = storeMapper.selectById(storeId);
        if (store == null) {
            throw new BizException(ErrorCode.STORE_NOT_FOUND);
        }
        return store;
    }

    /**
     * 获取当前商家的店铺
     *
     * 说明：历史数据可能存在同一 user_id 下多个店铺，按 ID 倒序取最新创建的店铺。
     */
    public Store getMyStore() {
        Long userId = UserContext.requireUserId();
        return getStoreByUserId(userId);
    }

    /**
     * 按 userId 查询店铺（供登录流程内部调用，不依赖请求上下文）
     *
     * 说明：各业务服务 Sa-Token 使用不同 Redis database，session 跨服务不共享，
     * 登录时 auth 服务调用本方法显式传 userId，避免依赖 UserContext 导致拿不到登录态。
     *
     * 查询顺序：
     * 1. 先查 t_store.user_id = userId（店主本人）
     * 2. 若未命中，查 t_store_staff.user_id = userId（子账号），按 store_id 关联回 t_store
     * 这样商家子账号登录后也能正确绑定到归属店铺，X-Store-Id 透传给下游服务。
     */
    public Store getStoreByUserId(Long userId) {
        // 1. 店主本人
        Store store = storeMapper.selectList(
                        new LambdaQueryWrapper<Store>()
                                .eq(Store::getUserId, userId)
                                .orderByDesc(Store::getId)
                                .last("LIMIT 1"))
                .stream()
                .findFirst()
                .orElse(null);
        if (store != null) {
            return store;
        }

        // 2. 子账号 — 通过 t_store_staff 关联回 t_store
        StoreStaff staff = storeStaffMapper.selectOne(
                new LambdaQueryWrapper<StoreStaff>()
                        .eq(StoreStaff::getUserId, userId)
                        .eq(StoreStaff::getStatus, 1)
                        .last("LIMIT 1"));
        if (staff == null) {
            throw new BizException(ErrorCode.STORE_NOT_FOUND);
        }
        Store staffStore = storeMapper.selectById(staff.getStoreId());
        if (staffStore == null) {
            log.warn("子账号关联的店铺不存在: userId={}, storeId={}", userId, staff.getStoreId());
            throw new BizException(ErrorCode.STORE_NOT_FOUND);
        }
        return staffStore;
    }

    /**
     * 申请开店
     */
    @Transactional(rollbackFor = Exception.class)
    public void applyStore(Store store) {
        Long userId = UserContext.requireUserId();
        // 检查是否已有店铺
        Long count = storeMapper.selectCount(
                new LambdaQueryWrapper<Store>().eq(Store::getUserId, userId));
        if (count > 0) {
            throw new BizException("已有店铺，不可重复申请");
        }
        store.setUserId(userId);
        store.setStatus(0); // 待审核
        store.setScore(50);
        store.setSales(0);
        store.setProductCount(0);
        storeMapper.insert(store);
    }

    /**
     * 更新店铺信息（更新后主动失效缓存）
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(keys = {"store:info:"})
    public void updateStore(Store store) {
        Store existing = getMyStore();
        store.setId(existing.getId());
        storeMapper.updateById(store);
    }
}
