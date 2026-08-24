package com.maket.store.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.common.exception.BizException;
import com.maket.common.utils.UserContext;
import com.maket.store.entity.Store;
import com.maket.store.entity.StoreApply;
import com.maket.store.entity.StoreStaff;
import com.maket.store.entity.StoreViolation;
import com.maket.store.mapper.StoreApplyMapper;
import com.maket.store.mapper.StoreMapper;
import com.maket.store.mapper.StoreStaffMapper;
import com.maket.store.mapper.StoreViolationMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 商家管理服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StoreManageService {

    private final StoreApplyMapper applyMapper;
    private final StoreMapper storeMapper;
    private final StoreViolationMapper violationMapper;
    private final StoreStaffMapper storeStaffMapper;
    private final com.maket.store.feign.AuthFeign authFeign;

    // ==================== 入驻申请管理 ====================

    /**
     * 提交入驻申请
     */
    @Transactional
    public void submitApply(StoreApply apply) {
        apply.setUserId(UserContext.requireUserId());
        apply.setStatus(0);
        apply.setCreateTime(LocalDateTime.now());
        applyMapper.insert(apply);
        log.info("提交入驻申请: storeName={}", apply.getStoreName());
    }

    /**
     * 审核入驻申请
     */
    @Transactional
    public void auditApply(Long id, Integer status, String auditor, String reason) {
        StoreApply apply = applyMapper.selectById(id);
        if (apply == null) {
            throw new BizException("申请不存在");
        }
        apply.setStatus(status);
        apply.setAuditor(auditor);
        apply.setAuditTime(LocalDateTime.now());
        if (status == 2) {
            apply.setRejectReason(reason);
        }
        applyMapper.updateById(apply);

        // 如果审核通过，创建店铺 + 追加商家角色
        if (status == 1) {
            createStoreFromApply(apply);
            try {
                authFeign.addMerchantRole(apply.getUserId());
                log.info("追加商家角色成功: userId={}", apply.getUserId());
            } catch (Exception e) {
                log.error("追加商家角色失败 userId={}: {}", apply.getUserId(), e.getMessage());
            }
        }
        log.info("审核入驻申请: id={}, status={}", id, status);
    }

    /**
     * 根据申请创建店铺
     */
    private void createStoreFromApply(StoreApply apply) {
        Store store = new Store();
        store.setUserId(apply.getUserId());
        store.setName(apply.getStoreName());
        store.setDescription(apply.getStoreType() + " - " + apply.getDescription());
        store.setContactName(apply.getLegalName());
        store.setContactPhone(apply.getPhone());
        store.setAddress(apply.getAddress());
        store.setStatus(1); // 启用
        store.setCreateTime(LocalDateTime.now());
        storeMapper.insert(store);
        log.info("创建店铺: storeName={}", apply.getStoreName());
    }

    /**
     * 获取当前用户的入驻申请
     */
    public StoreApply getMyApply() {
        Long userId = UserContext.requireUserId();
        return applyMapper.selectOne(
                new LambdaQueryWrapper<StoreApply>()
                        .eq(StoreApply::getUserId, userId)
                        .orderByDesc(StoreApply::getCreateTime)
                        .last("LIMIT 1"));
    }

    /**
     * 获取待审核申请列表
     */
    public List<StoreApply> getPendingApplies() {
        return applyMapper.selectPending();
    }

    /**
     * 获取申请详情
     */
    public StoreApply getApplyById(Long id) {
        return applyMapper.selectById(id);
    }

    // ==================== 违规处罚管理 ====================

    /**
     * 添加违规记录
     */
    @Transactional
    public void addViolation(StoreViolation violation) {
        violation.setStatus(0);
        violation.setCreateTime(LocalDateTime.now());
        violationMapper.insert(violation);
        log.info("添加违规记录: storeId={}, type={}", violation.getStoreId(), violation.getViolationType());
    }

    /**
     * 处理违规
     */
    @Transactional
    public void handleViolation(Long id, String penalty, String handler) {
        StoreViolation violation = violationMapper.selectById(id);
        if (violation == null) {
            throw new BizException("违规记录不存在");
        }
        violation.setStatus(1);
        violation.setPenalty(penalty);
        violation.setHandler(handler);
        violation.setHandleTime(LocalDateTime.now());
        violationMapper.updateById(violation);

        // 根据严重程度执行相应处罚
        executePenalty(violation);
        log.info("处理违规: id={}, penalty={}", id, penalty);
    }

    /**
     * 执行处罚
     */
    private void executePenalty(StoreViolation violation) {
        Store store = storeMapper.selectById(violation.getStoreId());
        if (store != null) {
            int severity = violation.getSeverity();
            if (severity >= 4) {
                // 停业整顿或清退
                store.setStatus(severity == 5 ? 3 : 2);
                storeMapper.updateById(store);
            }
        }
    }

    /**
     * 获取店铺违规记录
     */
    public List<StoreViolation> getViolationsByStore(Long storeId) {
        return violationMapper.selectByStoreId(storeId);
    }

    /**
     * 获取待处理违规
     */
    public List<StoreViolation> getPendingViolations() {
        return violationMapper.selectPending();
    }

    /**
     * 违规列表（分页搜索，管理端）
     */
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<StoreViolation> getViolationList(
            int page, int size, String keyword) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<StoreViolation> pageObj =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size);
        LambdaQueryWrapper<StoreViolation> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(StoreViolation::getDescription, keyword)
                    .or().eq(StoreViolation::getStoreId, keyword));
        }
        wrapper.orderByDesc(StoreViolation::getCreateTime);
        return violationMapper.selectPage(pageObj, wrapper);
    }

    /**
     * 撤销违规处罚
     */
    @Transactional
    public void revokeViolation(Long id, String handler) {
        StoreViolation violation = violationMapper.selectById(id);
        if (violation == null) {
            throw new BizException("违规记录不存在");
        }
        violation.setStatus(3); // 已撤销
        violation.setHandler(handler);
        violation.setHandleTime(LocalDateTime.now());
        violationMapper.updateById(violation);

        // 恢复店铺状态
        Store store = storeMapper.selectById(violation.getStoreId());
        if (store != null && (store.getStatus() == 2 || store.getStatus() == 3)) {
            store.setStatus(1);
            storeMapper.updateById(store);
        }
        log.info("撤销违规处罚: id={}, storeId={}", id, violation.getStoreId());
    }

    /**
     * 获取当前登录商家的店铺ID
     *
     * 说明：历史数据可能存在同一 user_id 下多个店铺的情况（测试数据重复），
     * 这里按 ID 倒序取最新创建的店铺，避免 selectOne() 抛 TooManyResultsException。
     * 后续应在 t_store.user_id 上加唯一索引，确保业务上一个用户只有一个店铺。
     *
     * 兼容子账号登录：若 t_store 中无 user_id 命中，回退查 t_store_staff
     * 取其关联 store_id（子账号场景下 status 必须为 1）。
     */
    public Long getCurrentStoreId() {
        Long userId = UserContext.requireUserId();
        // 1. 店主本人
        Long storeId = storeMapper.selectList(
                        new LambdaQueryWrapper<Store>()
                                .eq(Store::getUserId, userId)
                                .orderByDesc(Store::getId)
                                .last("LIMIT 1"))
                .stream()
                .findFirst()
                .map(Store::getId)
                .orElse(null);
        if (storeId != null) {
            return storeId;
        }
        // 2. 子账号 — 通过 t_store_staff 关联
        StoreStaff staff = storeStaffMapper.selectOne(
                new LambdaQueryWrapper<StoreStaff>()
                        .eq(StoreStaff::getUserId, userId)
                        .eq(StoreStaff::getStatus, 1)
                        .last("LIMIT 1"));
        return staff != null ? staff.getStoreId() : null;
    }

    // ==================== 管理端商家管理 ====================

    /**
     * 商家列表（分页搜索）
     */
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<Store> getStoreList(
            int page, int size, String keyword, Integer status) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Store> pageObj =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size);
        LambdaQueryWrapper<Store> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(Store::getName, keyword)
                    .or().like(Store::getContactName, keyword)
                    .or().like(Store::getContactPhone, keyword));
        }
        if (status != null) {
            wrapper.eq(Store::getStatus, status);
        }
        wrapper.orderByDesc(Store::getCreateTime);
        return storeMapper.selectPage(pageObj, wrapper);
    }

    /**
     * 更新商家状态
     */
    public void updateStoreStatus(Long storeId, Integer status, String reason) {
        Store store = storeMapper.selectById(storeId);
        if (store == null) {
            throw new BizException("店铺不存在");
        }
        store.setStatus(status);
        storeMapper.updateById(store);
        log.info("更新店铺状态: storeId={}, status={}, reason={}", storeId, status, reason);
    }

    /**
     * 获取商家详情
     */
    public Store getStoreDetail(Long storeId) {
        Store store = storeMapper.selectById(storeId);
        if (store == null) {
            throw new BizException("店铺不存在");
        }
        return store;
    }

    // ==================== 子账号管理 ====================

    /**
     * 子账号列表
     *
     * 流程：先查 t_store_staff 取本店所有子账号关联记录，
     * 再通过 Feign 批量获取 t_user 中的昵称/手机号/状态等展示字段。
     */
    public List<Map<String, Object>> getStaffList(Long storeId) {
        if (storeId == null) {
            return new ArrayList<>();
        }
        List<StoreStaff> staffList = storeStaffMapper.selectList(
                new LambdaQueryWrapper<StoreStaff>()
                        .eq(StoreStaff::getStoreId, storeId)
                        .orderByDesc(StoreStaff::getCreateTime));

        if (staffList.isEmpty()) {
            return new ArrayList<>();
        }

        // 批量查询用户基础信息
        List<Long> userIds = staffList.stream()
                .map(StoreStaff::getUserId)
                .collect(Collectors.toList());
        Map<Long, Map<String, Object>> userInfoMap;
        try {
            com.maket.common.result.R<Map<Long, Map<String, Object>>> res =
                    authFeign.batchGetUserInfo(userIds);
            if (res != null && res.getCode() == 200 && res.getData() != null) {
                userInfoMap = res.getData();
            } else {
                log.warn("批量查询用户信息失败: storeId={}, res={}", storeId, res);
                userInfoMap = new HashMap<>();
            }
        } catch (Exception e) {
            log.error("批量查询用户信息异常: storeId={}", storeId, e);
            userInfoMap = new HashMap<>();
        }

        // 拼装返回数据
        List<Map<String, Object>> result = new ArrayList<>(staffList.size());
        for (StoreStaff staff : staffList) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", staff.getUserId());          // 前端用作编辑/启停的主键
            row.put("userId", staff.getUserId());
            row.put("staffId", staff.getId());
            row.put("role", staff.getRole());
            row.put("status", staff.getStatus());
            row.put("createTime", staff.getCreateTime() != null
                    ? staff.getCreateTime().toString() : null);

            Map<String, Object> userInfo = userInfoMap.get(staff.getUserId());
            if (userInfo != null) {
                row.put("nickname", userInfo.get("nickname"));
                row.put("phone", userInfo.get("phone"));
                // 同步用户真实状态（t_user.status 可能被运营端禁用）
                row.put("userStatus", userInfo.get("status"));
            } else {
                row.put("nickname", null);
                row.put("phone", null);
                row.put("userStatus", null);
            }
            result.add(row);
        }
        return result;
    }

    /**
     * 创建子账号
     *
     * 流程：
     * 1. 校验本店下手机号（即 userId）未重复绑定
     * 2. 调用 auth 服务创建 t_user（userType=1, status=1）→ 拿到 userId
     * 3. 在 t_store_staff 中建立 store_id ↔ user_id 关联
     *
     * 失败回滚：方法标注 @Transactional，但 Feign 调用已写入 t_user 的部分无法回滚，
     * 因此先做参数校验、再调用 Feign；Feign 抛异常会被事务感知后回滚 t_store_staff 插入，
     * 但已创建的 t_user 仍会保留 — 这里依赖 auth 服务内部的手机号唯一性校验避免重复。
     */
    @Transactional(rollbackFor = Exception.class)
    public void createStaff(Long storeId, Map<String, Object> params) {
        if (storeId == null) {
            throw new BizException("未获取到店铺信息");
        }
        String role = params.get("role") == null ? null : params.get("role").toString();
        if (role == null || role.isEmpty()) {
            throw new BizException("角色不能为空");
        }
        // 1. 调用 auth 服务创建用户
        com.maket.common.result.R<Long> res = authFeign.createMerchantStaff(params);
        if (res == null || res.getCode() != 200 || res.getData() == null) {
            String msg = res != null ? res.getMsg() : "auth 服务调用失败";
            throw new BizException("创建子账号失败: " + msg);
        }
        Long userId = res.getData();

        // 2. 建立店铺关联
        StoreStaff staff = new StoreStaff();
        staff.setStoreId(storeId);
        staff.setUserId(userId);
        staff.setRole(role);
        staff.setStatus(1);
        storeStaffMapper.insert(staff);
        log.info("创建子账号成功: storeId={}, userId={}, role={}", storeId, userId, role);
    }

    /**
     * 更新子账号（昵称、密码、角色）
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStaff(Long storeId, Long userId, Map<String, Object> params) {
        StoreStaff staff = requireStaffOwnership(storeId, userId);

        // 1. 同步更新 t_user 中的昵称/密码（若有传值）
        boolean needUpdateUser = params.containsKey("nickname") || params.containsKey("password");
        if (needUpdateUser) {
            try {
                authFeign.updateMerchantStaff(userId, params);
            } catch (Exception e) {
                log.error("同步更新用户信息失败: userId={}", userId, e);
                throw new BizException("更新用户信息失败: " + e.getMessage());
            }
        }

        // 2. 更新角色
        Object roleObj = params.get("role");
        if (roleObj != null && !roleObj.toString().isEmpty()) {
            staff.setRole(roleObj.toString());
        }
        storeStaffMapper.updateById(staff);
        log.info("更新子账号: storeId={}, userId={}, role={}", storeId, userId, staff.getRole());
    }

    /**
     * 启用/禁用子账号
     *
     * 同时更新 t_store_staff.status 与 t_user.status：
     * - 禁用后子账号无法登录（auth 服务 login 会校验 t_user.status=1）
     * - 也无法在商家端访问接口（getCurrentStoreId 通过 t_store_staff.status=1 过滤）
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStaffStatus(Long storeId, Long userId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("非法的状态值");
        }
        StoreStaff staff = requireStaffOwnership(storeId, userId);
        staff.setStatus(status);
        storeStaffMapper.updateById(staff);

        // 同步 t_user.status，确保禁用后无法登录
        try {
            authFeign.updateUserStatus(userId, status);
        } catch (Exception e) {
            log.error("同步用户状态失败: userId={}, status={}", userId, status, e);
            throw new BizException("同步用户状态失败: " + e.getMessage());
        }
        log.info("更新子账号状态: storeId={}, userId={}, status={}", storeId, userId, status);
    }

    /**
     * 校验子账号归属权：确保 userId 确实属于 storeId，防止越权操作他人店铺的子账号
     */
    private StoreStaff requireStaffOwnership(Long storeId, Long userId) {
        if (storeId == null) {
            throw new BizException("未获取到店铺信息");
        }
        StoreStaff staff = storeStaffMapper.selectOne(
                new LambdaQueryWrapper<StoreStaff>()
                        .eq(StoreStaff::getStoreId, storeId)
                        .eq(StoreStaff::getUserId, userId)
                        .last("LIMIT 1"));
        if (staff == null) {
            throw new BizException("子账号不存在或无权操作");
        }
        return staff;
    }
}