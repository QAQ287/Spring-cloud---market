package com.maket.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.maket.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

/**
 * 系统公告 - 系统级通知公告管理
 * 包括顶部滚动通知、页面横幅通告、维护/升级提醒、政策变更告知
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_sys_notice")
public class SysNotice extends BaseEntity {
    /** 公告标题 */
    private String title;
    /** 副标题/摘要 */
    private String subtitle;
    /** 公告内容 */
    private String content;
    /**
     * 公告类型
     * system=系统公告 activity=活动公告 maintain=维护公告
     * policy=政策变更 scroll=滚动通知 banner=横幅通告
     */
    private String type;
    /** 展示位置 home_top/home_popup/customer/merchant */
    private String position;
    /** 状态 0草稿 1已发布 2已下架 */
    private Integer status;
    /** 是否可关闭 0否 1是 */
    private Integer closeable;
    /** 生效时间 */
    private LocalDateTime effectiveTime;
    /** 失效时间 */
    private LocalDateTime expireTime;
    /** 优先级 数值越大越靠前 */
    private Integer priority;
    /** 发布时间 */
    private LocalDateTime publishTime;
}
