package com.maket.message.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 站内消息
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_message")
public class Message extends BaseEntity {
    private Long userId;
    private String title;
    private String content;
    private Integer type; // 0系统通知 1订单消息 2营销消息 3物流消息
    private Integer isRead; // 0未读 1已读
    private String relatedId; // 关联业务ID
    private String relatedType; // 关联业务类型
}
