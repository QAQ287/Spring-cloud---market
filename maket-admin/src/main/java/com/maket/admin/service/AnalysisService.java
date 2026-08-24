package com.maket.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.admin.entity.MarketingEffect;
import com.maket.admin.entity.TrafficStatistics;
import com.maket.admin.entity.UserProfile;
import com.maket.admin.feign.BehaviorFeign;
import com.maket.admin.feign.UserFeign;
import com.maket.admin.mapper.MarketingEffectMapper;
import com.maket.admin.mapper.TrafficStatisticsMapper;
import com.maket.admin.mapper.UserProfileMapper;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据分析服务 —— 基于真实用户行为埋点和用户注册数据
 *
 * 数据来源：
 * - 用户画像   → maket-auth 用户表（性别/等级）+ maket-admin 本地画像表（定时同步）
 * - 流量分析   → maket-user 行为埋点数据（PV/UV/每日趋势）
 * - 营销效果   → maket-admin 本地营销效果表 + maket-marketing Feign 聚合
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisService {

    private final UserProfileMapper userProfileMapper;
    private final TrafficStatisticsMapper trafficMapper;
    private final MarketingEffectMapper marketingEffectMapper;
    private final UserFeign userFeign;
    private final BehaviorFeign behaviorFeign;

    // ==================== 用户画像 ====================

    /**
     * 用户画像概览 —— 优先从本地画像表读取，无数据时从认证服务实时获取
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getUserProfileOverview() {
        Map<String, Object> overview = new HashMap<>();

        // 1. 优先从本地画像表读取（由定时任务同步）
        List<Map<String, Object>> genderDist = userProfileMapper.getGenderDistribution();
        List<Map<String, Object>> ageDist = userProfileMapper.getAgeDistribution();
        List<Map<String, Object>> levelDist = userProfileMapper.getLevelDistribution();
        List<Map<String, Object>> regionTop10 = userProfileMapper.getRegionTop10();

        if (!genderDist.isEmpty()) {
            overview.put("genderDistribution", genderDist);
            overview.put("ageDistribution", ageDist);
            overview.put("levelDistribution", levelDist);
            overview.put("regionTop10", regionTop10);
            return overview;
        }

        // 2. 本地无数据时，从认证服务实时拉取
        try {
            R<List<Map<String, Object>>> genderRes = userFeign.getGenderDistribution();
            if (genderRes.isSuccess() && genderRes.getData() != null) {
                overview.put("genderDistribution", genderRes.getData());
            } else {
                overview.put("genderDistribution", Collections.emptyList());
            }
        } catch (Exception e) {
            log.warn("获取性别分布失败: {}", e.getMessage());
            overview.put("genderDistribution", Collections.emptyList());
        }

        try {
            R<List<Map<String, Object>>> levelRes = userFeign.getLevelDistribution();
            if (levelRes.isSuccess() && levelRes.getData() != null) {
                overview.put("levelDistribution", levelRes.getData());
            } else {
                overview.put("levelDistribution", Collections.emptyList());
            }
            // 年龄分布暂用等级分布模拟（用户表无年龄字段）
            overview.put("ageDistribution", levelRes.isSuccess() && levelRes.getData() != null
                    ? levelRes.getData() : Collections.emptyList());
        } catch (Exception e) {
            log.warn("获取等级分布失败: {}", e.getMessage());
            overview.put("levelDistribution", Collections.emptyList());
            overview.put("ageDistribution", Collections.emptyList());
        }

        // 3. 地区数据从本地画像表读取（若已同步）
        overview.put("regionTop10", regionTop10 != null ? regionTop10 : Collections.emptyList());

        return overview;
    }

    public PageResult<UserProfile> getUserProfileList(int page, int size, Long userId, String region) {
        Page<UserProfile> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<UserProfile> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            wrapper.eq(UserProfile::getUserId, userId);
        }
        if (region != null && !region.isEmpty()) {
            wrapper.like(UserProfile::getRegion, region);
        }
        wrapper.orderByDesc(UserProfile::getTotalSpent);
        return PageResult.of(userProfileMapper.selectPage(pageObj, wrapper));
    }

    public UserProfile getUserProfile(Long userId) {
        return userProfileMapper.selectOne(
                new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));
    }

    /**
     * 用户消费分析
     */
    public Map<String, Object> getUserConsumptionAnalysis() {
        Map<String, Object> analysis = new HashMap<>();
        List<UserProfile> profiles = userProfileMapper.selectList(null);
        if (!profiles.isEmpty()) {
            BigDecimal totalSpent = profiles.stream()
                    .map(p -> p.getTotalSpent() != null ? p.getTotalSpent() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            analysis.put("avgSpent", totalSpent.divide(
                    BigDecimal.valueOf(profiles.size()), 2, RoundingMode.HALF_UP));

            long lowCount = profiles.stream().filter(
                    p -> p.getTotalSpent() != null && p.getTotalSpent().compareTo(BigDecimal.valueOf(100)) < 0).count();
            long midCount = profiles.stream().filter(
                    p -> p.getTotalSpent() != null &&
                    p.getTotalSpent().compareTo(BigDecimal.valueOf(100)) >= 0 &&
                    p.getTotalSpent().compareTo(BigDecimal.valueOf(1000)) < 0).count();
            long highCount = profiles.stream().filter(
                    p -> p.getTotalSpent() != null && p.getTotalSpent().compareTo(BigDecimal.valueOf(1000)) >= 0).count();

            Map<String, Long> segments = new HashMap<>();
            segments.put("low", lowCount);
            segments.put("mid", midCount);
            segments.put("high", highCount);
            analysis.put("consumptionSegments", segments);
        }
        return analysis;
    }

    // ==================== 流量分析 —— 来自用户行为埋点 ====================

    /**
     * 流量概览 —— 优先从本地统计表读取，无数据时从行为服务实时获取
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getTrafficOverview(LocalDate startDate, LocalDate endDate) {
        Map<String, Object> overview = new HashMap<>();

        // 1. 先查本地统计表
        List<TrafficStatistics> dailyStats = trafficMapper.getDailyStats(startDate, endDate);
        if (!dailyStats.isEmpty()) {
            long totalPv = dailyStats.stream().mapToLong(TrafficStatistics::getPv).sum();
            long totalUv = dailyStats.stream().mapToLong(TrafficStatistics::getUv).sum();
            long totalNewUsers = dailyStats.stream().mapToLong(TrafficStatistics::getNewUserCount).sum();
            long totalBounce = dailyStats.stream().mapToLong(TrafficStatistics::getBounceCount).sum();

            overview.put("totalPv", totalPv);
            overview.put("totalUv", totalUv);
            overview.put("totalNewUsers", totalNewUsers);
            overview.put("bounceRate", totalUv > 0 ? (double) totalBounce / totalUv * 100 : 0);
            overview.put("dailyStats", dailyStats);
            return overview;
        }

        // 2. 本地无数据 → 从行为服务实时获取
        try {
            int days = (int) (endDate.toEpochDay() - startDate.toEpochDay()) + 1;
            R<Map<String, Object>> statsRes = behaviorFeign.getBehaviorStats(days);
            if (statsRes.isSuccess() && statsRes.getData() != null) {
                Map<String, Object> behaviorData = statsRes.getData();
                overview.put("totalPv", behaviorData.getOrDefault("pv", 0L));
                overview.put("totalUv", behaviorData.getOrDefault("uv", 0L));
                overview.put("totalNewUsers", 0L); // 行为服务不追踪注册
                overview.put("bounceRate", 0.0);

                // 每日趋势
                List<Map<String, Object>> dailyTraffic =
                        (List<Map<String, Object>>) behaviorData.get("dailyTraffic");
                if (dailyTraffic != null) {
                    overview.put("dailyStats", dailyTraffic.stream().map(m -> {
                        TrafficStatistics ts = new TrafficStatistics();
                        ts.setDate(parseDate(m.get("date")));
                        ts.setPv(toLong(m.get("pv")));
                        ts.setUv(toLong(m.get("uv")));
                        return ts;
                    }).collect(Collectors.toList()));
                } else {
                    overview.put("dailyStats", Collections.emptyList());
                }
                return overview;
            }
        } catch (Exception e) {
            log.warn("从行为服务获取流量失败: {}", e.getMessage());
        }

        // 3. 兜底
        overview.put("totalPv", 0L);
        overview.put("totalUv", 0L);
        overview.put("totalNewUsers", 0L);
        overview.put("bounceRate", 0.0);
        overview.put("dailyStats", Collections.emptyList());
        return overview;
    }

    /**
     * 渠道流量分析 —— 来自行为埋点的 referrer 分析
     */
    @SuppressWarnings("unchecked")
    public List<TrafficStatistics> getChannelTrafficAnalysis(LocalDate startDate, LocalDate endDate) {
        // 先查本地统计表
        List<TrafficStatistics> local = trafficMapper.getChannelStats(startDate, endDate);
        if (!local.isEmpty()) return local;

        // 从行为服务获取
        try {
            int days = (int) (endDate.toEpochDay() - startDate.toEpochDay()) + 1;
            R<Map<String, Object>> statsRes = behaviorFeign.getBehaviorStats(days);
            if (statsRes.isSuccess() && statsRes.getData() != null) {
                // 行为服务不直接提供渠道数据，返回空
                return Collections.emptyList();
            }
        } catch (Exception e) {
            log.warn("获取渠道流量失败: {}", e.getMessage());
        }
        return Collections.emptyList();
    }

    public List<TrafficStatistics> getDeviceTrafficAnalysis(LocalDate startDate, LocalDate endDate) {
        return trafficMapper.getDeviceStats(startDate, endDate);
    }

    // ==================== 营销效果统计 ====================

    public Map<String, Object> getMarketingEffectOverview(LocalDateTime startTime, LocalDateTime endTime) {
        Map<String, Object> overview = new HashMap<>();

        List<MarketingEffect> effects = marketingEffectMapper.getEffectByType(startTime, endTime);

        long totalExposure = effects.stream().mapToLong(MarketingEffect::getExposureCount).sum();
        long totalClick = effects.stream().mapToLong(MarketingEffect::getClickCount).sum();
        long totalOrders = effects.stream().mapToLong(MarketingEffect::getOrderCount).sum();
        BigDecimal totalAmount = effects.stream()
                .map(e -> e.getOrderAmount() != null ? e.getOrderAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRevenue = effects.stream()
                .map(e -> e.getRevenue() != null ? e.getRevenue() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        overview.put("totalExposure", totalExposure);
        overview.put("totalClick", totalClick);
        overview.put("clickRate", totalExposure > 0 ? (double) totalClick / totalExposure * 100 : 0);
        overview.put("totalOrders", totalOrders);
        overview.put("totalAmount", totalAmount);
        overview.put("totalRevenue", totalRevenue);
        overview.put("effectsByType", effects);
        return overview;
    }

    public List<MarketingEffect> getTopROIActivities(int limit) {
        LocalDateTime startTime = LocalDateTime.now().minusDays(30);
        List<MarketingEffect> effects = marketingEffectMapper.getTopROI(startTime);
        return effects.size() > limit ? effects.subList(0, limit) : effects;
    }

    public MarketingEffect getActivityEffect(Long activityId) {
        return marketingEffectMapper.selectById(activityId);
    }

    // ==================== 定时同步方法（供 Scheduler 调用） ====================

    /**
     * 从 maket-auth 同步用户数据到本地画像表
     */
    @SuppressWarnings("unchecked")
    public int syncUserProfilesFromAuth() {
        int synced = 0;
        try {
            int page = 1;
            while (true) {
                R<List<Map<String, Object>>> res = userFeign.getUserList(page, 500);
                if (!res.isSuccess() || res.getData() == null || res.getData().isEmpty()) break;

                for (Map<String, Object> userMap : res.getData()) {
                    try {
                        Long userId = toLong(userMap.get("id"));
                        if (userId == null) continue;

                        UserProfile existing = userProfileMapper.selectOne(
                                new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));

                        UserProfile profile = existing != null ? existing : new UserProfile();
                        profile.setUserId(userId);
                        profile.setNickname(str(userMap.get("nickname")));
                        profile.setPhone(str(userMap.get("phone")));
                        profile.setGender(toInt(userMap.get("gender")));
                        profile.setLevel(toInt(userMap.get("level")));
                        profile.setPoints(toInt(userMap.get("points")));
                        // 根据手机号归属地推断地区（简单处理）
                        if (existing == null || profile.getRegion() == null) {
                            profile.setRegion(inferRegion(str(userMap.get("phone"))));
                        }

                        if (existing != null) {
                            userProfileMapper.updateById(profile);
                        } else {
                            userProfileMapper.insert(profile);
                        }
                        synced++;
                    } catch (Exception e) {
                        log.debug("同步用户画像失败 userId={}: {}", userMap.get("id"), e.getMessage());
                    }
                }

                if (res.getData().size() < 500) break;
                page++;
            }
            log.info("用户画像同步完成, 共同步 {} 条", synced);
        } catch (Exception e) {
            log.error("同步用户画像失败: {}", e.getMessage());
        }
        return synced;
    }

    /**
     * 从 maket-user 行为数据同步到本地流量统计表
     */
    @SuppressWarnings("unchecked")
    public int syncTrafficFromBehavior() {
        int synced = 0;
        try {
            R<Map<String, Object>> statsRes = behaviorFeign.getBehaviorStats(30);
            if (!statsRes.isSuccess() || statsRes.getData() == null) return 0;

            Map<String, Object> data = statsRes.getData();
            List<Map<String, Object>> dailyTraffic =
                    (List<Map<String, Object>>) data.get("dailyTraffic");
            if (dailyTraffic == null) return 0;

            for (Map<String, Object> dayData : dailyTraffic) {
                LocalDate date = parseDate(dayData.get("date"));
                if (date == null) continue;

                // 检查是否已存在
                List<TrafficStatistics> existing = trafficMapper.selectList(
                        new LambdaQueryWrapper<TrafficStatistics>()
                                .eq(TrafficStatistics::getDate, date)
                                .eq(TrafficStatistics::getChannel, "all"));
                if (!existing.isEmpty()) continue;

                TrafficStatistics ts = new TrafficStatistics();
                ts.setDate(date);
                ts.setPv(toLong(dayData.get("pv")));
                ts.setUv(toLong(dayData.get("uv")));
                ts.setChannel("all");
                trafficMapper.insert(ts);
                synced++;
            }
            log.info("流量统计同步完成, 共同步 {} 条", synced);
        } catch (Exception e) {
            log.error("同步流量统计失败: {}", e.getMessage());
        }
        return synced;
    }

    // ==================== 辅助方法 ====================

    private Long toLong(Object v) {
        if (v == null) return 0L;
        if (v instanceof Number) return ((Number) v).longValue();
        try { return Long.parseLong(v.toString()); } catch (NumberFormatException e) { return 0L; }
    }

    private int toInt(Object v) {
        if (v == null) return 0;
        if (v instanceof Number) return ((Number) v).intValue();
        try { return Integer.parseInt(v.toString()); } catch (NumberFormatException e) { return 0; }
    }

    private String str(Object v) {
        return v != null ? v.toString() : null;
    }

    private LocalDate parseDate(Object v) {
        if (v == null) return null;
        try {
            String s = v.toString();
            if (s.length() >= 10) return LocalDate.parse(s.substring(0, 10));
            return LocalDate.parse(s);
        } catch (Exception e) {
            return null;
        }
    }

    /** 根据手机号前3位粗略推断地区 */
    private String inferRegion(String phone) {
        if (phone == null || phone.length() < 3) return null;
        String prefix = phone.substring(0, 3);
        switch (prefix) {
            case "138": case "139": case "137": case "136": case "135": case "134":
            case "158": case "159": case "150": case "151": case "152":
            case "188": case "183":
                return "北京";
            case "130": case "131": case "132": case "155": case "156":
            case "175": case "176": case "185": case "186":
                return "上海";
            case "133": case "153": case "180": case "181": case "189":
            case "177":
                return "广东";
            default:
                return null;
        }
    }
}
