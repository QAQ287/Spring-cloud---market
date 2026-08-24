package com.maket.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.common.result.PageResult;
import com.maket.common.utils.RedisUtil;
import com.maket.user.entity.User;
import com.maket.user.entity.UserLevelConfig;
import com.maket.user.entity.UserPointsLog;
import com.maket.user.mapper.UserLevelConfigMapper;
import com.maket.user.mapper.UserMapper;
import com.maket.user.mapper.UserPointsLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.redisson.api.RLock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 积分服务
 */
@Service
public class PointsService {

    private static final Logger log = LoggerFactory.getLogger(PointsService.class);

    private final UserMapper userMapper;
    private final UserPointsLogMapper pointsLogMapper;
    private final UserLevelConfigMapper levelConfigMapper;
    private final RedisUtil redisUtil;

    public PointsService(UserMapper userMapper, UserPointsLogMapper pointsLogMapper,
                         UserLevelConfigMapper levelConfigMapper, RedisUtil redisUtil) {
        this.userMapper = userMapper;
        this.pointsLogMapper = pointsLogMapper;
        this.levelConfigMapper = levelConfigMapper;
        this.redisUtil = redisUtil;
    }

    private static final String POINTS_LOCK_KEY = "points:lock:user:%d";
    private static final String DAILY_SIGN_KEY = "points:sign:user:%d";

    /**
     * 用户签到获取积分
     */
    @Transactional
    public Integer signIn(Long userId) {
        String signKey = String.format(DAILY_SIGN_KEY, userId);

        // 检查今日是否已签到
        if (Boolean.TRUE.equals(redisUtil.hasKey(signKey))) {
            throw new BizException("您已经签到，请勿重复签到");
        }

        // 获取签到积分（可配置）
        int signPoints = 10;

        // 更新用户积分
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }

        int newPoints = user.getPoints() + signPoints;
        user.setPoints(newPoints);
        userMapper.updateById(user);

        // 记录积分日志
        UserPointsLog pointsLog = new UserPointsLog();
        pointsLog.setUserId(userId);
        pointsLog.setPoints(signPoints);
        pointsLog.setType(0); // 签到
        pointsLog.setDescription("每日签到获得积分");
        pointsLogMapper.insert(pointsLog);

        // 设置今日已签到标记（24小时）
        redisUtil.set(signKey, "1", 24, java.util.concurrent.TimeUnit.HOURS);

        // 检查是否需要升级
        checkLevelUp(user, newPoints);

