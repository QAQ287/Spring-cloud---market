package com.maket.store.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商家子账号实体
 *
 * 作用：建立子账号 user_id 与店铺 store_id 的关联关系，并记录其角色（admin/operator/cs/warehouse）。
 * 用户基础信息（手机号、密码、昵称等）仍存储在 maket_auth.t_user 表中。
 */
@Data
@TableName("t_store_staff")
public class StoreStaff {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 店铺ID，关联 t_store.id */
    private Long storeId;

    /** 子账号用户ID，关联 maket_auth.t_user.id */
    private Long userId;

    /** 角色：admin(管理员)/operator(运营)/cs(客服)/warehouse(仓管) */
    private String role;

    /** 状态：0禁用 1正常 */
    private Integer status;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String createBy;
    private String updateBy;

    @TableLogic
    private Integer deleted;
}
