package com.maket.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import cn.hutool.core.util.StrUtil;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.common.utils.UserContext;
import com.maket.user.entity.User;
import com.maket.user.entity.UserAddress;
import com.maket.user.entity.UserFavorite;
import cn.dev33.satoken.secure.BCrypt;
import com.maket.user.feign.ProductFeign;
import com.maket.user.mapper.UserAddressMapper;
import com.maket.user.mapper.UserFavoriteMapper;
import com.maket.user.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final UserAddressMapper addressMapper;
    private final UserFavoriteMapper favoriteMapper;
    private final ProductFeign productFeign;

    @Value("${maket.internal-token:maket-internal}")
    private String internalToken;

    /**
     * 根据ID获取用户
     */
    public User getUserById(Long userId) {
        return userMapper.selectById(userId);
    }

    /**
     * 获取当前登录用户信息
     */
    public User getCurrentUser() {
        Long userId = UserContext.requireUserId();
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        user.setPassword(null);
        return user;
    }

    /**
     * 更新当前用户信息（昵称、头像、性别、邮箱）
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateUserInfo(User user) {
        Long userId = UserContext.requireUserId();
        User existing = userMapper.selectById(userId);
        if (existing == null) {
            throw new BizException("用户不存在");
        }

        User update = new User();
        update.setId(userId);
        if (StrUtil.isNotBlank(user.getNickname())) {
            update.setNickname(user.getNickname());
        }
        if (StrUtil.isNotBlank(user.getAvatar())) {
            update.setAvatar(user.getAvatar());
        }
        if (user.getGender() != null) {
            update.setGender(user.getGender());
        }
        if (StrUtil.isNotBlank(user.getEmail())) {
            update.setEmail(user.getEmail());
        }
        int rows = userMapper.updateById(update);
        if (rows == 0) {
            throw new BizException("用户信息更新失败，请稍后重试");
        }
    }

    /**
     * 更新手机号
     */
    @Transactional(rollbackFor = Exception.class)
    public void updatePhone(String newPhone, String code) {
        Long userId = UserContext.requireUserId();
        if (StrUtil.isBlank(newPhone)) {
            throw new BizException("手机号不能为空");
        }
        // TODO: 校验短信验证码

        // 检查手机号是否已被占用
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>()
                        .eq(User::getPhone, newPhone)
                        .ne(User::getId, userId));
        if (count > 0) {
            throw new BizException("该手机号已被绑定");
        }

        User update = new User();
        update.setId(userId);
        update.setPhone(newPhone);
        int rows = userMapper.updateById(update);
        if (rows == 0) {
            throw new BizException("手机号更新失败，请稍后重试");
        }
    }

    /**
     * 修改密码
     */
    @Transactional(rollbackFor = Exception.class)
    public void updatePassword(String oldPassword, String newPassword) {
        Long userId = UserContext.requireUserId();
        if (StrUtil.isBlank(oldPassword)
                || StrUtil.isBlank(newPassword)) {
            throw new BizException("密码不能为空");
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        if (!BCrypt.checkpw(oldPassword, user.getPassword())) {
            throw new BizException("原密码错误");
        }

        User update = new User();
        update.setId(userId);
        update.setPassword(BCrypt.hashpw(newPassword));
        int rows = userMapper.updateById(update);
        if (rows == 0) {
            throw new BizException("密码修改失败，请稍后重试");
        }
    }

    // ==================== 地址管理 ====================

    /**
     * 获取用户所有收货地址
     */
    public List<UserAddress> getAddressList() {
        Long userId = UserContext.requireUserId();
        return addressMapper.selectList(
                new LambdaQueryWrapper<UserAddress>()
                        .eq(UserAddress::getUserId, userId)
                        .orderByDesc(UserAddress::getIsDefault)
                        .orderByDesc(UserAddress::getUpdateTime));
    }

    /**
     * 获取默认地址
     */
    public UserAddress getDefaultAddress() {
        Long userId = UserContext.requireUserId();
        return addressMapper.selectOne(
                new LambdaQueryWrapper<UserAddress>()
                        .eq(UserAddress::getUserId, userId)
                        .eq(UserAddress::getIsDefault, 1));
    }

    /**
     * 添加收货地址
     */
    @Transactional(rollbackFor = Exception.class)
    public void addAddress(UserAddress address) {
        Long userId = UserContext.requireUserId();
        address.setUserId(userId);
        // 如果设为默认地址，取消其他默认
        if (Integer.valueOf(1).equals(address.getIsDefault())) {
            clearDefaultAddress(userId);
        }
        int rows = addressMapper.insert(address);
        if (rows == 0) {
            throw new BizException("地址添加失败，请稍后重试");
        }
    }

    /**
     * 更新收货地址
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateAddress(UserAddress address) {
        Long userId = UserContext.requireUserId();
        // 验证归属
        UserAddress existing = addressMapper.selectById(address.getId());
        if (existing == null || !existing.getUserId().equals(userId)) {
            throw new BizException("地址不存在");
        }
        if (Integer.valueOf(1).equals(address.getIsDefault())) {
            clearDefaultAddress(userId);
        }
        int rows = addressMapper.updateById(address);
        if (rows == 0) {
            throw new BizException("地址更新失败，请稍后重试");
        }
    }

    /**
     * 删除收货地址
     */
    public void deleteAddress(Long id) {
        Long userId = UserContext.requireUserId();
        UserAddress existing = addressMapper.selectById(id);
        if (existing == null || !existing.getUserId().equals(userId)) {
            throw new BizException("地址不存在");
        }
        int rows = addressMapper.deleteById(id);
        if (rows == 0) {
            throw new BizException("地址删除失败，请稍后重试");
        }
    }

    private void clearDefaultAddress(Long userId) {
        addressMapper.update(null,
                new LambdaUpdateWrapper<UserAddress>()
                        .eq(UserAddress::getUserId, userId)
                        .set(UserAddress::getIsDefault, 0));
    }

    // ==================== 收藏管理 ====================

    /**
     * 收藏/取消收藏
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleFavorite(Long productId, Integer type, String productName, String productImage, java.math.BigDecimal productPrice) {
        Long userId = UserContext.requireUserId();

        // 查当前是否已收藏（selectOne 自动带 deleted = 0）
        UserFavorite existing = favoriteMapper.selectOne(
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(UserFavorite::getProductId, productId)
                        .eq(UserFavorite::getType, type));
        if (existing != null) {
            // 已收藏 → 物理删除（避免软删除后再次收藏撞唯一索引）
            favoriteMapper.physicalDelete(userId, productId, type);
            return false;
        }

        // 未收藏 → 先物理清除可能存在的旧软删除记录，再插入
        favoriteMapper.physicalDelete(userId, productId, type);
        UserFavorite favorite = new UserFavorite();
        favorite.setUserId(userId);
        favorite.setProductId(productId);
        favorite.setType(type);
        favorite.setProductName(productName);
        favorite.setProductImage(productImage);
        favorite.setProductPrice(productPrice);
        int rows = favoriteMapper.insert(favorite);
        if (rows == 0) {
            throw new BizException("收藏操作失败，请稍后重试");
        }
        return true;
    }

    /**
     * 获取收藏列表
     */
    public PageResult<UserFavorite> getFavoriteList(int page, int size, Integer type) {
        Long userId = UserContext.requireUserId();
        Page<UserFavorite> pageObj = new Page<>(page, size);
        Page<UserFavorite> result = favoriteMapper.selectPage(pageObj,
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(type != null, UserFavorite::getType, type)
                        .orderByDesc(UserFavorite::getCreateTime));

        // 补充旧收藏中缺失的商品快照信息
        List<UserFavorite> records = result.getRecords();
        List<UserFavorite> needEnrich = records.stream()
                .filter(f -> f.getType() != null && f.getType() == 0)
                .filter(f -> f.getProductId() != null)
                .filter(f -> f.getProductName() == null || f.getProductImage() == null || f.getProductPrice() == null)
                .collect(Collectors.toList());

        for (UserFavorite favorite : needEnrich) {
            try {
                R<Map<String, Object>> res = productFeign.getProductDetail(favorite.getProductId());
                if (res != null && res.getData() != null) {
                    Map<String, Object> product = res.getData();
                    if (favorite.getProductName() == null) {
                        Object name = product.get("name");
                        favorite.setProductName(name != null ? name.toString() : null);
                    }
                    if (favorite.getProductImage() == null) {
                        Object mainImage = product.get("mainImage");
                        favorite.setProductImage(mainImage != null ? mainImage.toString() : null);
                    }
                    if (favorite.getProductPrice() == null) {
                        Object price = product.get("price");
                        if (price instanceof Number) {
                            favorite.setProductPrice(BigDecimal.valueOf(((Number) price).doubleValue()));
                        } else if (price != null) {
                            favorite.setProductPrice(new BigDecimal(price.toString()));
                        }
                    }
                    // 持久化，下次不再补齐
                    favoriteMapper.updateById(favorite);
                }
            } catch (Exception e) {
                log.warn("补齐收藏商品信息失败, productId={}", favorite.getProductId(), e);
            }
        }

        return PageResult.of(result);
    }

    /**
     * 检查是否已收藏
     */
    public boolean isFavorite(Long productId) {
        Long userId = UserContext.getUserId();
        if (userId == null) return false;
        Long count = favoriteMapper.selectCount(
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(UserFavorite::getProductId, productId));
        return count > 0;
    }

    // ==================== Admin管理 ====================

    /**
     * 管理端：用户列表（分页搜索）
     */
    public PageResult<User> getUserList(int page, int size, String keyword) {
        Page<User> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or().like(User::getNickname, keyword)
                    .or().like(User::getPhone, keyword)
                    .or().like(User::getEmail, keyword));
        }
        wrapper.orderByDesc(User::getCreateTime);
        Page<User> result = userMapper.selectPage(pageObj, wrapper);
        // 脱敏：移除密码
        result.getRecords().forEach(u -> u.setPassword(null));
        return PageResult.of(result);
    }

    /**
     * 管理端：创建用户
     */
    @Transactional(rollbackFor = Exception.class)
    public void adminCreateUser(User user) {
        if (StrUtil.isBlank(user.getUsername()) || StrUtil.isBlank(user.getPassword())) {
            throw new BizException("用户名和密码不能为空");
        }
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, user.getUsername()));
        if (count > 0) {
            throw new BizException("用户名已存在");
        }
        user.setPassword(BCrypt.hashpw(user.getPassword()));
        userMapper.insert(user);
    }

    /**
     * 管理端：更新用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void adminUpdateUser(Long id, User user) {
        User existing = userMapper.selectById(id);
        if (existing == null) {
            throw new BizException("用户不存在");
        }
        user.setId(id);
        // 如果更新密码，进行加密
        if (StrUtil.isNotBlank(user.getPassword())) {
            user.setPassword(BCrypt.hashpw(user.getPassword()));
        } else {
            user.setPassword(null); // 不更新密码
        }
        userMapper.updateById(user);
    }

    /**
     * 管理端：更新用户状态
     */
    public void updateUserStatus(Long id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    /**
     * 管理端：执行用户处罚
     */
    public void applyPenalty(Long id, Integer commentBanned, Integer orderBanned, BigDecimal purchaseLimit) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        if (commentBanned != null) {
            user.setCommentBanned(commentBanned);
        }
        if (orderBanned != null) {
            user.setOrderBanned(orderBanned);
        }
        if (purchaseLimit != null) {
            user.setPurchaseLimit(purchaseLimit);
        }
        userMapper.updateById(user);
        log.info("执行用户处罚: userId={}, commentBanned={}, orderBanned={}, purchaseLimit={}",
                id, commentBanned, orderBanned, purchaseLimit);
    }

    public BigDecimal getMyBalance() {
        Long userId = UserContext.requireUserId();
        BigDecimal balance = userMapper.selectBalance(userId);
        return balance == null ? BigDecimal.ZERO : balance;
    }

    /**
     * 余额变更。入账和扣款都要求服务间令牌，同一 bizNo 只生效一次。
     */
    @Transactional(rollbackFor = Exception.class)
    public void changeBalance(Long userId, BigDecimal amount, int direction, String bizNo, String remark) {
        assertInternal();
        if (userId == null || amount == null || amount.signum() <= 0) {
            throw new BizException("余额变更参数不正确");
        }
        if (bizNo == null || bizNo.isBlank() || (direction != 1 && direction != 2)) {
            throw new BizException("余额变更参数不正确");
        }
        try {
            userMapper.insertBalanceLog(userId, amount, direction, bizNo, remark);
        } catch (DuplicateKeyException e) {
            log.info("余额流水已存在, bizNo={}", bizNo);
            return;
        }
        int rows = direction == 2
                ? userMapper.deductBalance(userId, amount)
                : userMapper.creditBalance(userId, amount);
        if (rows <= 0) {
            throw new BizException(direction == 2 ? "余额不足" : "余额入账失败");
        }
    }

    public void disableAccount(Long userId) {
        assertInternal();
        Long caller = UserContext.getUserId();
        if (caller != null && !caller.equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        updateUserStatus(userId, 0);
    }

    private void assertInternal() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes == null ? null : attributes.getRequest();
        String token = request == null ? null : request.getHeader("X-Internal-Token");
        if (token == null || !token.equals(internalToken)) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }
}
