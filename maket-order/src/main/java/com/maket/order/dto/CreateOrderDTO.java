package com.maket.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

/**
 * 创建订单DTO
 */
@Data
public class CreateOrderDTO {

    @NotBlank(message = "收货人姓名不能为空")
    private String receiverName;
    @NotBlank(message = "收货人手机号不能为空")
    private String receiverPhone;
    private String receiverProvince;
    private String receiverCity;
    private String receiverDistrict;
    @NotBlank(message = "详细地址不能为空")
    private String receiverDetailAddress;

    @NotEmpty(message = "订单商品不能为空")
    private List<OrderItemDTO> items;

    private Long couponId; // 优惠券ID
    private BigDecimal couponAmount;
    private Long redPacketId; // 红包ID
    private BigDecimal redPacketAmount;
    private BigDecimal fullReductionAmount;
    private BigDecimal discountAmount;
    private BigDecimal freightAmount;
    private Integer orderType; // 0普通 1秒杀 2拼团
    private Integer source; // 来源
    private String remark;
    private String idempotentToken; // 幂等Token

    @Data
    public static class OrderItemDTO {
        private Long spuId;
        private Long skuId;
        private String productName;
        private String productImage;
        private String skuSpec;
        private BigDecimal price;
        private Integer quantity;
        private Long storeId;
        private String storeName;
    }
}
