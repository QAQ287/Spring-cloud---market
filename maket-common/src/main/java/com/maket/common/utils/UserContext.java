package com.maket.common.utils;

import cn.dev33.satoken.stp.StpUtil;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 用户上下文工具 - 获取当前登录用户信息
 */
public class UserContext {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_USER_ROLE = "X-User-Role";
    private static final String HEADER_USER_TYPE = "X-User-Type";
    private static final String HEADER_STORE_ID = "X-Store-Id";

    /**
     * 获取当前请求
     */
    private static HttpServletRequest getRequest() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attributes != null ? attributes.getRequest() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 从请求头获取用户ID
     */
    private static Long getUserIdFromHeader() {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return null;
        }
        String userId = request.getHeader(HEADER_USER_ID);
        if (userId == null || userId.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(userId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 获取当前登录用户ID
     */
    public static Long getUserId() {
        Long userId = getUserIdFromHeader();
        if (userId != null) {
            return userId;
        }
        try {
            return StpUtil.getLoginIdAsLong();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取当前登录用户ID（必须登录）
     */
    public static Long requireUserId() {
        Long userId = getUserIdFromHeader();
        if (userId != null) {
            return userId;
        }
        return StpUtil.getLoginIdAsLong();
    }

    /**
     * 是否已登录
     */
    public static boolean isLogin() {
        return getUserIdFromHeader() != null || StpUtil.isLogin();
    }

    /**
     * 判断当前用户是否为管理员。优先看网关下发的用户类型，业务服务的 Sa-Token 会话不共享。
     */
    public static boolean isAdmin() {
        if ("2".equals(header(HEADER_USER_TYPE)) || "admin".equals(header(HEADER_USER_ROLE))) {
            return true;
        }
        try {
            return StpUtil.hasRole("admin");
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断当前用户是否为商家。
     */
    public static boolean isMerchant() {
        if ("1".equals(header(HEADER_USER_TYPE)) || "merchant".equals(header(HEADER_USER_ROLE))) {
            return true;
        }
        try {
            return StpUtil.hasRole("merchant");
        } catch (Exception e) {
            return false;
        }
    }

    public static void requireAdmin() {
        if (!isAdmin()) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    public static void requireMerchantOrAdmin() {
        if (!isAdmin() && !isMerchant()) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    private static String header(String name) {
        HttpServletRequest request = getRequest();
        if (request == null) {
            return null;
        }
        String value = request.getHeader(name);
        return value == null || value.isEmpty() ? null : value;
    }

    /**
     * 获取当前商家店铺ID
     */
    public static Long getStoreId() {
        HttpServletRequest request = getRequest();
        if (request != null) {
            String storeId = request.getHeader(HEADER_STORE_ID);
            if (storeId != null && !storeId.isEmpty()) {
                try {
                    return Long.parseLong(storeId);
                } catch (NumberFormatException e) {
                    // ignore
                }
            }
        }
        try {
            Object storeId = StpUtil.getSession().get(HEADER_STORE_ID);
            return storeId != null ? Long.parseLong(storeId.toString()) : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取当前商家店铺ID（必须存在，否则抛异常）
     */
    public static Long requireStoreId() {
        Long storeId = getStoreId();
        if (storeId == null) {
            throw new com.maket.common.exception.BizException(
                com.maket.common.exception.ErrorCode.UNAUTHORIZED.getCode(), "未获取到店铺信息，请先登录商家账号");
        }
        return storeId;
    }

    /**
     * 获取当前登录用户名
     */
    public static String getUsername() {
        try {
            return StpUtil.getSession().getString("username");
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取当前登录用户角色
     */
    public static String getUserRole() {
        String role = header(HEADER_USER_ROLE);
        if (role != null) {
            return role;
        }
        try {
            return StpUtil.getSession().getString("role");
        } catch (Exception e) {
            return null;
        }
    }
}
