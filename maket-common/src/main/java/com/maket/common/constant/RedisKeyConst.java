package com.maket.common.constant;

/**
 * Redis Key 常量
 */
public class RedisKeyConst {

    // 用户相关
    public static final String USER_INFO = "user:info:";
    public static final String USER_TOKEN = "user:token:";
    public static final String USER_ADDRESS = "user:address:";
    public static final String SMS_CODE = "sms:code:";

    // 商品相关
    public static final String PRODUCT_INFO = "product:info:";
    public static final String PRODUCT_SKU = "product:sku:";
    public static final String PRODUCT_STOCK = "product:stock:";
    public static final String CATEGORY_TREE = "product:category:tree";
    public static final String HOT_SEARCH = "search:hot";

    // 购物车
    public static final String CART_KEY = "cart:user:";

    // 订单
    public static final String ORDER_KEY = "order:info:";
    public static final String ORDER_SN = "order:sn:";

    // 库存扣减锁
    public static final String STOCK_LOCK = "stock:lock:";

    // 秒杀
    public static final String SECKILL_STOCK = "seckill:stock:";
    public static final String SECKILL_FLAG = "seckill:flag:";
    public static final String SECKILL_USER = "seckill:user:";

    // 优惠券
    public static final String COUPON_INFO = "coupon:info:";
    public static final String COUPON_STOCK = "coupon:stock:";
    public static final String USER_COUPON = "user:coupon:";

    // 限流
    public static final String RATE_LIMIT = "rate:limit:";

    // 验证码
    public static final String CAPTCHA = "captcha:";

    // 分布式锁
    public static final String LOCK_PREFIX = "lock:";

    // 首页推荐
    public static final String HOME_RECOMMEND = "home:recommend";
    public static final String HOME_BANNER = "home:banner";

    // 缓存预热相关
    public static final String PRODUCT_RECOMMEND = "product:recommend";
    public static final String SYSTEM_CONFIG = "system:config";
    public static final String SYSTEM_DICT = "system:dict";
    public static final String COUPON_LIST = "coupon:list";
}
