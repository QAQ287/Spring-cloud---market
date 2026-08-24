package com.maket.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.user.dto.BehaviorRecordDTO;
import com.maket.user.entity.UserBehavior;
import com.maket.user.feign.ProductFeign;
import com.maket.user.mapper.UserBehaviorMapper;
import com.maket.user.vo.BrowseHistoryVO;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户行为分析服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserBehaviorService {

    private final UserBehaviorMapper behaviorMapper;
    private final ProductFeign productFeign;

    /**
     * 记录用户行为（含商品快照）
     */
    @Transactional(rollbackFor = Exception.class)
    public void recordBehavior(Long userId, BehaviorRecordDTO dto, String ip, String userAgent) {
        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(userId);
        behavior.setBehaviorType(dto.getBehaviorType());
        behavior.setTargetId(dto.getTargetId());
        behavior.setTargetType(dto.getTargetType());
        behavior.setPageUrl(dto.getPageUrl());
        behavior.setReferrer(dto.getReferrer());
        behavior.setIp(ip);
        behavior.setUserAgent(userAgent);
        behavior.setBehaviorTime(LocalDateTime.now());
        behavior.setCreateTime(LocalDateTime.now());

        // 浏览商品时，通过Feign查商品信息存快照
        if (dto.getBehaviorType() != null && dto.getBehaviorType() == 0
                && dto.getTargetType() != null && dto.getTargetType() == 0
                && dto.getTargetId() != null) {
            try {
                R<Map<String, Object>> res = productFeign.getProductDetail(dto.getTargetId());
                if (res != null && res.getData() != null) {
                    Map<String, Object> data = res.getData();
                    behavior.setTargetName((String) data.get("name"));
                    behavior.setTargetImage((String) data.get("mainImage"));
                    Object priceObj = data.get("price");
                    if (priceObj != null) {
                        behavior.setTargetPrice(new BigDecimal(priceObj.toString()));
                    }
                }
            } catch (Exception e) {
                log.warn("Feign调用商品服务失败, productId={}", dto.getTargetId(), e);
                // 降级：商品信息为空，不阻断行为记录
            }
        }

        behaviorMapper.insert(behavior);
    }

    /**
     * 获取用户行为列表
     */
    public List<UserBehavior> getUserBehaviors(Long userId) {
        return behaviorMapper.selectByUserId(userId);
    }

    /**
     * 获取行为统计
     */
    public Map<String, Object> getBehaviorStats(int days) {
        LocalDateTime startTime = LocalDateTime.now().minusDays(days);
        Map<String, Object> result = new HashMap<>();

        // 行为类型统计
        List<Map<String, Object>> behaviorCounts = behaviorMapper.countByBehaviorType(startTime);
        result.put("behaviorCounts", behaviorCounts);

        // 热门商品/活动
        List<Map<String, Object>> topViewed = behaviorMapper.getTopViewed(startTime);
        result.put("topViewed", topViewed);

        // UV/PV统计
        long uv = behaviorMapper.countUV(startTime);
        long pv = behaviorMapper.countPV(startTime);
        result.put("uv", uv);
        result.put("pv", pv);
        result.put("avgVisit", pv > 0 ? (double) pv / uv : 0);

        // 每日流量
        List<Map<String, Object>> dailyTraffic = behaviorMapper.getDailyTraffic(startTime);
        result.put("dailyTraffic", dailyTraffic);

        return result;
    }

    /**
     * 获取今日流量统计
     */
    public Map<String, Object> getTodayTraffic() {
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        Map<String, Object> result = new HashMap<>();

        long uv = behaviorMapper.countUV(todayStart);
        long pv = behaviorMapper.countPV(todayStart);

        result.put("uv", uv);
        result.put("pv", pv);
        result.put("date", LocalDate.now().toString());

        return result;
    }

    /**
     * 获取用户行为画像
     */
    public Map<String, Object> getUserProfile(Long userId) {
        Map<String, Object> result = new HashMap<>();
        LocalDateTime startTime = LocalDateTime.now().minusDays(30);

        // 获取用户最近30天行为
        List<UserBehavior> behaviors = behaviorMapper.selectByUserId(userId);

        // 统计行为分布
        Map<String, Long> behaviorDistribution = new HashMap<>();
        for (UserBehavior behavior : behaviors) {
            behaviorDistribution.merge(String.valueOf(behavior.getBehaviorType()), 1L, Long::sum);
        }
        result.put("behaviorDistribution", behaviorDistribution);

        // 获取浏览最多的商品/活动
        result.put("topInterests", behaviorMapper.getTopViewed(startTime));

        return result;
    }

    // ==================== 浏览历史相关方法 ====================

    /**
     * 获取浏览历史
     *
     * @param userId 用户ID
     * @param page   页码
     * @param size   每页大小
     * @return 分页浏览历史
     */
    public PageResult<BrowseHistoryVO> getBrowseHistory(Long userId, Integer page, Integer size) {
        Page<UserBehavior> behaviorPage = new Page<>(page, size);
        LambdaQueryWrapper<UserBehavior> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserBehavior::getUserId, userId)
                .eq(UserBehavior::getBehaviorType, 0)
                .eq(UserBehavior::getTargetType, 0)
                .orderByDesc(UserBehavior::getBehaviorTime);

        Page<UserBehavior> result = behaviorMapper.selectPage(behaviorPage, wrapper);

        // 转换为VO（直接用快照字段，无需调Feign）
        List<BrowseHistoryVO> voList = result.getRecords().stream()
                .map(b -> {
                    BrowseHistoryVO vo = new BrowseHistoryVO();
                    vo.setId(b.getId());
                    vo.setProductId(b.getTargetId());
                    vo.setCreateTime(b.getBehaviorTime());
                    vo.setProductName(b.getTargetName());
                    vo.setProductImage(b.getTargetImage());
                    vo.setProductPrice(b.getTargetPrice());
                    return vo;
                })
                .collect(Collectors.toList());

        PageResult<BrowseHistoryVO> pageResult = new PageResult<>();
        pageResult.setRecords(voList);
        pageResult.setTotal(result.getTotal());
        pageResult.setPages(result.getPages());
        pageResult.setCurrent(result.getCurrent());
        pageResult.setSize(result.getSize());
        return pageResult;
    }

    /**
     * 删除单条浏览记录
     *
     * @param userId 用户ID
     * @param id     记录ID
     */
    public void deleteBrowseHistoryItem(Long userId, Long id) {
        behaviorMapper.delete(new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getId, id)
                .eq(UserBehavior::getUserId, userId));
    }

    /**
     * 清空浏览历史
     *
     * @param userId 用户ID
     */
    public void clearBrowseHistory(Long userId) {
        behaviorMapper.delete(new LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getUserId, userId)
                .eq(UserBehavior::getBehaviorType, 0));
    }
}