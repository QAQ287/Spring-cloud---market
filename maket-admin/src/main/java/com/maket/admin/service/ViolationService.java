package com.maket.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.admin.entity.UserViolation;
import com.maket.admin.feign.StoreManageFeign;
import com.maket.admin.feign.UserManageFeign;
import com.maket.admin.mapper.UserViolationMapper;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 统一违规处罚服务（管理商家违规和用户违规）
 *
 * 商家违规通过 Feign 调用 maket-store 服务处理（跨数据库）
 * 用户违规直接操作 maket-admin 数据库
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ViolationService {

    private final StoreManageFeign storeManageFeign;
    private final UserViolationMapper userViolationMapper;
    private final UserManageFeign userManageFeign;

    // ==================== 商家违规管理（通过Feign） ====================

    /**
     * 分页查询商家违规列表（通过Feign调用maket-store服务）
     */
    public PageResult<Map<String, Object>> getStoreViolationList(int page, int size, String keyword) {
        try {
            R<PageResult<Map<String, Object>>> result = storeManageFeign.getStoreViolationList(page, size, keyword);
            if (result != null && result.getData() != null) {
                return result.getData();
            }
        } catch (Exception e) {
            log.error("获取商家违规列表失败: {}", e.getMessage());
        }
        return PageResult.empty();
    }

    /**
     * 创建商家违规记录（通过Feign）
     */
    public void createStoreViolation(Map<String, Object> params) {
        try {
            storeManageFeign.addStoreViolation(params);
            log.info("创建商家违规记录: storeId={}", params.get("storeId"));
        } catch (Exception e) {
            log.error("创建商家违规记录失败: {}", e.getMessage());
            throw new RuntimeException("创建商家违规记录失败: " + e.getMessage());
        }
    }

    /**
     * 处理商家违规（通过Feign）
     */
    public void handleStoreViolation(Long id, String penalty, String handler, Integer duration) {
        try {
            storeManageFeign.handleStoreViolation(id, penalty, handler);
            log.info("处理商家违规: id={}, penalty={}, handler={}, duration={}", id, penalty, handler, duration);
        } catch (Exception e) {
            log.error("处理商家违规失败: {}", e.getMessage());
            throw new RuntimeException("处理商家违规失败: " + e.getMessage());
        }
    }

    /**
     * 撤销商家违规（通过Feign）
     */
    public void revokeStoreViolation(Long id, String handler) {
        try {
            storeManageFeign.revokeStoreViolation(id, handler);
            log.info("撤销商家违规: id={}, handler={}", id, handler);
        } catch (Exception e) {
            log.error("撤销商家违规失败: {}", e.getMessage());
            throw new RuntimeException("撤销商家违规失败: " + e.getMessage());
        }
    }

    // ==================== 用户违规管理（直接操作本模块数据库） ====================

    /**
     * 分页查询用户违规列表
     */
    public PageResult<UserViolation> getUserViolationList(int page, int size, String keyword) {
        Page<UserViolation> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<UserViolation> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like(UserViolation::getUsername, keyword)
                    .or().like(UserViolation::getDescription, keyword)
                    .or().eq(UserViolation::getUserId, keyword));
        }
        wrapper.orderByDesc(UserViolation::getCreateTime);
        Page<UserViolation> result = userViolationMapper.selectPage(pageObj, wrapper);
        return PageResult.of(result);
    }

    /**
     * 创建用户违规记录
     */
    @Transactional
    public void createUserViolation(UserViolation violation) {
        violation.setStatus(0);
        userViolationMapper.insert(violation);
        log.info("创建用户违规记录: userId={}, type={}", violation.getUserId(), violation.getViolationType());
    }

    /**
     * 处理用户违规（根据penaltyAction通过Feign调用maket-user服务执行对应处罚）
     */
    @Transactional
    public void handleUserViolation(Long id, Integer penaltyAction, String penalty, String handler, Integer duration) {
        UserViolation violation = userViolationMapper.selectById(id);
        if (violation == null) {
            log.warn("用户违规记录不存在: id={}", id);
            return;
        }

        // 更新违规记录状态
        violation.setStatus(1);
        violation.setPenalty(penalty);
        violation.setPenaltyAction(penaltyAction);
        violation.setHandler(handler);
        violation.setHandleTime(LocalDateTime.now());
        if (duration != null && duration > 0) {
            violation.setPenaltyDuration(duration);
            violation.setPenaltyEndTime(LocalDateTime.now().plusDays(duration));
        }
        userViolationMapper.updateById(violation);

        // 根据处罚动作通过Feign调用maket-user服务执行处罚
        Long userId = violation.getUserId();
        try {
            switch (penaltyAction) {
                case 0:
                    log.info("用户违规处理-警告: userId={}", userId);
                    break;
                case 1:
                    userManageFeign.applyPenalty(userId, 1, null, null);
                    log.info("用户违规处理-禁止评论: userId={}", userId);
                    break;
                case 2:
                    userManageFeign.applyPenalty(userId, null, 1, null);
                    log.info("用户违规处理-限制下单: userId={}", userId);
                    break;
                case 3:
                    BigDecimal purchaseLimit = parsePurchaseLimit(penalty);
                    userManageFeign.applyPenalty(userId, null, null, purchaseLimit);
                    log.info("用户违规处理-限制购买金额: userId={}, limit={}", userId, purchaseLimit);
                    break;
                case 4:
                    userManageFeign.updateUserStatus(userId, 0);
                    log.info("用户违规处理-临时冻结: userId={}", userId);
                    break;
                case 5:
                    userManageFeign.updateUserStatus(userId, 0);
                    log.info("用户违规处理-永久禁用: userId={}", userId);
                    break;
                default:
                    log.warn("未知的处罚动作类型: penaltyAction={}", penaltyAction);
                    break;
            }
        } catch (Exception e) {
            log.error("执行用户处罚失败: userId={}, penaltyAction={}, error={}", userId, penaltyAction, e.getMessage());
        }

        log.info("处理用户违规: id={}, penaltyAction={}, handler={}", id, penaltyAction, handler);
    }

    /**
     * 撤销用户违规（恢复用户权限）
     */
    @Transactional
    public void revokeUserViolation(Long id, String handler) {
        UserViolation violation = userViolationMapper.selectById(id);
        if (violation == null) {
            log.warn("用户违规记录不存在: id={}", id);
            return;
        }

        violation.setStatus(3);
        violation.setHandler(handler);
        violation.setHandleTime(LocalDateTime.now());
        userViolationMapper.updateById(violation);

        // 通过Feign恢复用户权限
        Long userId = violation.getUserId();
        try {
            userManageFeign.applyPenalty(userId, 0, 0, null);
            userManageFeign.updateUserStatus(userId, 1);
            log.info("撤销用户违规并恢复权限: userId={}, id={}", userId, id);
        } catch (Exception e) {
            log.error("恢复用户权限失败: userId={}, error={}", userId, e.getMessage());
        }
    }

    private BigDecimal parsePurchaseLimit(String penalty) {
        if (penalty == null || penalty.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            String numericPart = penalty.replaceAll("[^\\d.]", "");
            if (!numericPart.isEmpty()) {
                return new BigDecimal(numericPart);
            }
        } catch (NumberFormatException e) {
            log.warn("无法解析购买限额: penalty={}", penalty);
        }
        return BigDecimal.ZERO;
    }
}
