package com.maket.order.service;

import com.maket.order.entity.LogisticsInfo;
import com.maket.order.entity.LogisticsTrack;
import com.maket.order.mapper.LogisticsInfoMapper;
import com.maket.order.mapper.LogisticsTrackMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 物流服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LogisticsService {

    private final LogisticsInfoMapper logisticsInfoMapper;
    private final LogisticsTrackMapper logisticsTrackMapper;

    /**
     * 创建物流信息
     */
    @Transactional
    public void createLogistics(String orderSn, String logisticsNo, String logisticsCompany) {
        LogisticsInfo logistics = new LogisticsInfo();
        logistics.setOrderSn(orderSn);
        logistics.setLogisticsNo(logisticsNo);
        logistics.setLogisticsCompany(logisticsCompany);
        logistics.setLogisticsName(getLogisticsCompanyName(logisticsCompany));
        logistics.setStatus(0);
        logistics.setStatusDesc("待揽收");
        logistics.setCreateTime(LocalDateTime.now());
        logistics.setUpdateTime(LocalDateTime.now());
        int inserted = logisticsInfoMapper.insert(logistics);
        if (inserted <= 0) {
            throw new RuntimeException("创建物流信息失败");
        }
        log.info("创建物流信息: orderSn={}, logisticsNo={}", orderSn, logisticsNo);
    }

    /**
     * 更新物流状态
     */
    @Transactional
    public void updateLogisticsStatus(String logisticsNo, Integer status, String description) {
        LogisticsInfo logistics = logisticsInfoMapper.selectByLogisticsNo(logisticsNo);
        if (logistics != null) {
            logistics.setStatus(status);
            logistics.setStatusDesc(description);
            logistics.setUpdateTime(LocalDateTime.now());
            int updated = logisticsInfoMapper.updateById(logistics);
            if (updated <= 0) {
                throw new RuntimeException("更新物流状态失败");
            }
            log.info("更新物流状态: logisticsNo={}, status={}", logisticsNo, status);
        }
    }

    /**
     * 添加物流轨迹
     */
    @Transactional
    public void addLogisticsTrack(String orderSn, String logisticsNo, String status, String description, String location) {
        LogisticsTrack track = new LogisticsTrack();
        track.setOrderSn(orderSn);
        track.setLogisticsNo(logisticsNo);
        track.setStatus(status);
        track.setDescription(description);
        track.setLocation(location);
        track.setTrackTime(LocalDateTime.now());
        track.setCreateTime(LocalDateTime.now());
        int inserted = logisticsTrackMapper.insert(track);
        if (inserted <= 0) {
            throw new RuntimeException("添加物流轨迹失败");
        }

        // 更新物流主表状态
        updateLogisticsStatus(logisticsNo, getStatusByDesc(description), description);
        log.info("添加物流轨迹: logisticsNo={}, description={}", logisticsNo, description);
    }

    /**
     * 模拟物流状态更新（实际应对接物流API）
     */
    public void simulateLogisticsUpdate(String logisticsNo) {
        LogisticsInfo logistics = logisticsInfoMapper.selectByLogisticsNo(logisticsNo);
        if (logistics != null) {
            int currentStatus = logistics.getStatus();
            if (currentStatus < 4) {
                String[] statusDescs = {"已揽收", "运输中", "派送中", "已签收"};
                String[] locations = {"发货地", "中转站", "配送站", "收货地址"};
                String description = statusDescs[currentStatus];
                String location = locations[currentStatus];
                
                addLogisticsTrack(logistics.getOrderSn(), logisticsNo, "update", description, location);
            }
        }
    }

    /**
     * 获取物流信息
     */
    public LogisticsInfo getLogisticsByOrderSn(String orderSn) {
        return logisticsInfoMapper.selectByOrderSn(orderSn);
    }

    /**
     * 获取物流轨迹
     */
    public List<LogisticsTrack> getLogisticsTrack(String orderSn) {
        return logisticsTrackMapper.selectByOrderSn(orderSn);
    }

    /**
     * 获取物流详情（包含轨迹）
     */
    public Map<String, Object> getLogisticsDetail(String orderSn) {
        Map<String, Object> result = new HashMap<>();
        LogisticsInfo logistics = logisticsInfoMapper.selectByOrderSn(orderSn);
        if (logistics != null) {
            result.put("logistics", logistics);
            result.put("tracks", logisticsTrackMapper.selectByOrderSn(orderSn));
        }
        return result;
    }

    /**
     * 根据物流公司代码获取名称
     */
    private String getLogisticsCompanyName(String code) {
        Map<String, String> companyMap = new HashMap<>();
        companyMap.put("SF", "顺丰速运");
        companyMap.put("YTO", "圆通速递");
        companyMap.put("ZTO", "中通快递");
        companyMap.put("STO", "申通快递");
        companyMap.put("YD", "韵达快递");
        companyMap.put("EMS", "中国邮政");
        return companyMap.getOrDefault(code, code);
    }

    /**
     * 根据描述获取状态码
     */
    private Integer getStatusByDesc(String description) {
        if (description.contains("揽收")) return 1;
        if (description.contains("运输")) return 2;
        if (description.contains("派送")) return 3;
        if (description.contains("签收")) return 4;
        return 0;
    }
}