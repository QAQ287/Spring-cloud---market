-- ============================================================
-- 运营后台功能增强 DDL（系统参数、字典、弹窗、公告、渠道）
-- 在 init.sql + init_admin_p3.sql 基础上执行
-- ============================================================

USE maket_admin;

-- 辅助存储过程
DELIMITER $$
DROP PROCEDURE IF EXISTS add_col_if_not_exists$$
CREATE PROCEDURE add_col_if_not_exists(
    IN p_db VARCHAR(64), IN p_table VARCHAR(64),
    IN p_col VARCHAR(64), IN p_def TEXT
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = p_db AND table_name = p_table AND column_name = p_col
    ) THEN
        SET @sql = CONCAT('ALTER TABLE ', p_db, '.', p_table, ' ADD COLUMN ', p_col, ' ', p_def);
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

-- ============================================
-- 1. 系统配置表增强：补充配置项初始数据
-- ============================================
INSERT IGNORE INTO t_sys_config (id, config_name, config_key, config_value, config_type, is_system, remark)
SELECT * FROM (
    -- 购物车配置
    SELECT 2001 AS id, '最大购物车商品数' AS config_name, 'cart.max_items' AS config_key, '99' AS config_value, 'cart' AS config_type, 1 AS is_system, '单个用户购物车最多可添加商品数' AS remark
    UNION ALL SELECT 2002, '购物车商品保留天数', 'cart.retain_days', '30', 'cart', 1, '购物车商品超过此天数自动清理'
    -- 积分配置
    UNION ALL SELECT 2003, '积分抵扣比例', 'points.deduct_rate', '0.01', 'points', 1, '1积分抵扣多少元，如0.01表示1积分=1分钱'
    UNION ALL SELECT 2004, '积分抵扣上限比例', 'points.deduct_max_ratio', '0.5', 'points', 1, '单笔订单积分抵扣金额占订单总额的最大比例'
    UNION ALL SELECT 2005, '下单返积分比例', 'points.order_reward_rate', '0.01', 'points', 1, '每消费1元返多少积分'
    UNION ALL SELECT 2006, '注册赠送积分', 'points.register_gift', '100', 'points', 1, '新用户注册赠送积分数量'
    -- 安全配置
    UNION ALL SELECT 2007, '用户注册开关', 'security.register_enabled', 'true', 'security', 1, '是否允许新用户注册 true/false'
    UNION ALL SELECT 2008, '短信验证码频次限制(秒)', 'security.sms_interval', '60', 'security', 1, '同一手机号两次发送短信的最小间隔秒数'
    UNION ALL SELECT 2009, '邮件验证码频次限制(秒)', 'security.email_interval', '60', 'security', 1, '同一邮箱两次发送邮件的最小间隔秒数'
    UNION ALL SELECT 2010, '登录失败最大次数', 'security.login_max_retry', '5', 'security', 1, '连续登录失败超过此次数将临时锁定'
    UNION ALL SELECT 2011, '登录锁定时间(分钟)', 'security.login_lock_minutes', '30', 'security', 1, '登录失败锁定后的解锁等待时间'
    -- 维护配置
    UNION ALL SELECT 2012, '全站维护模式开关', 'maintenance.enabled', 'false', 'maintenance', 1, '开启后仅管理员可访问 true/false'
    UNION ALL SELECT 2013, '维护模式提示文案', 'maintenance.message', '系统维护中，预计2小时内恢复，敬请谅解', 'maintenance', 1, '维护模式下用户端展示的提示信息'
    UNION ALL SELECT 2014, '维护模式白名单IP', 'maintenance.whitelist_ips', '', 'maintenance', 1, '维护模式下允许访问的IP，多个用逗号分隔'
    -- 支付配置补充
    UNION ALL SELECT 2015, '支付宝支付开关', 'pay.alipay_enabled', 'true', 'pay', 1, '是否启用支付宝支付 true/false'
    UNION ALL SELECT 2016, '微信支付开关', 'pay.wechat_enabled', 'true', 'pay', 1, '是否启用微信支付 true/false'
    UNION ALL SELECT 2017, '银联支付开关', 'pay.unionpay_enabled', 'false', 'pay', 1, '是否启用银联支付 true/false'
) AS t
WHERE NOT EXISTS (SELECT 1 FROM t_sys_config WHERE config_key = t.config_key);

