package com.maket.product.entity;

import lombok.Data;

import java.util.List;

/**
 * 批量调整库存DTO
 * 前端 SkuManage.vue 批量调整库存时请求体：{ ids, mode, amount }
 */
@Data
public class BatchStockUpdateDTO {

    /** SPU ID列表 */
    private List<Long> ids;

    /** 调整模式：add增加 / reduce减少 / set设置 */
    private String mode;

    /** 调整数量 */
    private Integer amount;
}
