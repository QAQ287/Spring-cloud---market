package com.maket.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maket.order.entity.Order;
import com.maket.order.entity.OrderHistory;
import com.maket.order.entity.OrderItem;
import com.maket.order.entity.OrderItemHistory;
import com.maket.order.mapper.OrderHistoryMapper;
import com.maket.order.mapper.OrderItemHistoryMapper;
import com.maket.order.mapper.OrderItemMapper;
import com.maket.order.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单归档服务
 *
 * <p>归档策略：将已完结（status=3）或已取消（status=4）且超过保留期（默认 90 天）的订单
 * 从 t_order / t_order_item 迁移到 t_order_history / t_order_item_history，并从原表删除。</p>
 *
 * <p>定时触发：每天凌晨 2:30 执行一次。也可通过 HTTP 接口手动触发。</p>
 *
 * <p>归档意义：</p>
 * <ol>
 *   <li>减小 t_order 数据规模，保持索引命中率，避免单表数据量超过千万级后的查询性能衰减</li>
 *   <li>历史订单查询走归档表（只读），主表压力更低</li>
 *   <li>为后续 ShardingSphere 分库分表降低迁移成本</li>
 * </ol>
 *
 * <p>注：本服务作为高并发优化的容量治理预案，默认开启（cron 默认有效）；
 * 如需关闭，将 application.yml 中的 maket.order.archive.enabled 设置为 false。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderArchiveService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderHistoryMapper orderHistoryMapper;
    private final OrderItemHistoryMapper orderItemHistoryMapper;

    /**
     * 归档保留期（天）：超过该天数未活跃的完结/取消订单将被归档。
     * 默认 90 天，可通过 maket.order.archive.after-days 覆盖。
     */
    @Value("${maket.order.archive.after-days:90}")
    private int archiveAfterDays;

    /**
     * 单批次处理的最大订单数（避免长事务、锁表）。
     * 默认 500，可通过 maket.order.archive.batch-size 覆盖。
     */
    @Value("${maket.order.archive.batch-size:500}")
    private int batchSize;

    /**
     * 定时归档：每天凌晨 2:30 执行。
     * cron 含义：秒 分 时 日 月 周
     */
    @Scheduled(cron = "${maket.order.archive.cron:0 30 2 * * ?}")
    public void scheduledArchive() {
        archiveExpiredOrders();
    }

    /**
     * 归档已过期的完结/取消订单。
     *
     * @return 归档的订单数
     */
    public int archiveExpiredOrders() {
        int totalArchived = 0;
        LocalDateTime cutoff = LocalDateTime.now().minusDays(archiveAfterDays);
        log.info("[订单归档] 开始执行，归档阈值：{} 天前（即 {} 之前完结/取消的订单）", archiveAfterDays, cutoff);

        while (true) {
            int archived = archiveBatch(cutoff);
            if (archived == 0) {
                break;
            }
            totalArchived += archived;
            log.info("[订单归档] 本批次归档 {} 单，累计 {} 单", archived, totalArchived);
        }

        log.info("[订单归档] 执行完成，本次共归档 {} 单", totalArchived);
        return totalArchived;
    }

    /**
     * 归档一批订单（基于 complete_time 或 cancel_time 早于 cutoff 的订单）。
     * 单批最多 batchSize 单，避免长事务。
     *
     * @return 本批次归档的订单数
     */
    @Transactional(rollbackFor = Exception.class)
    public int archiveBatch(LocalDateTime cutoff) {
        // 1. 查询待归档订单（已完结 status=3 或已取消 status=4，且完结/取消时间早于 cutoff）
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Order::getStatus, 3, 4)
                .and(w -> w.lt(Order::getCompleteTime, cutoff)
                        .or().lt(Order::getCancelTime, cutoff))
                .orderByAsc(Order::getId)
                .last("LIMIT " + batchSize);
        List<Order> orders = orderMapper.selectList(wrapper);
        if (orders.isEmpty()) {
            return 0;
        }

        List<Long> orderIds = new ArrayList<>(orders.size());
        LocalDateTime archiveTime = LocalDateTime.now();

        // 2. 写入订单归档表
        for (Order o : orders) {
            orderIds.add(o.getId());
            OrderHistory h = toHistory(o, archiveTime);
            orderHistoryMapper.insert(h);
        }

        // 3. 查询并归档对应的订单明细
        LambdaQueryWrapper<OrderItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.in(OrderItem::getOrderId, orderIds);
        List<OrderItem> items = orderItemMapper.selectList(itemWrapper);

        for (OrderItem it : items) {
            OrderItemHistory ih = toItemHistory(it, archiveTime);
            orderItemHistoryMapper.insert(ih);
        }

        // 4. 从原表删除明细和订单（注意顺序：先明细，后主表）
        orderItemMapper.delete(new LambdaQueryWrapper<OrderItem>()
                .in(OrderItem::getOrderId, orderIds));
        orderMapper.deleteBatchIds(orderIds);

        log.info("[订单归档] 归档 {} 单订单、{} 条明细", orders.size(), items.size());
        return orders.size();
    }

    private OrderHistory toHistory(Order o, LocalDateTime archiveTime) {
        OrderHistory h = new OrderHistory();
        h.setId(o.getId());
        h.setOrderSn(o.getOrderSn());
        h.setUserId(o.getUserId());
        h.setStoreId(o.getStoreId());
        h.setStoreName(o.getStoreName());
        h.setTotalAmount(o.getTotalAmount());
        h.setPayAmount(o.getPayAmount());
        h.setFreightAmount(o.getFreightAmount());
        h.setDiscountAmount(o.getDiscountAmount());
        h.setCouponAmount(o.getCouponAmount());
        h.setCouponId(o.getCouponId());
        h.setRedPacketAmount(o.getRedPacketAmount());
        h.setRedPacketId(o.getRedPacketId());
        h.setFullReductionAmount(o.getFullReductionAmount());
        h.setReceiverName(o.getReceiverName());
        h.setReceiverPhone(o.getReceiverPhone());
        h.setReceiverProvince(o.getReceiverProvince());
        h.setReceiverCity(o.getReceiverCity());
        h.setReceiverDistrict(o.getReceiverDistrict());
        h.setReceiverDetailAddress(o.getReceiverDetailAddress());
        h.setStatus(o.getStatus());
        h.setPayType(o.getPayType());
        h.setPaySn(o.getPaySn());
        h.setPayTime(o.getPayTime());
        h.setDeliveryTime(o.getDeliveryTime());
        h.setReceiveTime(o.getReceiveTime());
        h.setCompleteTime(o.getCompleteTime());
        h.setCancelTime(o.getCancelTime());
        h.setCancelReason(o.getCancelReason());
        h.setExpressCompany(o.getExpressCompany());
        h.setExpressNo(o.getExpressNo());
        h.setRemark(o.getRemark());
        h.setSellerRemark(o.getSellerRemark());
        h.setOrderType(o.getOrderType());
        h.setSource(o.getSource());
        h.setUsePoints(o.getUsePoints());
        h.setCreateTime(o.getCreateTime());
        h.setUpdateTime(o.getUpdateTime());
        h.setCreateBy(o.getCreateBy());
        h.setUpdateBy(o.getUpdateBy());
        h.setArchiveTime(archiveTime);
        return h;
    }

    private OrderItemHistory toItemHistory(OrderItem it, LocalDateTime archiveTime) {
        OrderItemHistory h = new OrderItemHistory();
        h.setId(it.getId());
        h.setOrderId(it.getOrderId());
        h.setOrderSn(it.getOrderSn());
        h.setSpuId(it.getSpuId());
        h.setSkuId(it.getSkuId());
        h.setProductName(it.getProductName());
        h.setProductImage(it.getProductImage());
        h.setSkuSpec(it.getSkuSpec());
        h.setPrice(it.getPrice());
        h.setQuantity(it.getQuantity());
        h.setTotalPrice(it.getTotalPrice());
        h.setStoreId(it.getStoreId());
        h.setIsRefund(it.getIsRefund());
        h.setCreateTime(it.getCreateTime());
        h.setUpdateTime(it.getUpdateTime());
        h.setCreateBy(it.getCreateBy());
        h.setUpdateBy(it.getUpdateBy());
        h.setArchiveTime(archiveTime);
        return h;
    }
}