        return signPoints;
    }

    /**
     * 消费积分
     */
    @Transactional
    public void consumePoints(Long userId, Integer points, String description) {
        // 使用 Redisson 分布式锁防止并发扣减（30s 固定租约）
        String lockKey = String.format(POINTS_LOCK_KEY, userId);
        RLock lock = redisUtil.tryGetLock(lockKey, 0, 30, java.util.concurrent.TimeUnit.SECONDS);

        if (lock == null) {
            throw new BizException("操作频繁，请稍后重试");
        }

        try {
            User user = userMapper.selectById(userId);
            if (user == null) {
                throw new BizException(ErrorCode.USER_NOT_FOUND);
            }

            if (user.getPoints() < points) {
                throw new BizException("积分不足");
            }

            int newPoints = user.getPoints() - points;
            user.setPoints(newPoints);
            userMapper.updateById(user);

            // 记录积分日志
            UserPointsLog pointsLog = new UserPointsLog();
            pointsLog.setUserId(userId);
            pointsLog.setPoints(-points);
            pointsLog.setType(3); // 消费
            pointsLog.setDescription(description);
            pointsLogMapper.insert(pointsLog);

            // 检查是否需要降级
            checkLevelDown(user, newPoints);
        } finally {
            redisUtil.unlock(lock);
        }
    }

    /**
     * 订单完成后奖励积分（购物金额的一定比例）
     */
    @Transactional
    public void rewardPointsForOrder(Long userId, Long orderId, java.math.BigDecimal orderAmount) {
        // 积分比例：1%（可配置）
        int points = orderAmount.multiply(new java.math.BigDecimal("0.01")).intValue();
        if (points <= 0) {
            points = 1; // 至少1积分
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }

        int newPoints = user.getPoints() + points;
        user.setPoints(newPoints);
        userMapper.updateById(user);

        // 记录积分日志
        UserPointsLog pointsLog = new UserPointsLog();
        pointsLog.setUserId(userId);
        pointsLog.setPoints(points);
        pointsLog.setType(1); // 购物奖励
        pointsLog.setDescription("购物奖励积分");
        pointsLog.setOrderId(orderId);
        pointsLogMapper.insert(pointsLog);

        // 检查是否需要升级
        checkLevelUp(user, newPoints);
    }

    /**
     * 退款扣除积分
     */
    @Transactional
    public void deductPointsForRefund(Long userId, Long orderId, int points) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }

        if (user.getPoints() >= points) {
            int newPoints = user.getPoints() - points;
            user.setPoints(newPoints);
            userMapper.updateById(user);

            // 记录积分日志
            UserPointsLog pointsLog = new UserPointsLog();
            pointsLog.setUserId(userId);
            pointsLog.setPoints(-points);
            pointsLog.setType(3); // 退款扣除
            pointsLog.setDescription("退款扣除积分");
            pointsLog.setOrderId(orderId);
            pointsLogMapper.insert(pointsLog);

            // 检查是否需要降级
            checkLevelDown(user, newPoints);
        }
    }

    /**
     * 活动奖励积分
     */
    @Transactional
    public void rewardPointsForActivity(Long userId, Integer points, String description) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }

        int newPoints = user.getPoints() + points;
        user.setPoints(newPoints);
        userMapper.updateById(user);

        // 记录积分日志
        UserPointsLog pointsLog = new UserPointsLog();
        pointsLog.setUserId(userId);
        pointsLog.setPoints(points);
        pointsLog.setType(2); // 活动奖励
        pointsLog.setDescription(description);
        pointsLogMapper.insert(pointsLog);

        // 检查是否需要升级
        checkLevelUp(user, newPoints);
    }

    /**
     * 获取用户积分
     */
    public Integer getUserPoints(Long userId) {
        User user = userMapper.selectById(userId);
        return user != null ? user.getPoints() : 0;
    }

    /**
     * 获取用户积分记录
     */
    public PageResult<UserPointsLog> getPointsLog(Long userId, int page, int size) {
        Page<UserPointsLog> pageObj = new Page<>(page, size);
        Page<UserPointsLog> result = pointsLogMapper.selectPage(pageObj,
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<UserPointsLog>()
                        .eq("user_id", userId)
                        .orderByDesc("create_time"));
        return PageResult.of(result);
    }

    /**
     * 获取当前等级配置
     */
    public UserLevelConfig getCurrentLevel(Integer points) {
        return levelConfigMapper.selectByPoints(points);
    }

    /**
     * 获取所有等级配置
     */
    public java.util.List<UserLevelConfig> getAllLevels() {
        return levelConfigMapper.selectAllEnabled();
    }

    /**
     * 检查是否需要升级
     */
    private void checkLevelUp(User user, int newPoints) {
        UserLevelConfig currentLevel = levelConfigMapper.selectByPoints(newPoints);
        if (currentLevel != null && currentLevel.getLevel() > user.getLevel()) {
            // 升级
            int oldLevel = user.getLevel();
            user.setLevel(currentLevel.getLevel());

            // 赠送升级积分
            if (currentLevel.getGiftPoints() != null && currentLevel.getGiftPoints() > 0) {
                user.setPoints(user.getPoints() + currentLevel.getGiftPoints());
            }

            userMapper.updateById(user);

            log.info("用户 {} 从等级 {} 升级到等级 {}", user.getId(), oldLevel, currentLevel.getLevel());
        }
    }

    /**
     * 检查是否需要降级
     */
    private void checkLevelDown(User user, int newPoints) {
        UserLevelConfig currentLevel = levelConfigMapper.selectByPoints(newPoints);
        if (currentLevel != null && currentLevel.getLevel() < user.getLevel()) {
            // 降级
            int oldLevel = user.getLevel();
            user.setLevel(currentLevel.getLevel());
            userMapper.updateById(user);

            log.info("用户 {} 从等级 {} 降级到等级 {}", user.getId(), oldLevel, currentLevel.getLevel());
        }
    }
}
