package com.maket.common.exception;

/**
 * 错误码枚举
 */
public enum ErrorCode {
    SUCCESS(200, "操作成功"),
    FAIL(500, "系统异常"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    PARAM_ERROR(400, "参数错误"),
    RATE_LIMIT(429, "请求过于频繁"),

    // 用户相关 1xxx
    USER_NOT_FOUND(1001, "用户不存在"),
    USER_DISABLED(1002, "账号已被禁用"),
    USER_PASSWORD_ERROR(1003, "密码错误"),
    USER_ALREADY_EXISTS(1004, "用户已存在"),
    SMS_CODE_ERROR(1005, "验证码错误"),
    SMS_CODE_EXPIRED(1006, "验证码已过期"),

    // 商品相关 2xxx
    PRODUCT_NOT_FOUND(2001, "商品不存在"),
    PRODUCT_OFF_SHELF(2002, "商品已下架"),
    SKU_NOT_FOUND(2003, "SKU不存在"),
    STOCK_NOT_ENOUGH(2004, "库存不足"),

    // 订单相关 3xxx
    ORDER_NOT_FOUND(3001, "订单不存在"),
    ORDER_STATUS_ERROR(3002, "订单状态异常"),
    ORDER_ALREADY_PAID(3003, "订单已支付"),
    ORDER_TIMEOUT(3004, "订单已超时"),
    ORDER_CANNOT_CANCEL(3005, "订单不可取消"),

    // 支付相关 4xxx
    PAY_FAILED(4001, "支付失败"),
    PAY_REPEAT(4002, "重复支付"),
    REFUND_FAILED(4003, "退款失败"),

    // 营销相关 5xxx
    COUPON_NOT_FOUND(5001, "优惠券不存在"),
    COUPON_ALREADY_RECEIVED(5002, "已领取过该优惠券"),
    COUPON_EXPIRED(5003, "优惠券已过期"),
    COUPON_NOT_MEET(5004, "不满足优惠券使用条件"),
    ACTIVITY_NOT_FOUND(5005, "活动不存在"),
    ACTIVITY_NOT_START(5006, "活动未开始"),
    ACTIVITY_ENDED(5007, "活动已结束"),
    SECKILL_NOT_ENOUGH(5008, "秒杀库存不足"),

    // 商家相关 6xxx
    STORE_NOT_FOUND(6001, "店铺不存在"),
    STORE_DISABLED(6002, "店铺已被禁用"),
    STORE_NOT_AUDIT(6003, "店铺未审核");

    private final int code;
    private final String msg;

    ErrorCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public int getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }
}
