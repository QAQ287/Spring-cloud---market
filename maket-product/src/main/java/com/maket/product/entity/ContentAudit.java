package com.maket.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 内容审核实体
 */
@Data
@TableName("t_content_audit")
public class ContentAudit {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String targetType; // 审核类型：product(商品), evaluation(评价), store(商家)
    private Long targetId; // 审核对象ID
    private String content; // 审核内容快照（如商品名/评价文本）
    private Long storeId; // 提交方店铺ID（便于按商家筛选）
    private Long submitterId; // 提交人ID（商家userId或评价用户userId）
    private Integer status; // 审核状态：0-待审核, 1-通过, 2-拒绝
    private String rejectReason; // 拒绝原因
    private String auditor; // 审核人
    private LocalDateTime auditTime; // 审核时间
    private LocalDateTime createTime;
}