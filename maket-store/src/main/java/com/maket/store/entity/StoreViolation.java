package com.maket.store.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商家违规记录实体
 */
@Data
@TableName("t_store_violation")
public class StoreViolation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long storeId; // 店铺ID
    private String violationType; // 违规类型：fake(售假), spam(刷单), complain(投诉), overdue(逾期), other(其他)
    private String description; // 违规描述
    private String evidence; // 证据（JSON数组）
    private Integer severity; // 严重程度：1-警告, 2-罚款, 3-扣分, 4-停业整顿, 5-清退
    private String penalty; // 处罚内容
    private Integer status; // 状态：0-待处理, 1-已处理, 2-申诉中
    private String handler; // 处理人
    private LocalDateTime handleTime; // 处理时间
    private LocalDateTime createTime;
}