-- ============================================
-- 2. 系统字典表：补充字典项初始数据
-- ============================================
INSERT IGNORE INTO t_sys_dict (id, dict_code, dict_name, item_key, item_value, sort, status)
SELECT * FROM (
    -- 商品类型
    SELECT 802001 AS id, 'product_type' AS dict_code, '商品类型' AS dict_name, 'physical' AS item_key, '实物商品' AS item_value, 1 AS sort, 1 AS status
    UNION ALL SELECT 802002, 'product_type', '商品类型', 'virtual', '虚拟商品', 2, 1
    UNION ALL SELECT 802003, 'product_type', '商品类型', 'service', '服务商品', 3, 1
    -- 品牌（示例）
    UNION ALL SELECT 802004, 'brand', '品牌', 'apple', 'Apple/苹果', 1, 1
    UNION ALL SELECT 802005, 'brand', '品牌', 'huawei', 'Huawei/华为', 2, 1
    UNION ALL SELECT 802006, 'brand', '品牌', 'xiaomi', 'Xiaomi/小米', 3, 1
    -- 颜色属性
    UNION ALL SELECT 802007, 'color', '颜色', 'red', '红色', 1, 1
    UNION ALL SELECT 802008, 'color', '颜色', 'blue', '蓝色', 2, 1
    UNION ALL SELECT 802009, 'color', '颜色', 'black', '黑色', 3, 1
    UNION ALL SELECT 802010, 'color', '颜色', 'white', '白色', 4, 1
    UNION ALL SELECT 802011, 'color', '颜色', 'green', '绿色', 5, 1
    UNION ALL SELECT 802012, 'color', '颜色', 'yellow', '黄色', 6, 1
    -- 尺码属性
    UNION ALL SELECT 802013, 'size', '尺码', 'S', 'S', 1, 1
    UNION ALL SELECT 802014, 'size', '尺码', 'M', 'M', 2, 1
    UNION ALL SELECT 802015, 'size', '尺码', 'L', 'L', 3, 1
    UNION ALL SELECT 802016, 'size', '尺码', 'XL', 'XL', 4, 1
    UNION ALL SELECT 802017, 'size', '尺码', 'XXL', 'XXL', 5, 1
    -- 售后原因
    UNION ALL SELECT 802018, 'after_sale_reason', '售后原因', 'quality', '质量问题', 1, 1
    UNION ALL SELECT 802019, 'after_sale_reason', '售后原因', 'damage', '商品破损', 2, 1
    UNION ALL SELECT 802020, 'after_sale_reason', '售后原因', 'wrong_item', '发错货/漏发', 3, 1
    UNION ALL SELECT 802021, 'after_sale_reason', '售后原因', 'not_match', '实物与描述不符', 4, 1
    UNION ALL SELECT 802022, 'after_sale_reason', '售后原因', 'not_want', '不想要了', 5, 1
    -- 物流公司
    UNION ALL SELECT 802023, 'logistics_company', '物流公司', 'sf', '顺丰速运', 1, 1
    UNION ALL SELECT 802024, 'logistics_company', '物流公司', 'yto', '圆通速递', 2, 1
    UNION ALL SELECT 802025, 'logistics_company', '物流公司', 'zto', '中通快递', 3, 1
    UNION ALL SELECT 802026, 'logistics_company', '物流公司', 'sto', '申通快递', 4, 1
    UNION ALL SELECT 802027, 'logistics_company', '物流公司', 'yunda', '韵达快递', 5, 1
    UNION ALL SELECT 802028, 'logistics_company', '物流公司', 'jd', '京东物流', 6, 1
    -- 用户标签
    UNION ALL SELECT 802029, 'user_tag', '用户标签', 'vip', 'VIP会员', 1, 1
    UNION ALL SELECT 802030, 'user_tag', '用户标签', 'new_user', '新用户', 2, 1
    UNION ALL SELECT 802031, 'user_tag', '用户标签', 'high_value', '高价值用户', 3, 1
    UNION ALL SELECT 802032, 'user_tag', '用户标签', 'active', '活跃用户', 4, 1
    UNION ALL SELECT 802033, 'user_tag', '用户标签', 'silent', '沉默用户', 5, 1
    -- 评价等级
    UNION ALL SELECT 802034, 'evaluation_level', '评价等级', '1', '很差', 1, 1
    UNION ALL SELECT 802035, 'evaluation_level', '评价等级', '2', '较差', 2, 1
    UNION ALL SELECT 802036, 'evaluation_level', '评价等级', '3', '一般', 3, 1
    UNION ALL SELECT 802037, 'evaluation_level', '评价等级', '4', '较好', 4, 1
    UNION ALL SELECT 802038, 'evaluation_level', '评价等级', '5', '很好', 5, 1
    -- 弹窗展示频次
    UNION ALL SELECT 802039, 'popup_frequency', '弹窗频次', 'once', '仅首次', 1, 1
    UNION ALL SELECT 802040, 'popup_frequency', '弹窗频次', 'daily', '每天一次', 2, 1
    UNION ALL SELECT 802041, 'popup_frequency', '弹窗频次', 'always', '每次打开', 3, 1
    -- 公告类型（扩展）
    UNION ALL SELECT 802042, 'notice_type', '公告类型', 'system', '系统公告', 1, 1
    UNION ALL SELECT 802043, 'notice_type', '公告类型', 'activity', '活动公告', 2, 1
    UNION ALL SELECT 802044, 'notice_type', '公告类型', 'maintain', '维护公告', 3, 1
    UNION ALL SELECT 802045, 'notice_type', '公告类型', 'policy', '政策变更', 4, 1
    UNION ALL SELECT 802046, 'notice_type', '公告类型', 'scroll', '滚动通知', 5, 1
    UNION ALL SELECT 802047, 'notice_type', '公告类型', 'banner', '横幅通告', 6, 1
) AS t
WHERE NOT EXISTS (SELECT 1 FROM t_sys_dict WHERE id = t.id);

