package com.maket.store.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商家入驻申请实体
 */
@Data
@TableName("t_store_apply")
public class StoreApply {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId; // 申请人用户ID
    private String storeName; // 店铺名称
    private String storeType; // 店铺类型：personal(个人), enterprise(企业)
    private String legalName; // 法人姓名
    private String idCardNo; // 身份证号
    private String businessLicense; // 营业执照号
    private String phone; // 联系电话
    private String email; // 邮箱
    private String address; // 店铺地址
    private String description; // 店铺描述
    private String images; // 资质图片（JSON数组）
    private Integer status; // 状态：0-待审核, 1-通过, 2-拒绝
    private String rejectReason; // 拒绝原因
    private String auditor; // 审核人
    private LocalDateTime auditTime; // 审核时间
    private LocalDateTime createTime;
}