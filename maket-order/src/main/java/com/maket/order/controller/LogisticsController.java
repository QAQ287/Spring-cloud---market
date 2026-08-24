package com.maket.order.controller;

import com.maket.order.entity.LogisticsInfo;
import com.maket.order.entity.LogisticsTrack;
import com.maket.order.service.LogisticsService;
import com.maket.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 物流控制器
 */
@Tag(name = "物流管理")
@RestController
@RequestMapping("/logistics")
@RequiredArgsConstructor
public class LogisticsController {

    private final LogisticsService logisticsService;

    @Operation(summary = "创建物流信息")
    @PostMapping("/create")
    public R<Void> createLogistics(
            @RequestParam("orderSn") String orderSn,
            @RequestParam("logisticsNo") String logisticsNo,
            @RequestParam("logisticsCompany") String logisticsCompany) {
        logisticsService.createLogistics(orderSn, logisticsNo, logisticsCompany);
        return R.ok();
    }

    @Operation(summary = "更新物流轨迹")
    @PostMapping("/track")
    public R<Void> addLogisticsTrack(
            @RequestParam("orderSn") String orderSn,
            @RequestParam("logisticsNo") String logisticsNo,
            @RequestParam("description") String description,
            @RequestParam("location") String location) {
        logisticsService.addLogisticsTrack(orderSn, logisticsNo, "update", description, location);
        return R.ok();
    }

    @Operation(summary = "模拟物流更新")
    @PostMapping("/simulate/{logisticsNo}")
    public R<Void> simulateLogistics(@PathVariable("logisticsNo") String logisticsNo) {
        logisticsService.simulateLogisticsUpdate(logisticsNo);
        return R.ok();
    }

    @Operation(summary = "获取物流信息")
    @GetMapping("/order/{orderSn}")
    public R<LogisticsInfo> getLogisticsByOrder(@PathVariable("orderSn") String orderSn) {
        return R.ok(logisticsService.getLogisticsByOrderSn(orderSn));
    }

    @Operation(summary = "获取物流轨迹")
    @GetMapping("/track/{orderSn}")
    public R<List<LogisticsTrack>> getLogisticsTrack(@PathVariable("orderSn") String orderSn) {
        return R.ok(logisticsService.getLogisticsTrack(orderSn));
    }

    @Operation(summary = "获取物流详情")
    @GetMapping("/detail/{orderSn}")
    public R<Map<String, Object>> getLogisticsDetail(@PathVariable("orderSn") String orderSn) {
        return R.ok(logisticsService.getLogisticsDetail(orderSn));
    }
}