-- ============================================
-- 3. 系统弹窗表增强：增加展示频次、定向人群、是否可关闭
-- ============================================
CALL add_col_if_not_exists('maket_admin', 't_sys_popup', 'frequency', "VARCHAR(20) DEFAULT 'always' COMMENT '展示频次 once/daily/always'");
CALL add_col_if_not_exists('maket_admin', 't_sys_popup', 'target_audience', "TEXT COMMENT '定向人群配置(JSON)'");
CALL add_col_if_not_exists('maket_admin', 't_sys_popup', 'closeable', "TINYINT DEFAULT 1 COMMENT '是否可关闭 0否 1是'");

-- ============================================
-- 4. 系统公告表增强：增加可关闭、生效/失效时间、优先级、副标题
-- ============================================
CALL add_col_if_not_exists('maket_admin', 't_sys_notice', 'closeable', "TINYINT DEFAULT 1 COMMENT '是否可关闭 0否 1是'");
CALL add_col_if_not_exists('maket_admin', 't_sys_notice', 'effective_time', "DATETIME COMMENT '生效时间'");
CALL add_col_if_not_exists('maket_admin', 't_sys_notice', 'expire_time', "DATETIME COMMENT '失效时间'");
CALL add_col_if_not_exists('maket_admin', 't_sys_notice', 'priority', "INT DEFAULT 0 COMMENT '优先级'");
CALL add_col_if_not_exists('maket_admin', 't_sys_notice', 'subtitle', "VARCHAR(200) COMMENT '副标题/摘要'");

-- ============================================
-- 5. 系统渠道表增强：增加营销渠道字段
-- ============================================
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'channel_group', "VARCHAR(50) DEFAULT 'platform' COMMENT '渠道分组'");
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'utm_source', "VARCHAR(50) COMMENT 'UTM来源标识'");
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'landing_page', "VARCHAR(500) COMMENT '专属落地页URL'");
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'commission_rule', "TEXT COMMENT '分佣规则配置(JSON)'");
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'tracking_code', "VARCHAR(100) COMMENT '渠道追踪码'");
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'description', "VARCHAR(500) COMMENT '渠道说明'");

-- 渠道表新增营销推广渠道初始数据
INSERT IGNORE INTO t_sys_channel (id, channel_code, channel_name, channel_type, channel_group, utm_source, landing_page, description, config, status)
SELECT * FROM (
    SELECT 803001 AS id, 'douyin_feed' AS channel_code, '抖音信息流' AS channel_name, 'social' AS channel_type, 'marketing' AS channel_group, 'douyin' AS utm_source, '' AS landing_page, '抖音信息流广告推广渠道' AS description, '{"platform":"douyin","adType":"feed","trackingId":""}' AS config, 1 AS status
    UNION ALL SELECT 803002, 'wechat_moments', '微信朋友圈广告', 'social', 'marketing', 'wechat', '', '微信朋友圈广告投放渠道', '{"platform":"wechat","adType":"moments","trackingId":""}', 1
    UNION ALL SELECT 803003, 'baidu_sem', '百度SEM', 'search', 'marketing', 'baidu', '', '百度搜索引擎营销渠道', '{"platform":"baidu","campaignType":"sem","trackingId":""}', 1
    UNION ALL SELECT 803004, 'offline_qrcode', '线下扫码', 'offline', 'marketing', 'qrcode', '', '线下扫码推广渠道', '{"type":"qrcode","locations":[],"trackingId":""}', 1
    UNION ALL SELECT 803005, 'kuaishou_live', '快手直播', 'live', 'marketing', 'kuaishou', '', '快手直播带货渠道', '{"platform":"kuaishou","type":"live","trackingId":""}', 1
    UNION ALL SELECT 803006, 'xiaohongshu_note', '小红书笔记', 'social', 'marketing', 'xiaohongshu', '', '小红书种草笔记推广', '{"platform":"xiaohongshu","type":"note","trackingId":""}', 1
) AS t
WHERE NOT EXISTS (SELECT 1 FROM t_sys_channel WHERE id = t.id);

DROP PROCEDURE IF EXISTS add_col_if_not_exists;
