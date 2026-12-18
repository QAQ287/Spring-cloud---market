package com.maket.auth.service;

import cn.dev33.satoken.secure.BCrypt;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.LineCaptcha;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.auth.dto.LoginDTO;
import com.maket.auth.dto.RegisterDTO;
import com.maket.auth.dto.ResetPasswordDTO;
import com.maket.auth.entity.User;
import com.maket.auth.feign.AdminRbacFeign;
import com.maket.auth.feign.StoreFeign;
import com.maket.auth.feign.UserFeign;
import com.maket.auth.mapper.UserMapper;
import com.maket.auth.vo.LoginVO;
import com.maket.common.constant.RedisKeyConst;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.common.result.R;
import com.maket.common.utils.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final RedisUtil redisUtil;
    private final StoreFeign storeFeign;
    private final AdminRbacFeign adminRbacFeign;
    private final UserFeign userFeign;

    /**
     * 用户登录
     */
    public LoginVO login(LoginDTO dto) {
        // 查询用户
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        // 校验状态
        if (user.getStatus() == 0) {
            throw new BizException(ErrorCode.USER_DISABLED);
        }
        // 校验密码
        if (!BCrypt.checkpw(dto.getPassword(), user.getPassword())) {
            throw new BizException(ErrorCode.USER_PASSWORD_ERROR);
        }
        // 登录
        StpUtil.login(user.getId());
        // 设置权限
        setUserPermission(user);
        // 绑定当前店铺ID到session，供商家端各服务使用
        bindCurrentStoreId(user);
        // 更新登录信息
        user.setLastLoginTime(LocalDateTime.now());
        int rows = userMapper.updateById(user);
        if (rows == 0) {
            throw new BizException("登录状态更新失败");
        }
        // 构建返回
        LoginVO vo = BeanUtil.copyProperties(user, LoginVO.class);
        vo.setToken(StpUtil.getTokenValue());
        return vo;
    }

    /**
     * 用户注册
     */
    public void register(RegisterDTO dto) {
        // 校验密码
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BizException("两次密码输入不一致");
        }
        // 校验图形验证码
        String cacheCode = redisUtil.get(RedisKeyConst.CAPTCHA + dto.getCaptchaKey());
        if (StrUtil.isBlank(cacheCode)) {
            throw new BizException("验证码已过期，请重新获取");
        }
        if (!cacheCode.equalsIgnoreCase(dto.getCaptchaCode())) {
            throw new BizException("验证码错误");
        }
        // 校验用户名唯一
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (count > 0) {
            throw new BizException(ErrorCode.USER_ALREADY_EXISTS);
        }
        // 注册用户
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(BCrypt.hashpw(dto.getPassword()));
        user.setNickname(StrUtil.isNotBlank(dto.getNickname()) ? dto.getNickname() : dto.getUsername());
        // 如果传了手机号，同时存入 phone 列
        if (StrUtil.isNotBlank(dto.getPhone())) {
            user.setPhone(dto.getPhone());
        }
        user.setStatus(1);
        user.setUserType(0);
        user.setLevel(1);
        user.setPoints(0);
        user.setGender(0);
        int rows = userMapper.insert(user);
        if (rows == 0) {
            throw new BizException("注册失败，请稍后重试");
        }
        // 注册成功，删除验证码
        redisUtil.delete(RedisKeyConst.CAPTCHA + dto.getCaptchaKey());
    }

    /**
     * 生成图形验证码（4位）
     */
    public Map<String, String> generateCaptcha() {
        // 生成验证码图片（4位字符）
        LineCaptcha captcha = CaptchaUtil.createLineCaptcha(120, 40, 4, 30);
        String code = captcha.getCode();
        // 生成唯一 key
        String key = IdUtil.fastSimpleUUID();
        // 存入 Redis，5分钟有效
        redisUtil.set(RedisKeyConst.CAPTCHA + key, code, 5, TimeUnit.MINUTES);
        // 返回 key 和 base64 图片
        Map<String, String> result = new HashMap<>();
        result.put("key", key);
        result.put("image", captcha.getImageBase64Data());
        return result;
    }

    /**
     * 手机号+验证码登录
     */
    public LoginVO loginBySms(String phone, String smsCode) {
        // 校验验证码
        String cacheCode = redisUtil.get(RedisKeyConst.SMS_CODE + phone);
        if (StrUtil.isBlank(cacheCode) || !cacheCode.equals(smsCode)) {
            throw new BizException(ErrorCode.SMS_CODE_ERROR);
        }
        // 查询用户
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getStatus() == 0) {
            throw new BizException(ErrorCode.USER_DISABLED);
        }
        // 登录
        StpUtil.login(user.getId());
        setUserPermission(user);
        // 绑定当前店铺ID到session
        bindCurrentStoreId(user);
        // 更新登录时间
        user.setLastLoginTime(LocalDateTime.now());
        int rows = userMapper.updateById(user);
        if (rows == 0) {
            throw new BizException("登录状态更新失败");
        }
        // 返回
        LoginVO vo = BeanUtil.copyProperties(user, LoginVO.class);
        vo.setToken(StpUtil.getTokenValue());
        // 删除验证码
        redisUtil.delete(RedisKeyConst.SMS_CODE + phone);
        return vo;
    }

    /**
     * 发送短信验证码
     */
    public void sendSmsCode(String phone) {
        // 限流：60秒内只能发送一次
        String rateLimitKey = RedisKeyConst.SMS_CODE + "limit:" + phone;
        if (Boolean.TRUE.equals(redisUtil.hasKey(rateLimitKey))) {
            throw new BizException("验证码发送过于频繁，请60秒后再试");
        }
        // 生成6位验证码
        String code = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));
        // 存入Redis，5分钟有效
        redisUtil.set(RedisKeyConst.SMS_CODE + phone, code, 5, TimeUnit.MINUTES);
        // 设置发送频率限制
        redisUtil.set(rateLimitKey, "1", 60, TimeUnit.SECONDS);
        // 开发环境：验证码输出到控制台，生产环境需接入短信服务商
        log.info("【验证码】phone={}, code={}", phone, code);
    }

    /**
     * 退出登录
     */
    public void logout() {
        StpUtil.logout();
    }

    public void logoutAll() {
        long userId = StpUtil.getLoginIdAsLong();
        StpUtil.kickout(userId);
    }

    public void cancelAccount() {
        long userId = StpUtil.getLoginIdAsLong();
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        user.setStatus(0);
        userMapper.updateById(user);
        try {
            R<Void> disabled = userFeign.disable(userId);
            if (disabled == null || !disabled.isSuccess()) {
                log.warn("同步注销用户资料失败, userId={}, msg={}", userId, disabled == null ? null : disabled.getMsg());
            }
        } catch (Exception e) {
            log.warn("同步注销用户资料异常, userId={}", userId, e);
        }
        StpUtil.kickout(userId);
    }

    /**
     * 获取总用户数
     */
    public Long getTotalUsers() {
        return userMapper.selectCount(null);
    }

    /**
     * 获取今日新增用户数
     */
    public Long getTodayNewUsers() {
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        return userMapper.selectCount(
                new LambdaQueryWrapper<User>().ge(User::getCreateTime, todayStart));
    }

    /**
     * 为用户追加商家角色（审核通过后调用）
     */
    public void addMerchantRole(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        // 已经是商家或管理员的跳过
        if (user.getUserType() != null && user.getUserType() >= 1) {
            log.info("用户已是商家/管理员, userId={}, userType={}", userId, user.getUserType());
            return;
        }
        user.setUserType(1); // ROLE_MERCHANT
        userMapper.updateById(user);
        log.info("用户角色升级为商家: userId={}", userId);
    }

    /**
     * 获取性别分布
     */
    public List<Map<String, Object>> getGenderDistribution() {
        return userMapper.getGenderDistribution();
    }

    /**
     * 获取等级分布
     */
    public List<Map<String, Object>> getLevelDistribution() {
        return userMapper.getLevelDistribution();
    }

    /**
     * 近N天每日新增用户趋势（供运营大盘使用，含补零）
     */
    public Map<String, Object> getDailyNewUserTrend(int days) {
        java.time.LocalDateTime endTime = java.time.LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        java.time.LocalDateTime startTime = endTime.minusDays(days - 1).withHour(0).withMinute(0).withSecond(0);
        List<Map<String, Object>> rows = userMapper.dailyNewUsers(startTime, endTime);
        java.util.Map<String, Map<String, Object>> dateMap = new java.util.LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            dateMap.put(String.valueOf(r.get("date")), r);
        }
        List<String> dates = new java.util.ArrayList<>();
        List<Long> counts = new java.util.ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            java.time.LocalDate d = java.time.LocalDate.now().minusDays(i);
            String key = d.toString();
            dates.add(d.getMonthValue() + "/" + d.getDayOfMonth());
            Map<String, Object> r = dateMap.get(key);
            counts.add(r != null ? ((Number) r.get("count")).longValue() : 0L);
        }
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("dates", dates);
        result.put("counts", counts);
        return result;
    }

    /**
     * 获取用户列表（供画像同步）
     */
    public List<Map<String, Object>> getUserList(int page, int size) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<User> pageObj =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<User> result =
                userMapper.selectPage(pageObj, new LambdaQueryWrapper<User>()
                        .orderByDesc(User::getCreateTime));
        return result.getRecords().stream().map(u -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", u.getId());
            map.put("nickname", u.getNickname());
            map.put("phone", u.getPhone());
            map.put("gender", u.getGender());
            map.put("level", u.getLevel());
            map.put("points", u.getPoints());
            return map;
        }).collect(java.util.stream.Collectors.toList());
    }

    // ==================== 商家子账号管理（被 maket-store 通过 Feign 调用） ====================

    /**
     * 创建商家子账号用户
     *
     * 与运营端员工不同，商家子账号由店主直接创建并设定初始密码，状态为"正常"，
     * userType=1（商家），登录后由 store 服务通过 t_store_staff 关联其归属店铺。
     *
     * @return 新创建的用户ID
     */
    public Long createMerchantStaff(Map<String, Object> params) {
        String nickname = (String) params.get("nickname");
        String phone = (String) params.get("phone");
        String password = (String) params.get("password");
        if (StrUtil.isBlank(phone) || StrUtil.isBlank(password)) {
            throw new BizException("手机号和密码不能为空");
        }

        // 校验手机号/用户名是否已存在
        User existing = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
        if (existing != null) {
            throw new BizException("该手机号已注册");
        }

        User user = new User();
        user.setUsername(phone);                 // 手机号作为登录账号
        user.setPhone(phone);
        user.setNickname(StrUtil.isNotBlank(nickname) ? nickname : phone);
        user.setPassword(BCrypt.hashpw(password));
        user.setUserType(1);                     // 商家
        user.setStatus(1);                      // 正常
        user.setLevel(1);
        user.setPoints(0);
        user.setGender(0);
        userMapper.insert(user);
        log.info("创建商家子账号成功: userId={}, phone={}", user.getId(), phone);
        return user.getId();
    }

    /**
     * 更新商家子账号用户信息（昵称、密码）
     *
     * @param userId 子账号用户ID
     */
    public void updateMerchantStaff(Long userId, Map<String, Object> params) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        String nickname = (String) params.get("nickname");
        String password = (String) params.get("password");
        if (StrUtil.isNotBlank(nickname)) {
            user.setNickname(nickname);
        }
        if (StrUtil.isNotBlank(password)) {
            user.setPassword(BCrypt.hashpw(password));
        }
        userMapper.updateById(user);
        log.info("更新商家子账号: userId={}", userId);
    }

    /**
     * 批量查询用户基础信息（昵称、手机号、状态、创建时间）
     * 供 maket-store 拼装子账号列表使用。
     */
    public Map<Long, Map<String, Object>> batchGetUserInfo(java.util.List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return java.util.Collections.emptyMap();
        }
        List<User> users = userMapper.selectList(
                new LambdaQueryWrapper<User>().in(User::getId, userIds));
        Map<Long, Map<String, Object>> result = new HashMap<>();
        for (User u : users) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("nickname", u.getNickname());
            m.put("phone", u.getPhone());
            m.put("status", u.getStatus());
            m.put("createTime", u.getCreateTime() != null ? u.getCreateTime().toString() : null);
            result.put(u.getId(), m);
        }
        return result;
    }

    // ==================== 员工管理 ====================

    /**
     * 创建员工账号（超级管理员操作）
     * 状态为"待激活"，生成一次性Token（24h有效期）
     */
    public Map<String, Object> createStaff(Map<String, Object> params) {
        String name = (String) params.get("name");
        String phone = (String) params.get("phone");
        String roleKey = (String) params.get("roleKey");
        Object roleIdObj = params.get("roleId");

        // 校验手机号是否已注册
        User existing = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
        if (existing != null) {
            throw new BizException("该手机号已注册");
        }

        // 创建用户
        User user = new User();
        user.setUsername(phone);       // 手机号作为登录账号
        user.setPhone(phone);
        user.setNickname(name);
        user.setPassword("");          // 待激活，暂无密码
        user.setUserType(2);           // 管理员类型
        user.setStatus(2);             // 待激活
        user.setLevel(roleIdObj != null ? Integer.parseInt(roleIdObj.toString()) : 1);

        // 生成激活Token
        String token = cn.hutool.core.util.IdUtil.fastSimpleUUID();
        user.setActivationToken(token);
        user.setActivationExpireTime(LocalDateTime.now().plusHours(24));

        userMapper.insert(user);

        Map<String, Object> result = new HashMap<>();
        result.put("userId", user.getId());
        result.put("activationToken", token);
        result.put("activationUrl", "/activate?token=" + token + "&phone=" + phone);
        result.put("expireTime", user.getActivationExpireTime().toString());
        return result;
    }

    /**
     * 获取员工列表（userType=2 的管理员账户）
     */
    public com.maket.common.result.PageResult<Map<String, Object>> getStaffList(
            int page, int size, String keyword) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<User> pageObj =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(User::getUserType, 2);
                // 包含待激活(status=2)状态的员工，让运营能看到激活链接
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(User::getNickname, keyword)
                    .or().like(User::getPhone, keyword)
                    .or().like(User::getUsername, keyword));
        }
        wrapper.orderByDesc(User::getCreateTime);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<User> result =
                userMapper.selectPage(pageObj, wrapper);

        List<Map<String, Object>> records = result.getRecords().stream().map(u -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("name", u.getNickname());
            m.put("phone", u.getPhone());
            m.put("username", u.getUsername());
            m.put("status", u.getStatus());
            m.put("roleKey", u.getLevel() != null && u.getLevel() >= 3 ? "admin" : "operator");
            m.put("roleName", u.getLevel() != null && u.getLevel() >= 3 ? "超级管理员" : "运营人员");
            m.put("createTime", u.getCreateTime() != null ? u.getCreateTime().toString() : null);
            m.put("activationToken", u.getActivationToken());
            m.put("activationExpireTime", u.getActivationExpireTime() != null
                    ? u.getActivationExpireTime().toString() : null);
            return m;
        }).collect(java.util.stream.Collectors.toList());

        com.maket.common.result.PageResult<Map<String, Object>> pageResult =
                new com.maket.common.result.PageResult<>();
        pageResult.setRecords(records);
        pageResult.setTotal(result.getTotal());
        pageResult.setPages(result.getPages());
        pageResult.setCurrent(result.getCurrent());
        pageResult.setSize(result.getSize());
        return pageResult;
    }

    /**
     * 激活员工账号：验证Token + 手机号 → 设置密码 → 激活
     */
    public void activateStaff(String token, String phone, String password) {
        if (token == null || phone == null || password == null) {
            throw new BizException("参数不完整");
        }
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
        if (user == null) {
            throw new BizException("手机号不存在");
        }
        if (user.getStatus() != 2) {
            throw new BizException("账号已激活或状态异常");
        }
        if (user.getActivationToken() == null || !user.getActivationToken().equals(token)) {
            throw new BizException("激活链接无效");
        }
        if (user.getActivationExpireTime() == null
                || LocalDateTime.now().isAfter(user.getActivationExpireTime())) {
            throw new BizException("激活链接已过期，请联系管理员重新发送");
        }

        // 设置密码并激活
        user.setPassword(BCrypt.hashpw(password));
        user.setStatus(1);                       // 正常
        user.setActivationToken(null);           // 一次性Token用完即废
        user.setActivationExpireTime(null);
        userMapper.updateById(user);
    }

    /**
     * 禁用/启用员工
     */
    public void updateStaffStatus(Long userId, Integer status) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    /**
     * 重置激活Token（管理员操作，重新生成激活链接）
     */
    public Map<String, Object> resetActivation(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        String token = cn.hutool.core.util.IdUtil.fastSimpleUUID();
        user.setActivationToken(token);
        user.setActivationExpireTime(LocalDateTime.now().plusHours(24));
        user.setStatus(2); // 重置为待激活
        userMapper.updateById(user);

        Map<String, Object> result = new HashMap<>();
        result.put("activationToken", token);
        result.put("activationUrl", "/activate?token=" + token + "&phone=" + user.getPhone());
        result.put("expireTime", user.getActivationExpireTime().toString());
        return result;
    }

    /**
     * 绑定当前店铺ID到 SaToken session
     *
     * 说明：商家用户登录时，显式传 userId 查询其最新店铺ID，
     * 存入 session 的 X-Store-Id 字段，供网关下发到下游服务的 UserContext.getStoreId() 使用。
     *
     * 注意：各业务服务 Sa-Token 使用不同 Redis database，session 跨服务不共享，
     * 因此必须显式传 userId，不能依赖 store 服务从请求上下文读取登录态。
     */
    private void bindCurrentStoreId(User user) {
        if (user.getUserType() == null || user.getUserType() != 1) {
            return;
        }
        try {
            R<Long> res = storeFeign.getStoreIdByUserId(user.getId());
            if (res != null && res.getCode() == 200 && res.getData() != null) {
                StpUtil.getSession().set("X-Store-Id", res.getData());
                log.info("绑定店铺ID成功, userId={}, storeId={}", user.getId(), res.getData());
            } else {
                log.warn("绑定店铺ID失败, userId={}, res={}", user.getId(), res);
            }
        } catch (Exception e) {
            log.warn("绑定当前店铺ID异常, userId={}, err={}", user.getId(), e.getMessage());
        }
    }

    /**
     * 设置用户权限
     *
     * AAA 方案：基于 user_type 粗过滤 + RBAC 细粒度角色
     * - userType=0 普通用户：grantRole("user")
     * - userType=1 商家：     grantRole("merchant") + grantRole("user")
     * - userType=2 运营：     通过 Feign 查 t_sys_user_role 获取真实角色并 grantRole
     *                        Feign 失败时兜底 grantRole("admin")
     *
     * 同时保留 session.roleList 用于前端读取（兼容旧逻辑）。
     */
    private void setUserPermission(User user) {
        Integer userType = user.getUserType();
        if (userType == null) userType = 0;
        StpUtil.getSession().set("userType", userType);

        switch (userType) {
            case 2 -> {
                // 运营：通过 Feign 查询真实角色
                List<String> roleKeys = new java.util.ArrayList<>();
                try {
                    R<List<String>> res = adminRbacFeign.getRoleKeysByUserId(user.getId());
                    if (res != null && res.getCode() == 200 && res.getData() != null) {
                        roleKeys.addAll(res.getData());
                    }
                } catch (Exception e) {
                    log.warn("Feign 查询运营角色失败, userId={}, err={}", user.getId(), e.getMessage());
                }
                // 兜底：查询失败或未分配角色时，赋予 admin 角色
                if (roleKeys.isEmpty()) {
                    roleKeys.add("admin");
                }
                // 始终附加 user 角色作为基础权限
                if (!roleKeys.contains("user")) {
                    roleKeys.add("user");
                }
                // 注入 Sa-Token 角色体系（使 @SaCheckRole / StpUtil.hasRole 生效）
                // Sa-Token 1.38: getRoleList() 默认从 session 的 "roleList" key 取值
                StpUtil.getSession().set("role", roleKeys.get(0));
                StpUtil.getSession().set("roleList", roleKeys);
                log.info("运营用户角色注入完成, userId={}, roles={}", user.getId(), roleKeys);
            }
            case 1 -> {
                StpUtil.getSession().set("role", "merchant");
                StpUtil.getSession().set("roleList", List.of("merchant", "user"));
            }
            default -> {
                StpUtil.getSession().set("role", "user");
                StpUtil.getSession().set("roleList", List.of("user"));
            }
        }
    }

    /**
     * 重置密码
     */
    public void resetPassword(ResetPasswordDTO dto) {
        // 1. 校验两次密码一致
        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            throw new BizException("两次密码输入不一致");
        }

        // 2. 校验图形验证码
        String cacheCode = redisUtil.get(RedisKeyConst.CAPTCHA + dto.getCaptchaKey());
        if (StrUtil.isBlank(cacheCode)) {
            throw new BizException("验证码已过期，请重新获取");
        }
        if (!cacheCode.equalsIgnoreCase(dto.getCaptchaCode())) {
            throw new BizException("验证码错误");
        }

        // 3. 查询用户
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }

        // 4. 更新密码
        user.setPassword(BCrypt.hashpw(dto.getNewPassword()));
        int rows = userMapper.updateById(user);
        if (rows == 0) {
            throw new BizException("密码重置失败，请稍后重试");
        }

        // 5. 删除验证码
        redisUtil.delete(RedisKeyConst.CAPTCHA + dto.getCaptchaKey());

        // 6. 强制下线（可选：如果用户当前在线，踢出登录）
        if (StpUtil.isLogin(user.getId())) {
            StpUtil.kickout(user.getId());
        }
    }
}
