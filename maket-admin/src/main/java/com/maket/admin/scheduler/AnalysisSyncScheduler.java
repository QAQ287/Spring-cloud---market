package com.maket.admin.scheduler;

import com.maket.admin.service.AnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 分析数据定时同步器
 * <p>
 * - 用户画像：每小时从 maket-auth 同步用户数据到本地 t_user_profile
 * - 流量统计：每小时从 maket-user 行为埋点同步到本地 t_traffic_statistics
 * <p>
 * 这样分析页面始终展示的是相对实时的真实数据，而非假种子数据。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnalysisSyncScheduler {

    private final AnalysisService analysisService;

    /**
     * 每小时整点过5分执行：同步用户画像
     */
    @Scheduled(cron = "0 5 * * * ?")
    public void syncUserProfiles() {
        log.info("[定时任务] 开始同步用户画像...");
        try {
            int count = analysisService.syncUserProfilesFromAuth();
            log.info("[定时任务] 用户画像同步完成: {} 条", count);
        } catch (Exception e) {
            log.error("[定时任务] 用户画像同步失败", e);
        }
    }

    /**
     * 每小时整点过10分执行：同步流量统计
     */
    @Scheduled(cron = "0 10 * * * ?")
    public void syncTrafficStatistics() {
        log.info("[定时任务] 开始同步流量统计...");
        try {
            int count = analysisService.syncTrafficFromBehavior();
            log.info("[定时任务] 流量统计同步完成: {} 条", count);
        } catch (Exception e) {
            log.error("[定时任务] 流量统计同步失败", e);
        }
    }
}
