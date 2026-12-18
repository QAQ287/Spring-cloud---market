package com.maket.marketing.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.common.constant.RedisKeyConst;
import com.maket.common.constant.MqConst;
import com.maket.common.exception.BizException;
import com.maket.common.exception.ErrorCode;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.common.utils.RedisUtil;
import com.maket.common.utils.UserContext;
import com.maket.marketing.entity.*;
import com.maket.marketing.feign.OrderFeign;
import com.maket.marketing.feign.UserFeign;
import com.maket.marketing.mapper.*;
import com.maket.marketing.vo.UserCouponVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 营销服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MarketingService {

    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;
    private final RedPacketMapper redPacketMapper;
    private final UserRedPacketMapper userRedPacketMapper;
    private final FullReductionMapper fullReductionMapper;
    private final SeckillActivityMapper seckillMapper;
    private final GroupBuyActivityMapper groupBuyMapper;
    private final DistributionActivityMapper distributionMapper;
    private final DistributionRecordMapper distributionRecordMapper;
    private final PresaleActivityMapper presaleMapper;
    private final ComboActivityMapper comboMapper;
    private final ComboProductMapper comboProductMapper;
    private final OrderFeign orderFeign;
    private final UserFeign userFeign;
    private final RedisUtil redisUtil;
    private final StringRedisTemplate redisTemplate;
    private final RocketMQTemplate rocketMQTemplate;

    // ==================== 优惠券管理 ====================

    /**
     * 获取可领取的优惠券列表
     */
    public List<Coupon> getAvailableCoupons() {
        LocalDateTime now = LocalDateTime.now();
        return couponMapper.selectList(
                new LambdaQueryWrapper<Coupon>()
                        .eq(Coupon::getStatus, 1)
                        .le(Coupon::getStartTime, now)
                        .ge(Coupon::getEndTime, now)
                        .apply("received_count < total_count"));
    }

    /**
     * 领取优惠券（高并发安全）
     */
    @Transactional(rollbackFor = Exception.class)
    public void receiveCoupon(Long couponId) {
        Long userId = UserContext.requireUserId();
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null || coupon.getStatus() != 1) {
            throw new BizException(ErrorCode.COUPON_NOT_FOUND);
        }
        // 检查是否过期
        if (coupon.getEndTime().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.COUPON_EXPIRED);
        }
        // 检查库存
        if (coupon.getReceivedCount() >= coupon.getTotalCount()) {
            throw new BizException("优惠券已领完");
        }
        // 检查每人限领
        Long received = userCouponMapper.selectCount(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getUserId, userId)
                        .eq(UserCoupon::getCouponId, couponId));
        if (received >= coupon.getPerLimit()) {
            throw new BizException(ErrorCode.COUPON_ALREADY_RECEIVED);
        }
        // 领取（乐观锁更新库存）
        int rows = couponMapper.update(null,
                new LambdaUpdateWrapper<Coupon>()
                        .eq(Coupon::getId, couponId)
                        .setSql("received_count = received_count + 1")
                        .apply("received_count < total_count"));
        if (rows <= 0) {
            throw new BizException("优惠券已领完");
        }
        // 保存用户优惠券
        UserCoupon userCoupon = new UserCoupon();
        userCoupon.setUserId(userId);
        userCoupon.setCouponId(couponId);
        userCoupon.setStatus(0);
        userCouponMapper.insert(userCoupon);
    }

    /**
     * 获取用户优惠券列表（含优惠券详情）
     */
    public List<UserCouponVO> getUserCoupons(Integer status) {
        Long userId = UserContext.requireUserId();
        LambdaQueryWrapper<UserCoupon> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserCoupon::getUserId, userId);
        if (status != null) {
            wrapper.eq(UserCoupon::getStatus, status);
        }
        wrapper.orderByDesc(UserCoupon::getCreateTime);
        List<UserCoupon> userCoupons = userCouponMapper.selectList(wrapper);
        if (userCoupons.isEmpty()) {
            return List.of();
        }
        // 批量查询优惠券详情
        List<Long> couponIds = userCoupons.stream().map(UserCoupon::getCouponId).distinct().toList();
        Map<Long, Coupon> couponMap = couponMapper.selectBatchIds(couponIds).stream()
                .collect(Collectors.toMap(Coupon::getId, c -> c));
        // 组装VO
        return userCoupons.stream().map(uc -> {
            UserCouponVO vo = new UserCouponVO();
            vo.setId(uc.getId());
            vo.setUserId(uc.getUserId());
            vo.setCouponId(uc.getCouponId());
            vo.setStatus(uc.getStatus());
            vo.setOrderId(uc.getOrderId());
            vo.setUseTime(uc.getUseTime());
            vo.setCreateTime(uc.getCreateTime());
            Coupon coupon = couponMap.get(uc.getCouponId());
            if (coupon != null) {
                vo.setName(coupon.getName());
                vo.setType(coupon.getType());
                vo.setDiscountAmount(coupon.getDiscountAmount());
                vo.setDiscountRate(coupon.getDiscountRate());
                vo.setMinAmount(coupon.getMinAmount());
                vo.setStartTime(coupon.getStartTime());
                vo.setEndTime(coupon.getEndTime());
            }
            return vo;
        }).toList();
    }

    /**
     * 使用优惠券（下单时调用）
     */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal useCoupon(Long couponId, BigDecimal orderAmount) {
        Long userId = UserContext.requireUserId();
        UserCoupon userCoupon = findUnusedCoupon(userId, couponId);
        Coupon coupon = loadUsableCoupon(couponId, orderAmount);
        BigDecimal discount = couponDiscount(coupon, orderAmount);
        userCoupon.setStatus(1);
        userCoupon.setUseTime(LocalDateTime.now());
        userCouponMapper.updateById(userCoupon);
        increaseUsedCount(coupon);
        return discount;
    }

    /**
     * 试算优惠券，不改变使用状态。
     */
    public BigDecimal previewCoupon(Long couponId, BigDecimal orderAmount, Long userId) {
        findUnusedCoupon(userId, couponId);
        Coupon coupon = loadUsableCoupon(couponId, orderAmount);
        return couponDiscount(coupon, orderAmount);
    }

    /**
     * 使用优惠券（内部调用，指定用户ID）
     */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal useCouponInternal(Long couponId, BigDecimal orderAmount, Long userId) {
        UserCoupon userCoupon = findUnusedCoupon(userId, couponId);
        Coupon coupon = loadUsableCoupon(couponId, orderAmount);
        BigDecimal discount = couponDiscount(coupon, orderAmount);
        userCoupon.setStatus(1);
        userCoupon.setUseTime(LocalDateTime.now());
        userCouponMapper.updateById(userCoupon);
        increaseUsedCount(coupon);
        return discount;
    }

    private UserCoupon findUnusedCoupon(Long userId, Long couponId) {
        UserCoupon userCoupon = userCouponMapper.selectOne(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getUserId, userId)
                        .eq(UserCoupon::getCouponId, couponId)
                        .eq(UserCoupon::getStatus, 0)
                        .last("LIMIT 1"));
        if (userCoupon == null) {
            throw new BizException(ErrorCode.COUPON_NOT_FOUND);
        }
        return userCoupon;
    }

    private Coupon loadUsableCoupon(Long couponId, BigDecimal orderAmount) {
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null) {
            throw new BizException(ErrorCode.COUPON_NOT_FOUND);
        }
        if (coupon.getEndTime() != null && coupon.getEndTime().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.COUPON_EXPIRED);
        }
        if (coupon.getMinAmount() != null && orderAmount.compareTo(coupon.getMinAmount()) < 0) {
            throw new BizException(ErrorCode.COUPON_NOT_MEET);
        }
        return coupon;
    }

    private BigDecimal couponDiscount(Coupon coupon, BigDecimal orderAmount) {
        BigDecimal discount = BigDecimal.ZERO;
        int type = coupon.getType() == null ? -1 : coupon.getType();
        switch (type) {
            case 0, 2 -> discount = coupon.getDiscountAmount() == null ? BigDecimal.ZERO : coupon.getDiscountAmount();
            case 1 -> {
                BigDecimal rate = coupon.getDiscountRate() == null ? BigDecimal.ZERO : coupon.getDiscountRate();
                discount = orderAmount.multiply(BigDecimal.ONE.subtract(rate))
                        .setScale(2, java.math.RoundingMode.HALF_UP);
            }
            default -> discount = BigDecimal.ZERO;
        }
        if (discount.compareTo(BigDecimal.ZERO) < 0) {
            discount = BigDecimal.ZERO;
        }
        if (discount.compareTo(orderAmount) > 0) {
            discount = orderAmount;
        }
        return discount;
    }

    private void increaseUsedCount(Coupon coupon) {
        coupon.setUsedCount(coupon.getUsedCount() == null ? 1 : coupon.getUsedCount() + 1);
        couponMapper.updateById(coupon);
    }

    // ==================== 红包管理 ====================

    /**
     * 获取可领取的红包列表
     */
    public List<RedPacket> getAvailableRedPackets() {
        LocalDateTime now = LocalDateTime.now();
        return redPacketMapper.selectList(
                new LambdaQueryWrapper<RedPacket>()
                        .eq(RedPacket::getStatus, 1)
                        .le(RedPacket::getStartTime, now)
                        .ge(RedPacket::getEndTime, now)
                        .apply("received_count < total_count"));
    }

    /**
     * 领取红包
     */
    @Transactional(rollbackFor = Exception.class)
    public void receiveRedPacket(Long redPacketId) {
        Long userId = UserContext.requireUserId();
        RedPacket redPacket = redPacketMapper.selectById(redPacketId);
        if (redPacket == null || redPacket.getStatus() != 1) {
            throw new BizException(ErrorCode.COUPON_NOT_FOUND);
        }
        if (redPacket.getEndTime().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.COUPON_EXPIRED);
        }
        if (redPacket.getReceivedCount() >= redPacket.getTotalCount()) {
            throw new BizException("红包已被领完");
        }
        // 检查每人限领
        Long received = userRedPacketMapper.selectCount(
                new LambdaQueryWrapper<UserRedPacket>()
                        .eq(UserRedPacket::getUserId, userId)
                        .eq(UserRedPacket::getRedPacketId, redPacketId));
        if (received >= redPacket.getPerLimit()) {
            throw new BizException("已领取过该红包");
        }
        // 领取（乐观锁更新库存）
        int rows = redPacketMapper.update(null,
                new LambdaUpdateWrapper<RedPacket>()
                        .eq(RedPacket::getId, redPacketId)
                        .setSql("received_count = received_count + 1")
                        .apply("received_count < total_count"));
        if (rows <= 0) {
            throw new BizException("红包已被领完");
        }
        UserRedPacket userRedPacket = new UserRedPacket();
        userRedPacket.setUserId(userId);
        userRedPacket.setRedPacketId(redPacketId);
        userRedPacket.setStatus(0);
        userRedPacketMapper.insert(userRedPacket);
    }

    /**
     * 获取用户红包列表
     */
    public List<UserRedPacket> getUserRedPackets(Integer status) {
        Long userId = UserContext.requireUserId();
        LambdaQueryWrapper<UserRedPacket> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserRedPacket::getUserId, userId);
        if (status != null) {
            wrapper.eq(UserRedPacket::getStatus, status);
        }
        wrapper.orderByDesc(UserRedPacket::getCreateTime);
        List<UserRedPacket> records = userRedPacketMapper.selectList(wrapper);
        if (records.isEmpty()) {
            return records;
        }
        List<Long> packetIds = records.stream().map(UserRedPacket::getRedPacketId).distinct().toList();
        Map<Long, RedPacket> packets = redPacketMapper.selectBatchIds(packetIds).stream()
                .collect(Collectors.toMap(RedPacket::getId, packet -> packet, (left, right) -> left));
        for (UserRedPacket record : records) {
            RedPacket packet = packets.get(record.getRedPacketId());
            if (packet == null) {
                continue;
            }
            record.setName(packet.getName());
            record.setAmount(packet.getAmount());
            record.setMinAmount(packet.getMinAmount());
            record.setEndTime(packet.getEndTime());
        }
        return records;
    }

    /**
     * 使用红包（下单时调用）
     */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal useRedPacket(Long redPacketId, BigDecimal orderAmount) {
        Long userId = UserContext.requireUserId();
        UserRedPacket userRedPacket = userRedPacketMapper.selectOne(
                new LambdaQueryWrapper<UserRedPacket>()
                        .eq(UserRedPacket::getUserId, userId)
                        .eq(UserRedPacket::getRedPacketId, redPacketId)
                        .eq(UserRedPacket::getStatus, 0));
        if (userRedPacket == null) {
            throw new BizException("红包不存在或已使用");
        }
        RedPacket redPacket = redPacketMapper.selectById(redPacketId);
        if (redPacket.getEndTime().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.COUPON_EXPIRED);
        }
        // 检查最低使用金额
        if (redPacket.getMinAmount() != null && orderAmount.compareTo(redPacket.getMinAmount()) < 0) {
            throw new BizException("订单金额不满足红包使用条件，需满¥" + redPacket.getMinAmount());
        }
        // 标记已使用
        userRedPacket.setStatus(1);
        userRedPacket.setUseTime(LocalDateTime.now());
        userRedPacketMapper.updateById(userRedPacket);
        return redPacket.getAmount();
    }

    /**
     * 使用红包（内部调用，指定用户ID）
     */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal useRedPacketInternal(Long redPacketId, BigDecimal orderAmount, Long userId) {
        UserRedPacket userRedPacket = userRedPacketMapper.selectOne(
                new LambdaQueryWrapper<UserRedPacket>()
                        .eq(UserRedPacket::getUserId, userId)
                        .eq(UserRedPacket::getRedPacketId, redPacketId)
                        .eq(UserRedPacket::getStatus, 0)
                        .last("LIMIT 1"));
        if (userRedPacket == null) {
            throw new BizException("红包不存在或已使用");
        }
        RedPacket redPacket = redPacketMapper.selectById(redPacketId);
        if (redPacket.getEndTime().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.COUPON_EXPIRED);
        }
        if (redPacket.getMinAmount() != null && orderAmount.compareTo(redPacket.getMinAmount()) < 0) {
            throw new BizException("订单金额不满足红包使用条件，需满¥" + redPacket.getMinAmount());
        }
        userRedPacket.setStatus(1);
        userRedPacket.setUseTime(LocalDateTime.now());
        userRedPacketMapper.updateById(userRedPacket);
        return capAmount(redPacket.getAmount(), orderAmount);
    }

    public BigDecimal previewRedPacket(Long redPacketId, BigDecimal orderAmount, Long userId) {
        UserRedPacket userRedPacket = userRedPacketMapper.selectOne(
                new LambdaQueryWrapper<UserRedPacket>()
                        .eq(UserRedPacket::getUserId, userId)
                        .eq(UserRedPacket::getRedPacketId, redPacketId)
                        .eq(UserRedPacket::getStatus, 0)
                        .last("LIMIT 1"));
        if (userRedPacket == null) {
            throw new BizException("红包不存在或已使用");
        }
        RedPacket redPacket = redPacketMapper.selectById(redPacketId);
        if (redPacket == null) {
            throw new BizException("红包不存在或已使用");
        }
        if (redPacket.getEndTime() != null && redPacket.getEndTime().isBefore(LocalDateTime.now())) {
            throw new BizException(ErrorCode.COUPON_EXPIRED);
        }
        if (redPacket.getMinAmount() != null && orderAmount.compareTo(redPacket.getMinAmount()) < 0) {
            throw new BizException("订单金额不满足红包使用条件，需满¥" + redPacket.getMinAmount());
        }
        return capAmount(redPacket.getAmount(), orderAmount);
    }

    private BigDecimal capAmount(BigDecimal amount, BigDecimal orderAmount) {
        BigDecimal value = amount == null ? BigDecimal.ZERO : amount;
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        if (orderAmount != null && value.compareTo(orderAmount) > 0) {
            return orderAmount;
        }
        return value;
    }

    // ==================== 满减管理 ====================

    /**
     * 获取进行中的满减活动列表
     */
    public List<FullReduction> getActiveFullReductions() {
        LocalDateTime now = LocalDateTime.now();
        return fullReductionMapper.selectList(
                new LambdaQueryWrapper<FullReduction>()
                        .eq(FullReduction::getStatus, 1)
                        .le(FullReduction::getStartTime, now)
                        .ge(FullReduction::getEndTime, now)
                        .orderByAsc(FullReduction::getPriority));
    }

    /**
     * 计算满减优惠金额（自动匹配最优满减）
     */
    public BigDecimal calculateFullReduction(BigDecimal orderAmount, Long storeId) {
        List<FullReduction> reductions = getActiveFullReductions();
        BigDecimal maxReduction = BigDecimal.ZERO;

        for (FullReduction reduction : reductions) {
            // 检查店铺范围
            if (reduction.getStoreId() != null && !reduction.getStoreId().equals(storeId)) {
                continue;
            }
            // 检查使用范围（全场券直接通过）
            if (orderAmount.compareTo(reduction.getMeetAmount()) >= 0) {
                BigDecimal currentReduction;
                switch (reduction.getType()) {
                    case 0: // 满减
                        currentReduction = reduction.getReduceAmount();
                        break;
                    case 1: // 满折
                        currentReduction = orderAmount.multiply(
                                BigDecimal.ONE.subtract(reduction.getDiscountRate()))
                                .setScale(2, java.math.RoundingMode.HALF_UP);
                        break;
                    case 2: // 每满减
                        int times = orderAmount.divide(reduction.getMeetAmount(), 0,
                                java.math.RoundingMode.FLOOR).intValue();
                        currentReduction = reduction.getReduceAmount()
                                .multiply(BigDecimal.valueOf(times));
                        break;
                    default:
                        currentReduction = BigDecimal.ZERO;
                }
                if (currentReduction.compareTo(maxReduction) > 0) {
                    maxReduction = currentReduction;
                }
            }
        }
        return maxReduction;
    }

    // ==================== 秒杀管理（高并发核心） ====================

    /**
     * 获取进行中的秒杀活动
     */
    public List<SeckillActivity> getActiveSeckills() {
        LocalDateTime now = LocalDateTime.now();
        return seckillMapper.selectList(
                new LambdaQueryWrapper<SeckillActivity>()
                        .le(SeckillActivity::getStartTime, now)
                        .ge(SeckillActivity::getEndTime, now)
                        .eq(SeckillActivity::getStatus, 1));
    }

    /**
     * 秒杀下单（高并发场景，Redis预扣减+MQ异步）
     */
    @Transactional(rollbackFor = Exception.class)
    public String seckill(Long activityId) {
        Long userId = UserContext.requireUserId();

        // 1. 活动标记快速校验（Redis，避免数据库查询）
        String flagKey = RedisKeyConst.SECKILL_FLAG + activityId;
        String flag = redisUtil.get(flagKey);
        if (flag == null) {
            // 标记不存在，从数据库加载并缓存
            SeckillActivity activity = seckillMapper.selectById(activityId);
            if (activity == null) {
                throw new BizException(ErrorCode.ACTIVITY_NOT_FOUND);
            }
            LocalDateTime now = LocalDateTime.now();
            if (now.isBefore(activity.getStartTime())) {
                throw new BizException(ErrorCode.ACTIVITY_NOT_START);
            }
            if (now.isAfter(activity.getEndTime())) {
                throw new BizException(ErrorCode.ACTIVITY_ENDED);
            }
            if (activity.getStatus() != 1) {
                throw new BizException(ErrorCode.ACTIVITY_ENDED);
            }
            // 预热到Redis
            redisUtil.set(flagKey, "1", 1, TimeUnit.HOURS);
            redisUtil.set(RedisKeyConst.SECKILL_STOCK + activityId,
                    String.valueOf(activity.getAvailableStock()), 1, TimeUnit.HOURS);
        } else if (!"1".equals(flag)) {
            throw new BizException(ErrorCode.ACTIVITY_ENDED);
        }

        // 2. 检查限购（Redis计数器）
        String userKey = RedisKeyConst.SECKILL_USER + activityId + ":" + userId;
        String boughtStr = redisUtil.get(userKey);
        int bought = boughtStr != null ? Integer.parseInt(boughtStr) : 0;
        // 从Redis拿到活动信息（避免二次查库）
        SeckillActivity activity = seckillMapper.selectById(activityId);
        if (bought >= (activity != null ? activity.getLimitPerUser() : 1)) {
            throw new BizException("已达到限购数量");
        }

        // 3. Redis原子预扣减库存（Lua脚本保证原子性）
        String stockKey = RedisKeyConst.SECKILL_STOCK + activityId;
        String luaScript = "local stock = redis.call('DECR', KEYS[1]) " +
                "if stock < 0 then " +
                "    redis.call('INCR', KEYS[1]) " +
                "    return -1 " +
                "end " +
                "return stock";
        Long remainStock = redisTemplate.execute(
                new DefaultRedisScript<>(luaScript, Long.class),
                Collections.singletonList(stockKey));
        if (remainStock == null || remainStock < 0) {
            throw new BizException(ErrorCode.SECKILL_NOT_ENOUGH);
        }
        int stockRows = seckillMapper.update(null, new LambdaUpdateWrapper<SeckillActivity>()
                .eq(SeckillActivity::getId, activityId)
                .setSql("available_stock = available_stock - 1")
                .apply("available_stock > 0"));
        if (stockRows <= 0) {
            redisTemplate.opsForValue().increment(stockKey);
            throw new BizException(ErrorCode.SECKILL_NOT_ENOUGH);
        }

        // 4. 记录用户已购
        redisUtil.increment(userKey);
        redisUtil.expire(userKey, 24, TimeUnit.HOURS);

        // 5. 异步创建订单（MQ削峰）
        try {
            String msg = String.format(
                    "{\"userId\":%d,\"activityId\":%d,\"skuId\":%d,\"quantity\":1,\"seckillPrice\":%s,\"storeId\":%s}",
                    userId, activityId,
                    activity.getSkuId(),
                    activity.getSeckillPrice().toString(),
                    activity.getStoreId() == null ? "null" : activity.getStoreId().toString());
            rocketMQTemplate.convertAndSend(MqConst.TOPIC_SECKILL, msg);
        } catch (Exception e) {
            redisTemplate.opsForValue().increment(stockKey);
            seckillMapper.update(null, new LambdaUpdateWrapper<SeckillActivity>()
                    .eq(SeckillActivity::getId, activityId)
                    .setSql("available_stock = available_stock + 1"));
            redisUtil.decrement(userKey);
            log.warn("秒杀MQ发送失败, userId={}, activityId={}", userId, activityId, e);
            throw new BizException("系统繁忙，请稍后重试");
        }

        log.info("秒杀预扣成功, userId={}, activityId={}, remainStock={}", userId, activityId, remainStock);
        return "SECKILL_SUCCESS_" + activityId + "_" + userId;
    }

    /**
     * 初始化秒杀库存到Redis（活动开始前调用）
     */
    public void initSeckillStock(Long activityId) {
        SeckillActivity activity = seckillMapper.selectById(activityId);
        if (activity == null) {
            throw new BizException("秒杀活动不存在");
        }
        int stock = activity.getAvailableStock();
        redisUtil.set(RedisKeyConst.SECKILL_STOCK + activityId, String.valueOf(stock));
        redisUtil.set(RedisKeyConst.SECKILL_FLAG + activityId, "1");
        log.info("秒杀库存已预热, activityId={}, stock={}", activityId, stock);
    }

    /**
     * 秒杀订单取消或创建失败时回补活动库存。
     */
    public void restoreSeckillStock(Long activityId) {
        redisTemplate.opsForValue().increment(RedisKeyConst.SECKILL_STOCK + activityId);
        seckillMapper.update(null, new LambdaUpdateWrapper<SeckillActivity>()
                .eq(SeckillActivity::getId, activityId)
                .setSql("available_stock = available_stock + 1"));
    }

    // ==================== 拼团管理 ====================

    /**
     * 获取拼团活动列表
     */
    public List<GroupBuyActivity> getActiveGroupBuys() {
        LocalDateTime now = LocalDateTime.now();
        return groupBuyMapper.selectList(
                new LambdaQueryWrapper<GroupBuyActivity>()
                        .le(GroupBuyActivity::getStartTime, now)
                        .ge(GroupBuyActivity::getEndTime, now)
                        .eq(GroupBuyActivity::getStatus, 1));
    }

    // ==================== 分销管理 ====================

    /**
     * 获取进行中的分销活动
     */
    public List<DistributionActivity> getActiveDistributions() {
        LocalDateTime now = LocalDateTime.now();
        return distributionMapper.selectList(
                new LambdaQueryWrapper<DistributionActivity>()
                        .le(DistributionActivity::getStartTime, now)
                        .ge(DistributionActivity::getEndTime, now)
                        .eq(DistributionActivity::getStatus, 1));
    }

    /**
     * 创建分销订单
     */
    @Transactional
    public void createDistributionOrder(Long activityId, Long orderId, Long buyerId, BigDecimal orderAmount) {
        DistributionActivity activity = distributionMapper.selectById(activityId);
        if (activity == null || activity.getStatus() != 1) {
            throw new BizException("分销活动不存在或未开启");
        }

        // 获取分销员ID（从请求头或参数中获取）
        Long distributorId = UserContext.getUserId();
        if (distributorId == null) {
            throw new BizException("分销员信息缺失");
        }

        // 计算佣金
        BigDecimal commission = orderAmount.multiply(activity.getCommissionRate()).setScale(2, java.math.RoundingMode.HALF_UP);

        // 保存分销记录
        DistributionRecord record = new DistributionRecord();
        record.setActivityId(activityId);
        record.setOrderId(orderId);
        record.setDistributorId(distributorId);
        record.setBuyerId(buyerId);
        record.setCommission(commission);
        record.setOrderAmount(orderAmount);
        record.setStatus(0); // 待结算
        distributionRecordMapper.insert(record);

        log.info("创建分销记录: distributorId={}, orderId={}, commission={}", distributorId, orderId, commission);
    }

    /**
     * 结算分销佣金
     */
    @Transactional
    public void settleDistribution(Long recordId) {
        DistributionRecord record = distributionRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BizException("分销记录不存在");
        }
        if (record.getStatus() != 0) {
            throw new BizException("订单状态不允许结算");
        }
        if (record.getCommission() == null || record.getCommission().signum() <= 0 || record.getDistributorId() == null) {
            throw new BizException("佣金金额不正确");
        }
        R<Void> credited = userFeign.changeBalance(record.getDistributorId(), record.getCommission(), 1,
                "DIST:" + recordId, "分销佣金");
        if (credited == null || !credited.isSuccess()) {
            throw new BizException(credited != null && credited.getMsg() != null ? credited.getMsg() : "佣金发放失败");
        }
        record.setStatus(1);
        distributionRecordMapper.updateById(record);
        log.info("分销佣金已发放, recordId={}, distributorId={}, commission={}",
                recordId, record.getDistributorId(), record.getCommission());
    }

    // ==================== 预售管理 ====================

    /**
     * 获取进行中的预售活动
     */
    public List<PresaleActivity> getActivePresales() {
        LocalDateTime now = LocalDateTime.now();
        return presaleMapper.selectList(
                new LambdaQueryWrapper<PresaleActivity>()
                        .le(PresaleActivity::getPresaleStartTime, now)
                        .ge(PresaleActivity::getPresaleEndTime, now)
                        .eq(PresaleActivity::getStatus, 1));
    }

    /**
     * 预售下单（支付定金）
     */
    public String presaleOrder(Long activityId) {
        Long userId = UserContext.requireUserId();
        PresaleActivity activity = presaleMapper.selectById(activityId);
        if (activity == null || activity.getStatus() != 1) {
            throw new BizException("预售活动不存在或未开启");
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(activity.getPresaleStartTime())) {
            throw new BizException("预售活动尚未开始");
        }
        if (now.isAfter(activity.getPresaleEndTime())) {
            throw new BizException("预售活动已结束");
        }

        if (activity.getSoldCount() != null && activity.getTotalStock() != null
                && activity.getSoldCount() >= activity.getTotalStock()) {
            throw new BizException("预售库存已售罄");
        }
        int rows = presaleMapper.update(null, new LambdaUpdateWrapper<PresaleActivity>()
                .setSql("sold_count = sold_count + 1")
                .eq(PresaleActivity::getId, activityId)
                .eq(PresaleActivity::getStatus, 1)
                .apply("sold_count < total_stock"));
        if (rows <= 0) {
            throw new BizException("预售库存已售罄");
        }
        R<Map<String, Object>> created;
        try {
            created = orderFeign.createPresaleDeposit(activityId, activity.getProductId(),
                    activity.getDepositAmount(), activity.getActivityName());
        } catch (RuntimeException ex) {
            restorePresaleStock(activityId);
            throw ex;
        }
        if (created == null || !created.isSuccess() || created.getData() == null || created.getData().get("orderSn") == null) {
            restorePresaleStock(activityId);
            throw new BizException(created != null && created.getMsg() != null ? created.getMsg() : "预售订单创建失败");
        }
        return String.valueOf(created.getData().get("orderSn"));
    }

    public void restorePresaleStock(Long activityId) {
        presaleMapper.update(null, new LambdaUpdateWrapper<PresaleActivity>()
                .setSql("sold_count = sold_count - 1")
                .eq(PresaleActivity::getId, activityId)
                .gt(PresaleActivity::getSoldCount, 0));
    }

    /**
     * 支付尾款
     */
    public void payFinalPayment(Long activityId, Long orderId) {
        PresaleActivity activity = presaleMapper.selectById(activityId);
        if (activity == null) {
            throw new BizException("预售活动不存在");
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(activity.getFinalPaymentStartTime())) {
            throw new BizException("尾款支付尚未开始");
        }
        if (now.isAfter(activity.getFinalPaymentEndTime())) {
            throw new BizException("尾款支付已结束");
        }
        R<Void> opened = orderFeign.openFinalPayment(orderId, activityId, activity.getFinalPaymentAmount());
        if (opened == null || !opened.isSuccess()) {
            throw new BizException(opened != null && opened.getMsg() != null ? opened.getMsg() : "尾款支付打开失败");
        }
    }

    // ==================== 组合套餐管理 ====================

    /**
     * 获取进行中的套餐活动
     */
    public List<ComboActivity> getActiveCombos() {
        LocalDateTime now = LocalDateTime.now();
        return comboMapper.selectList(
                new LambdaQueryWrapper<ComboActivity>()
                        .le(ComboActivity::getStartTime, now)
                        .ge(ComboActivity::getEndTime, now)
                        .eq(ComboActivity::getStatus, 1));
    }

    /**
     * 获取套餐包含的商品
     */
    public List<ComboProduct> getComboProducts(Long comboId) {
        return comboProductMapper.selectByComboId(comboId);
    }

    /**
     * 创建组合套餐活动
     */
    @Transactional
    public Long createCombo(ComboActivity combo, List<ComboProduct> products) {
        if (combo == null) {
            throw new BizException("套餐信息不能为空");
        }
        combo.setStatus(1);
        comboMapper.insert(combo);
        if (products == null) {
            return combo.getId();
        }
        for (ComboProduct product : products) {
            product.setComboId(combo.getId());
            comboProductMapper.insert(product);
        }

        return combo.getId();
    }
}
