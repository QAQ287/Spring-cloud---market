package com.maket.admin.service;

import com.maket.admin.feign.MarketingFeign;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 活动聚合管理服务
 * 聚合所有7种营销活动类型的数据，统一对外提供查询能力
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityService {

    private final MarketingFeign marketingFeign;

    private static final Set<String> ALL_ACTIVITY_TYPES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "coupon", "seckill", "group_buy", "presale", "full_reduction", "combo", "distribution")));

    /**
     * 活动聚合列表查询
     *
     * @param page    页码
     * @param size    每页大小
     * @param keyword 关键词（匹配 activityType / name）
     * @param type    活动类型筛选（null=全部）
     * @param status  状态筛选 pending/running/ended（null=全部）
     */
    public PageResult<ActivityVO> getActivityList(int page, int size, String keyword, String type, String status) {
        // 1. 确定需要查询的活动类型
        Set<String> typesToQuery;
        if (type != null && !type.isEmpty()) {
            typesToQuery = new HashSet<>();
            typesToQuery.add(type);
        } else {
            typesToQuery = ALL_ACTIVITY_TYPES;
        }

        // 2. 并行调用各Feign方法，收集结果
        List<CompletableFuture<List<ActivityVO>>> futures = new ArrayList<>();

        if (typesToQuery.contains("coupon")) {
            futures.add(CompletableFuture.supplyAsync(() -> fetchCoupons()));
        }
        if (typesToQuery.contains("seckill")) {
            futures.add(CompletableFuture.supplyAsync(() -> fetchSeckills()));
        }
        if (typesToQuery.contains("group_buy")) {
            futures.add(CompletableFuture.supplyAsync(() -> fetchGroupBuys()));
        }
        if (typesToQuery.contains("presale")) {
            futures.add(CompletableFuture.supplyAsync(() -> fetchPresales()));
        }
        if (typesToQuery.contains("full_reduction")) {
            futures.add(CompletableFuture.supplyAsync(() -> fetchFullReductions()));
        }
        if (typesToQuery.contains("combo")) {
            futures.add(CompletableFuture.supplyAsync(() -> fetchCombos()));
        }
        if (typesToQuery.contains("distribution")) {
            futures.add(CompletableFuture.supplyAsync(() -> fetchDistributions()));
        }

        // 等待所有异步任务完成
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        // 3. 收集所有活动
        List<ActivityVO> allActivities = futures.stream()
                .flatMap(f -> f.join().stream())
                .collect(Collectors.toList());

        // 4. 关键词筛选
        if (keyword != null && !keyword.isEmpty()) {
            String kw = keyword.toLowerCase();
            allActivities = allActivities.stream()
                    .filter(vo -> vo.getActivityType().toLowerCase().contains(kw)
                            || (vo.getName() != null && vo.getName().toLowerCase().contains(kw)))
                    .collect(Collectors.toList());
        }

        // 5. 状态筛选
        if (status != null && !status.isEmpty()) {
            allActivities = allActivities.stream()
                    .filter(vo -> status.equals(vo.getStatus()))
                    .collect(Collectors.toList());
        }

        // 6. 按 startTime 降序排序
        allActivities.sort((a, b) -> {
            String sa = a.getStartTime() != null ? a.getStartTime() : "";
            String sb = b.getStartTime() != null ? b.getStartTime() : "";
            return sb.compareTo(sa);
        });

        // 7. 手动分页
        int total = allActivities.size();
        int fromIndex = (page - 1) * size;
        if (fromIndex >= total) {
            fromIndex = 0;
        }
        int toIndex = Math.min(fromIndex + size, total);
        List<ActivityVO> pageRecords = allActivities.subList(fromIndex, toIndex);

        int pages = (int) Math.ceil((double) total / size);

        PageResult<ActivityVO> result = new PageResult<>();
        result.setTotal(total);
        result.setPages(pages);
        result.setCurrent(page);
        result.setSize(size);
        result.setRecords(pageRecords);
        return result;
    }

    // ==================== 各活动类型获取方法 ====================

    private List<ActivityVO> fetchCoupons() {
        try {
            R<PageResult<Map<String, Object>>> r = marketingFeign.getCouponList(1, 1000);
            if (!r.isSuccess() || r.getData() == null || r.getData().getRecords() == null) {
                return Collections.emptyList();
            }
            return r.getData().getRecords().stream()
                    .map(this::mapCoupon)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("获取优惠券活动列表失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<ActivityVO> fetchSeckills() {
        try {
            R<PageResult<Map<String, Object>>> r = marketingFeign.getSeckillList(1, 1000);
            if (!r.isSuccess() || r.getData() == null || r.getData().getRecords() == null) {
                return Collections.emptyList();
            }
            return r.getData().getRecords().stream()
                    .map(this::mapSeckill)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("获取秒杀活动列表失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<ActivityVO> fetchGroupBuys() {
        try {
            R<PageResult<Map<String, Object>>> r = marketingFeign.getGroupBuyList(1, 1000);
            if (!r.isSuccess() || r.getData() == null || r.getData().getRecords() == null) {
                return Collections.emptyList();
            }
            return r.getData().getRecords().stream()
                    .map(this::mapGroupBuy)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("获取拼团活动列表失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<ActivityVO> fetchPresales() {
        try {
            R<PageResult<Map<String, Object>>> r = marketingFeign.getPresaleList(1, 1000);
            if (!r.isSuccess() || r.getData() == null || r.getData().getRecords() == null) {
                return Collections.emptyList();
            }
            return r.getData().getRecords().stream()
                    .map(this::mapPresale)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("获取预售活动列表失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<ActivityVO> fetchFullReductions() {
        try {
            R<PageResult<Map<String, Object>>> r = marketingFeign.getFullReductionList(1, 1000);
            if (!r.isSuccess() || r.getData() == null || r.getData().getRecords() == null) {
                return Collections.emptyList();
            }
            return r.getData().getRecords().stream()
                    .map(this::mapFullReduction)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("获取满减活动列表失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<ActivityVO> fetchCombos() {
        try {
            R<PageResult<Map<String, Object>>> r = marketingFeign.getComboList(1, 1000);
            if (!r.isSuccess() || r.getData() == null || r.getData().getRecords() == null) {
                return Collections.emptyList();
            }
            return r.getData().getRecords().stream()
                    .map(this::mapCombo)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("获取套餐活动列表失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<ActivityVO> fetchDistributions() {
        try {
            R<PageResult<Map<String, Object>>> r = marketingFeign.getDistributionList(1, 1000);
            if (!r.isSuccess() || r.getData() == null || r.getData().getRecords() == null) {
                return Collections.emptyList();
            }
            return r.getData().getRecords().stream()
                    .map(this::mapDistribution)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("获取分销活动列表失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    // ==================== 字段映射方法 ====================

    private ActivityVO mapCoupon(Map<String, Object> item) {
        Long id = toLong(item.get("id"));
        String name = toString(item.get("name"));
        String startTime = toString(item.get("startTime"));
        String endTime = toString(item.get("endTime"));
        String status = mapCouponStatus(item.get("status"));
        String description = toString(item.get("description"));
        return new ActivityVO(id, "coupon", name, status, startTime, endTime, description);
    }

    private ActivityVO mapSeckill(Map<String, Object> item) {
        Long id = toLong(item.get("id"));
        String name = toString(item.get("name"));
        String startTime = toString(item.get("startTime"));
        String endTime = toString(item.get("endTime"));
        String status = mapSeckillGroupBuyStatus(item.get("status"));
        String description = toString(item.get("description"));
        return new ActivityVO(id, "seckill", name, status, startTime, endTime, description);
    }

    private ActivityVO mapGroupBuy(Map<String, Object> item) {
        Long id = toLong(item.get("id"));
        String name = toString(item.get("name"));
        String startTime = toString(item.get("startTime"));
        String endTime = toString(item.get("endTime"));
        String status = mapSeckillGroupBuyStatus(item.get("status"));
        String description = toString(item.get("description"));
        return new ActivityVO(id, "group_buy", name, status, startTime, endTime, description);
    }

    private ActivityVO mapPresale(Map<String, Object> item) {
        Long id = toLong(item.get("id"));
        String name = toString(item.get("activityName"));
        String startTime = toString(item.get("presaleStartTime"));
        String endTime = toString(item.get("presaleEndTime"));
        String status = determineStatusByTime(item.get("status"), startTime, endTime);
        String description = toString(item.get("remark"));
        return new ActivityVO(id, "presale", name, status, startTime, endTime, description);
    }

    private ActivityVO mapFullReduction(Map<String, Object> item) {
        Long id = toLong(item.get("id"));
        String name = toString(item.get("name"));
        String startTime = toString(item.get("startTime"));
        String endTime = toString(item.get("endTime"));
        String status = determineStatusByTime(item.get("status"), startTime, endTime);
        String description = toString(item.get("description"));
        return new ActivityVO(id, "full_reduction", name, status, startTime, endTime, description);
    }

    private ActivityVO mapCombo(Map<String, Object> item) {
        Long id = toLong(item.get("id"));
        String name = toString(item.get("activityName"));
        String startTime = toString(item.get("startTime"));
        String endTime = toString(item.get("endTime"));
        String status = determineStatusByTime(item.get("status"), startTime, endTime);
        String description = toString(item.get("remark"));
        return new ActivityVO(id, "combo", name, status, startTime, endTime, description);
    }

    private ActivityVO mapDistribution(Map<String, Object> item) {
        Long id = toLong(item.get("id"));
        String name = toString(item.get("activityName"));
        String startTime = toString(item.get("startTime"));
        String endTime = toString(item.get("endTime"));
        String status = determineStatusByTime(item.get("status"), startTime, endTime);
        String description = toString(item.get("remark"));
        return new ActivityVO(id, "distribution", name, status, startTime, endTime, description);
    }

    // ==================== 状态映射工具方法 ====================

    /**
     * 优惠券状态映射: 1→running, 0→ended
     */
    private String mapCouponStatus(Object statusObj) {
        if (statusObj == null) return "ended";
        int status = toInt(statusObj);
        return status == 1 ? "running" : "ended";
    }

    /**
     * 秒杀/拼团状态映射: 1→running, 0→pending, 2→ended
     */
    private String mapSeckillGroupBuyStatus(Object statusObj) {
        if (statusObj == null) return "pending";
        int status = toInt(statusObj);
        if (status == 1) return "running";
        if (status == 2) return "ended";
        return "pending";
    }

    /**
     * 通用状态判定（基于时间 + 实体status）
     */
    private String determineStatusByTime(Object statusObj, String startTimeStr, String endTimeStr) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = parseDateTime(startTimeStr);
        LocalDateTime endTime = parseDateTime(endTimeStr);

        // 如果实体状态明确禁用
        if (statusObj != null && toInt(statusObj) == 0) {
            return "ended";
        }

        if (startTime != null && now.isBefore(startTime)) {
            return "pending";
        }
        if (endTime != null && now.isAfter(endTime)) {
            return "ended";
        }
        return "running";
    }

    // ==================== 基础类型转换 ====================

    private Long toLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).longValue();
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int toInt(Object value) {
        if (value == null) return 0;
        if (value instanceof Number) return ((Number) value).intValue();
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String toString(Object value) {
        return value != null ? value.toString() : null;
    }

    private LocalDateTime parseDateTime(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        try {
            String cleaned = dateStr.replace(" ", "T");
            if (cleaned.length() == 16) {
                cleaned += ":00";
            }
            return LocalDateTime.parse(cleaned);
        } catch (Exception e) {
            log.debug("日期解析失败: {}", dateStr);
            return null;
        }
    }

    // ==================== 活动创建/状态管理 ====================

    /**
     * 由运营后台创建活动（转发到对应营销服务）
     */
    public Map<String, Object> createActivity(String activityType, Map<String, Object> params) {
        try {
            R<?> result;
            switch (activityType) {
                case "coupon":
                    result = marketingFeign.createCoupon(params);
                    break;
                case "seckill":
                    result = marketingFeign.createSeckill(params);
                    break;
                case "group_buy":
                    result = marketingFeign.createGroupBuy(params);
                    break;
                case "presale":
                    result = marketingFeign.createPresale(params);
                    break;
                case "full_reduction":
                    result = marketingFeign.createFullReduction(params);
                    break;
                case "combo":
                    Map<String, Object> comboBody = new HashMap<>();
                    if (params != null && params.containsKey("combo")) {
                        comboBody.putAll(params);
                    } else {
                        comboBody.put("combo", params);
                        comboBody.put("products", params == null ? java.util.List.of() : params.get("products"));
                    }
                    result = marketingFeign.createCombo(comboBody);
                    break;
                case "distribution":
                    result = marketingFeign.createDistribution(params);
                    break;
                default:
                    throw new IllegalArgumentException("不支持的活动类型: " + activityType);
            }
            Map<String, Object> response = new HashMap<>();
            response.put("success", result.isSuccess());
            response.put("data", result.getData());
            return response;
        } catch (Exception e) {
            log.error("创建活动失败 type={}: {}", activityType, e.getMessage());
            throw new RuntimeException("创建活动失败: " + e.getMessage());
        }
    }

    /**
     * 更新活动状态
     */
    public void updateActivityStatus(Long id, String activityType, String status) {
        try {
            switch (activityType) {
                case "coupon":
                    marketingFeign.updateCouponStatus(id, toStatusCode(activityType, status));
                    break;
                case "seckill":
                    marketingFeign.updateSeckillStatus(id, toStatusCode(activityType, status));
                    break;
                case "group_buy":
                    marketingFeign.updateGroupBuyStatus(id, toStatusCode(activityType, status));
                    break;
                case "presale":
                    marketingFeign.updatePresaleStatus(id, toStatusCode(activityType, status));
                    break;
                case "full_reduction":
                    marketingFeign.updateFullReductionStatus(id, toStatusCode(activityType, status));
                    break;
                case "combo":
                    marketingFeign.updateComboStatus(id, toStatusCode(activityType, status));
                    break;
                case "distribution":
                    marketingFeign.updateDistributionStatus(id, toStatusCode(activityType, status));
                    break;
                default:
                    throw new IllegalArgumentException("不支持的活动类型: " + activityType);
            }
        } catch (Exception e) {
            log.error("更新活动状态失败 id={} type={}: {}", id, activityType, e.getMessage());
            throw new RuntimeException("更新活动状态失败: " + e.getMessage());
        }
    }

    private Integer toStatusCode(String activityType, String status) {
        if ("running".equals(status)) {
            return 1;
        }
        if ("pending".equals(status)) {
            return 0;
        }
        if ("ended".equals(status)) {
            return "coupon".equals(activityType) ? 0 : 2;
        }
        try {
            return Integer.valueOf(status);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("无效的活动状态");
        }
    }

    // ==================== 内部VO ====================

    @Data
    @AllArgsConstructor
    public static class ActivityVO {
        private Long id;
        private String activityType;
        private String name;
        private String status;
        private String startTime;
        private String endTime;
        private String description;
    }
}
