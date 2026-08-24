package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

/**
 * 用户违规记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_user_violation")
public class UserViolation extends BaseEntity {
    private Long userId;
    private String username;
    private String violationType;    // spam/abuse/fraud/other
    private String description;
    private String evidence;         // 证据JSON数组URL
    private Integer severity;        // 严重程度 1-5
    private String penalty;          // 处罚内容描述
    private Integer penaltyAction;   // 处罚动作 0警告 1禁止评论 2限制下单 3限制购买金额 4临时冻结 5永久禁用
    private Integer penaltyDuration; // 处罚时长(天) NULL=永久
    private LocalDateTime penaltyEndTime; // 处罚结束时间
    private Integer status;          // 0待处理 1已处理 2申诉中 3已撤销
    private String handler;
    private LocalDateTime handleTime;
}
