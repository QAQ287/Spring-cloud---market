package com.maket.common.constant;

/**
 * RocketMQ Topic 常量
 */
public class MqConst {

    // 订单相关
    public static final String TOPIC_ORDER_CREATE = "TOPIC_ORDER_CREATE";
    public static final String TOPIC_ORDER_PAY = "TOPIC_ORDER_PAY";
    public static final String TOPIC_ORDER_CANCEL = "TOPIC_ORDER_CANCEL";
    public static final String TOPIC_ORDER_TIMEOUT = "TOPIC_ORDER_TIMEOUT";
    public static final String TOPIC_ORDER_REFUND = "TOPIC_ORDER_REFUND";

    // 库存相关
    public static final String TOPIC_STOCK_DEDUCT = "TOPIC_STOCK_DEDUCT";
    public static final String TOPIC_STOCK_RELEASE = "TOPIC_STOCK_RELEASE";

    // 支付相关
    public static final String TOPIC_PAY_SUCCESS = "TOPIC_PAY_SUCCESS";
    public static final String TOPIC_REFUND = "TOPIC_REFUND";

    // 消息推送
    public static final String TOPIC_MSG_PUSH = "TOPIC_MSG_PUSH";
    public static final String TOPIC_MSG_SMS = "TOPIC_MSG_SMS";
    public static final String TOPIC_MSG_EMAIL = "TOPIC_MSG_EMAIL";

    // 商品相关
    public static final String TOPIC_PRODUCT_SYNC_ES = "TOPIC_PRODUCT_SYNC_ES";
    public static final String TOPIC_PRODUCT_STATUS_CHANGE = "TOPIC_PRODUCT_STATUS_CHANGE";

    // 用户相关
    public static final String TOPIC_USER_REGISTER = "TOPIC_USER_REGISTER";

    // 营销相关
    public static final String TOPIC_SECKILL = "TOPIC_SECKILL";
    public static final String TOPIC_COUPON_EXPIRE = "TOPIC_COUPON_EXPIRE";

    // 数据同步
    public static final String TOPIC_DATA_SYNC = "TOPIC_DATA_SYNC";
}
