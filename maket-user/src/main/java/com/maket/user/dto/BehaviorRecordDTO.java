package com.maket.user.dto;

import lombok.Data;

/**
 * 记录用户行为DTO
 */
@Data
public class BehaviorRecordDTO {
    private Integer behaviorType; // 0浏览 1点击 2搜索 3加购 4购买 5收藏 6分享
    private Long targetId; // 目标ID
    private Integer targetType; // 0商品 1店铺 2分类 3活动
    private String pageUrl; // 页面URL
    private String referrer; // 来源URL
}
