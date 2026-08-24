package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

/**
 * 系统弹窗 - 全站弹窗广告/活动推送管理
 * 支持配置内容、展示时机、频次、定向人群、生效时间段
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_sys_popup")
public class SysPopup extends BaseEntity {
    /** 弹窗标题 */
    private String title;
    /** 弹窗图片URL */
    private String imageUrl;
    /** 点击跳转链接 */
    private String linkUrl;
    /** 展示位置 home/product/cart/profile/payment */
    private String position;
    /** 展示频次 once=仅首次 daily=每天一次 always=每次打开 */
    private String frequency;
    /** 定向人群配置(JSON) {"userLevels":[1,2],"tags":["vip"],"regions":["广东","北京"]} */
    private String targetAudience;
    /** 是否可关闭 0否 1是 */
    private Integer closeable;
    /** 状态 0禁用 1启用 */
    private Integer status;
    /** 排序 */
    private Integer sort;
    /** 展示开始时间 */
    private LocalDateTime startTime;
    /** 展示结束时间 */
    private LocalDateTime endTime;
}
