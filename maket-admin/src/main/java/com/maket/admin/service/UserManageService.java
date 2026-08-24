package com.maket.admin.service;

import com.maket.admin.feign.UserManageFeign;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 用户管理服务（通过Feign代理调用maket-user服务的管理端点）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserManageService {

    private final UserManageFeign userManageFeign;

    /**
     * 分页获取用户列表
     */
    public PageResult<Map<String, Object>> getUserList(int page, int size, String keyword) {
        try {
            R<PageResult<Map<String, Object>>> result = userManageFeign.getUserList(page, size, keyword);
            if (result != null && result.isSuccess() && result.getData() != null) {
                return result.getData();
            }
        } catch (Exception e) {
            log.error("获取用户列表失败: {}", e.getMessage());
        }
        return new PageResult<>();
    }

    /**
     * 创建用户
     */
    public void createUser(Map<String, Object> user) {
        try {
            R<Void> result = userManageFeign.createUser(user);
            if (result != null && !result.isSuccess()) {
                log.warn("创建用户失败: {}", result.getMsg());
            }
        } catch (Exception e) {
            log.error("创建用户失败: {}", e.getMessage());
        }
    }

    /**
     * 更新用户信息
     */
    public void updateUser(Long id, Map<String, Object> user) {
        try {
            R<Void> result = userManageFeign.updateUser(id, user);
            if (result != null && !result.isSuccess()) {
                log.warn("更新用户失败: id={}, msg={}", id, result.getMsg());
            }
        } catch (Exception e) {
            log.error("更新用户失败: id={}, error={}", id, e.getMessage());
        }
    }

    /**
     * 更新用户状态（0=禁用, 1=启用）
     */
    public void updateUserStatus(Long id, Integer status) {
        try {
            R<Void> result = userManageFeign.updateUserStatus(id, status);
            if (result != null && !result.isSuccess()) {
                log.warn("更新用户状态失败: id={}, msg={}", id, result.getMsg());
            }
        } catch (Exception e) {
            log.error("更新用户状态失败: id={}, error={}", id, e.getMessage());
        }
    }

    /**
     * 应用用户处罚（评论禁止/下单禁止/购买限额）
     */
    public void applyPenalty(Long id, Integer commentBanned, Integer orderBanned, BigDecimal purchaseLimit) {
        try {
            R<Void> result = userManageFeign.applyPenalty(id, commentBanned, orderBanned, purchaseLimit);
            if (result != null && !result.isSuccess()) {
                log.warn("应用用户处罚失败: id={}, msg={}", id, result.getMsg());
            }
        } catch (Exception e) {
            log.error("应用用户处罚失败: id={}, error={}", id, e.getMessage());
        }
    }
}
