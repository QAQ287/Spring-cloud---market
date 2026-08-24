package com.maket.store.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.maket.common.result.PageResult;
import com.maket.common.result.R;
import com.maket.common.utils.UserContext;
import com.maket.store.entity.StoreBill;
import com.maket.store.entity.StoreBillItem;
import com.maket.store.feign.OrderFeign;
import com.maket.store.mapper.StoreBillItemMapper;
import com.maket.store.mapper.StoreBillMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 商家对账服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BillService {

    private final StoreBillMapper billMapper;
    private final StoreBillItemMapper billItemMapper;
    private final OrderFeign orderFeign;

    /** 平台服务费率 2% */
    private static final BigDecimal PLATFORM_FEE_RATE = new BigDecimal("0.02");
    /** 佣金率 5% */
    private static final BigDecimal COMMISSION_RATE = new BigDecimal("0.05");

    /**
     * 生成商家日结账单
     */
    @Transactional
    public StoreBill generateDailyBill(Long storeId) {
        LocalDate today = LocalDate.now();
        return generateBill(storeId, today.minusDays(1), today.minusDays(1), 0);
    }

    /**
     * 生成商家周结账单
     */
    @Transactional
    public StoreBill generateWeeklyBill(Long storeId) {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(today.getDayOfWeek().getValue());
        LocalDate weekEnd = weekStart.plusDays(6);
        return generateBill(storeId, weekStart, weekEnd, 1);
    }

    /**
     * 生成商家月结账单
     */
    @Transactional
    public StoreBill generateMonthlyBill(Long storeId) {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = monthStart.plusMonths(1).minusDays(1);
        return generateBill(storeId, monthStart, monthEnd, 2);
    }

    /**
     * 生成账单核心方法
     */
    @Transactional
    public StoreBill generateBill(Long storeId, LocalDate startDate, LocalDate endDate, int billType) {
        // 检查是否已存在相同周期的账单
        StoreBill existingBill = billMapper.selectOne(
                new LambdaQueryWrapper<StoreBill>()
                        .eq(StoreBill::getStoreId, storeId)
                        .eq(StoreBill::getBillType, billType)
                        .eq(StoreBill::getBillStartDate, startDate.atStartOfDay())
                        .eq(StoreBill::getBillEndDate, endDate.atTime(LocalTime.MAX)));

        if (existingBill != null) {
            log.warn("账单已存在: storeId={}, billType={}, startDate={}", storeId, billType, startDate);
            return existingBill;
        }

        // 通过 Feign 调用订单服务获取该店铺在指定周期内的订单汇总数据
        BigDecimal totalOrderAmount;
        BigDecimal totalRefundAmount;
        long orderCount = 0L;
        try {
            String startTime = startDate.atStartOfDay().toString();
            String endTime = endDate.atTime(LocalTime.MAX).toString();
            R<Map<String, Object>> summaryRes = orderFeign.getStoreSummaryByDateRange(storeId, startTime, endTime);
            if (summaryRes != null && summaryRes.getData() != null) {
                Map<String, Object> data = summaryRes.getData();
                totalOrderAmount = toBigDecimal(data.get("totalOrderAmount"));
                totalRefundAmount = toBigDecimal(data.get("totalRefundAmount"));
                Object cnt = data.get("orderCount");
                if (cnt instanceof Number) {
                    orderCount = ((Number) cnt).longValue();
                }
            } else {
                log.warn("订单服务返回空数据: storeId={}, startDate={}", storeId, startDate);
                totalOrderAmount = BigDecimal.ZERO;
                totalRefundAmount = BigDecimal.ZERO;
            }
        } catch (Exception e) {
            log.error("调用订单服务获取账单汇总失败: storeId={}, startDate={}, err={}", storeId, startDate, e.getMessage());
            totalOrderAmount = BigDecimal.ZERO;
            totalRefundAmount = BigDecimal.ZERO;
        }

        // 平台服务费 = 订单金额 * 2%
        BigDecimal platformFee = totalOrderAmount.multiply(PLATFORM_FEE_RATE).setScale(2, RoundingMode.HALF_UP);
        // 佣金 = 订单金额 * 5%
        BigDecimal commission = totalOrderAmount.multiply(COMMISSION_RATE).setScale(2, RoundingMode.HALF_UP);

        // 计算结算金额 = 订单总金额 - 退款总金额 - 平台服务费 - 佣金
        BigDecimal settlementAmount = totalOrderAmount.subtract(totalRefundAmount)
                .subtract(platformFee).subtract(commission)
                .setScale(2, RoundingMode.HALF_UP);

        // 创建账单
        StoreBill bill = new StoreBill();
        bill.setStoreId(storeId);
        bill.setBillNo(generateBillNo(storeId, billType));
        bill.setBillType(billType);
        bill.setBillStartDate(startDate.atStartOfDay());
        bill.setBillEndDate(endDate.atTime(LocalTime.MAX));
        bill.setTotalOrderAmount(totalOrderAmount);
        bill.setTotalRefundAmount(totalRefundAmount);
        bill.setPlatformFee(platformFee);
        bill.setCommission(commission);
        bill.setSettlementAmount(settlementAmount);
        bill.setStatus(0); // 待结算
        billMapper.insert(bill);

        log.info("生成账单成功: billNo={}, storeId={}, orderCount={}, settlementAmount={}",
                bill.getBillNo(), storeId, orderCount, settlementAmount);

        return bill;
    }

    /**
     * 结算账单
     */
    @Transactional
    public void settleBill(Long billId) {
        StoreBill bill = billMapper.selectById(billId);
        if (bill == null) {
            throw new RuntimeException("账单不存在");
        }
        // 校验账单归属当前商家
        Long currentStoreId = com.maket.common.utils.UserContext.getStoreId();
        if (currentStoreId != null && !currentStoreId.equals(bill.getStoreId())) {
            throw new RuntimeException("无权操作该账单");
        }
        if (bill.getStatus() != 0) {
            throw new RuntimeException("账单状态不允许结算");
        }

        // 更新状态为已结算
        bill.setStatus(1);
        bill.setSettlementTime(LocalDateTime.now());
        billMapper.updateById(bill);

        log.info("账单已结算: billNo={}", bill.getBillNo());
    }

    /**
     * 获取商家账单列表
     */
    public PageResult<StoreBill> getStoreBillList(Long storeId, Integer billType, int page, int size) {
        Page<StoreBill> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<StoreBill> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StoreBill::getStoreId, storeId);
        if (billType != null) {
            wrapper.eq(StoreBill::getBillType, billType);
        }
        wrapper.orderByDesc(StoreBill::getCreateTime);

        Page<StoreBill> result = billMapper.selectPage(pageObj, wrapper);
        return PageResult.of(result);
    }

    /**
     * 获取账单详情
     */
    public StoreBill getBillDetail(Long billId) {
        StoreBill bill = billMapper.selectById(billId);
        if (bill == null) {
            return null;
        }
        // 校验账单归属当前商家
        Long currentStoreId = com.maket.common.utils.UserContext.getStoreId();
        if (currentStoreId != null && !currentStoreId.equals(bill.getStoreId())) {
            throw new RuntimeException("无权查看该账单");
        }
        return bill;
    }

    /**
     * 获取账单明细
     */
    public List<StoreBillItem> getBillItems(Long billId) {
        // 校验账单归属当前商家
        StoreBill bill = billMapper.selectById(billId);
        if (bill == null) {
            return List.of();
        }
        Long currentStoreId = com.maket.common.utils.UserContext.getStoreId();
        if (currentStoreId != null && !currentStoreId.equals(bill.getStoreId())) {
            throw new RuntimeException("无权查看该账单");
        }
        return billItemMapper.selectByBillId(billId);
    }

    /**
     * 生成账单编号
     */
    private String generateBillNo(Long storeId, int billType) {
        String typePrefix = switch (billType) {
            case 0 -> "DR"; // 日结
            case 1 -> "WR"; // 周结
            case 2 -> "MR"; // 月结
            default -> "BILL";
        };
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return String.format("%s%s%06d", typePrefix, dateStr, storeId);
    }

    /**
     * 将 Object 安全转换为 BigDecimal
     */
    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number) {
            return new BigDecimal(((Number) value).toString());
        }
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}