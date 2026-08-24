-- ============================================================
-- 运营后台补充表 DDL 整合版
-- 合并：init_admin_p3.sql + init_admin_enhance.sql
-- 说明：
--   1. 所有 CREATE TABLE 使用 IF NOT EXISTS，表已存在则不创建
--   2. 所有 INSERT 使用 IGNORE，主键冲突时跳过
--   3. 所有 ALTER TABLE ADD COLUMN 通过存储过程判断列是否存在，
--      兼容 MySQL 5.7（不支持 ADD COLUMN IF NOT EXISTS）
-- 前置依赖：init.sql 已执行（t_sys_config 等基础表已存在）
-- ============================================================

USE maket_admin;

-- ============================================================
-- 辅助存储过程：按指定数据库判断列是否存在，不存在才添加
-- ============================================================
DELIMITER $$

DROP PROCEDURE IF EXISTS add_col_if_not_exists$$
CREATE PROCEDURE add_col_if_not_exists(
    IN p_db VARCHAR(64),
    IN p_table VARCHAR(64),
    IN p_col VARCHAR(64),
    IN p_def TEXT
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = p_db
          AND table_name = p_table
          AND column_name = p_col
    ) THEN
        SET @sql = CONCAT('ALTER TABLE ', p_db, '.', p_table, ' ADD COLUMN ', p_col, ' ', p_def);
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$

DELIMITER ;

-- ============================================================
-- 1. 系统字典表（来自 init_admin_p3.sql）
-- ============================================================
CREATE TABLE IF NOT EXISTS t_sys_dict (
    id BIGINT PRIMARY KEY,
    dict_code VARCHAR(50) NOT NULL COMMENT '字典编码',
    dict_name VARCHAR(100) NOT NULL COMMENT '字典名称',
    item_key VARCHAR(100) NOT NULL COMMENT '项键',
    item_value VARCHAR(200) NOT NULL COMMENT '项值',
    css_class VARCHAR(50) COMMENT 'CSS样式类',
    sort INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态 0禁用 1正常',
    remark VARCHAR(255) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    create_by VARCHAR(50),
    update_by VARCHAR(50),
    deleted TINYINT DEFAULT 0,
    INDEX idx_dict_code (dict_code),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统字典表';

INSERT IGNORE INTO t_sys_dict (id, dict_code, dict_name, item_key, item_value, sort, status) VALUES
(801001, 'order_status', '订单状态', 'pending_pay', '待支付', 1, 1),
(801002, 'order_status', '订单状态', 'pending_delivery', '待发货', 2, 1),
(801003, 'order_status', '订单状态', 'pending_receive', '待收货', 3, 1),
(801004, 'order_status', '订单状态', 'completed', '已完成', 4, 1),
(801005, 'order_status', '订单状态', 'cancelled', '已取消', 5, 1),
(801006, 'order_status', '订单状态', 'after_sale', '售后中', 6, 1),
(801007, 'user_type', '用户类型', '0', '普通用户', 1, 1),
(801008, 'user_type', '用户类型', '1', '商家', 2, 1),
(801009, 'user_type', '用户类型', '2', '管理员', 3, 1),
(801010, 'gender', '性别', '0', '未知', 1, 1),
(801011, 'gender', '性别', '1', '男', 2, 1),
(801012, 'gender', '性别', '2', '女', 3, 1),
(801013, 'violation_type', '违规类型', 'spam', '刷单', 1, 1),
(801014, 'violation_type', '违规类型', 'abuse', '辱骂', 2, 1),
(801015, 'violation_type', '违规类型', 'fraud', '欺诈', 3, 1),
(801016, 'violation_type', '违规类型', 'fake', '售假', 4, 1),
(801017, 'violation_type', '违规类型', 'complain', '投诉', 5, 1),
(801018, 'violation_type', '违规类型', 'overdue', '逾期', 6, 1),
(801019, 'violation_type', '违规类型', 'other', '其他', 7, 1);

-- ============================================================
-- 2. 系统公告表（来自 init_admin_p3.sql）
-- ============================================================
CREATE TABLE IF NOT EXISTS t_sys_notice (
    id BIGINT PRIMARY KEY,
    title VARCHAR(200) NOT NULL COMMENT '公告标题',
    content TEXT COMMENT '公告内容',
    type VARCHAR(50) DEFAULT 'system' COMMENT '公告类型 system/activity/maintain',
    position VARCHAR(100) DEFAULT 'home_top' COMMENT '展示位置',
    status TINYINT DEFAULT 0 COMMENT '状态 0草稿 1已发布',
    publish_time DATETIME COMMENT '发布时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    create_by VARCHAR(50),
    update_by VARCHAR(50),
    deleted TINYINT DEFAULT 0,
    INDEX idx_type (type),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统公告表';

-- ============================================================
-- 3. 系统弹窗表（来自 init_admin_p3.sql）
-- ============================================================
CREATE TABLE IF NOT EXISTS t_sys_popup (
    id BIGINT PRIMARY KEY,
    title VARCHAR(200) COMMENT '弹窗标题',
    image_url VARCHAR(500) COMMENT '弹窗图片URL',
    link_url VARCHAR(500) COMMENT '跳转链接',
    position VARCHAR(50) DEFAULT 'home' COMMENT '展示位置 home/product/cart/profile',
    status TINYINT DEFAULT 1 COMMENT '状态 0禁用 1启用',
    sort INT DEFAULT 0 COMMENT '排序',
    start_time DATETIME COMMENT '展示开始时间',
    end_time DATETIME COMMENT '展示结束时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    create_by VARCHAR(50),
    update_by VARCHAR(50),
    deleted TINYINT DEFAULT 0,
    INDEX idx_position (position),
    INDEX idx_status (status),
    INDEX idx_time (start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统弹窗表';

-- ============================================================
-- 4. 系统渠道配置表（来自 init_admin_p3.sql）
-- ============================================================
CREATE TABLE IF NOT EXISTS t_sys_channel (
    id BIGINT PRIMARY KEY,
    channel_code VARCHAR(50) NOT NULL COMMENT '渠道编码 wechat_mini/alipay/app/h5/pc',
    channel_name VARCHAR(100) NOT NULL COMMENT '渠道名称',
    channel_type VARCHAR(50) COMMENT '渠道类型',
    config TEXT COMMENT '配置参数(JSON格式)',
    status TINYINT DEFAULT 1 COMMENT '状态 0禁用 1启用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    create_by VARCHAR(50),
    update_by VARCHAR(50),
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_channel_code (channel_code),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统渠道配置表';

INSERT IGNORE INTO t_sys_channel (id, channel_code, channel_name, channel_type, config, status) VALUES
(802001, 'wechat_mini', '微信小程序', 'miniapp', '{"appId":"","appSecret":"","mchId":""}', 1),
(802002, 'alipay_mini', '支付宝小程序', 'miniapp', '{"appId":"","privateKey":"","alipayPublicKey":""}', 1),
(802003, 'app_android', '安卓APP', 'app', '{"version":"1.0.0","downloadUrl":"","forceUpdate":false}', 1),
(802004, 'app_ios', 'iOS APP', 'app', '{"version":"1.0.0","downloadUrl":"","forceUpdate":false}', 1),
(802005, 'h5', 'H5移动端', 'h5', '{"domain":"","sslEnabled":true}', 1),
(802006, 'pc', 'PC网页端', 'pc', '{"domain":"","sslEnabled":true}', 1);

-- ============================================================
-- 5. 用户违规记录表（来自 init_admin_p3.sql）
-- ============================================================
CREATE TABLE IF NOT EXISTS t_user_violation (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '被处罚用户ID',
    username VARCHAR(50) COMMENT '用户名',
    violation_type VARCHAR(50) NOT NULL COMMENT '违规类型 spam/abuse/fraud/other',
    description TEXT COMMENT '违规描述',
    evidence TEXT COMMENT '证据(JSON数组URL)',
    severity INT DEFAULT 1 COMMENT '严重程度 1-5',
    penalty VARCHAR(255) COMMENT '处罚内容描述',
    penalty_action INT COMMENT '处罚动作 0警告 1禁止评论 2限制下单 3限制购买金额 4临时冻结 5永久禁用',
    penalty_duration INT COMMENT '处罚时长(天) NULL=永久',
    penalty_end_time DATETIME COMMENT '处罚结束时间',
    status TINYINT DEFAULT 0 COMMENT '状态 0待处理 1已处理 2申诉中 3已撤销',
    handler VARCHAR(50) COMMENT '处理人',
    handle_time DATETIME COMMENT '处理时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    create_by VARCHAR(50),
    update_by VARCHAR(50),
    deleted TINYINT DEFAULT 0,
    INDEX idx_user_id (user_id),
    INDEX idx_violation_type (violation_type),
    INDEX idx_status (status),
    INDEX idx_penalty_end_time (penalty_end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户违规记录表';

-- ============================================================
-- 6. 给用户表增加违规处罚字段（兼容 MySQL 5.7）
-- ============================================================
USE maket_auth;
CALL maket_admin.add_col_if_not_exists('maket_auth', 't_user', 'comment_banned', "TINYINT DEFAULT 0 COMMENT '禁止评论 0否 1是'");
CALL maket_admin.add_col_if_not_exists('maket_auth', 't_user', 'order_banned', "TINYINT DEFAULT 0 COMMENT '禁止下单 0否 1是'");
CALL maket_admin.add_col_if_not_exists('maket_auth', 't_user', 'purchase_limit', "DECIMAL(10,2) DEFAULT NULL COMMENT '购买金额上限 NULL=不限制'");

USE maket_user;
CALL maket_admin.add_col_if_not_exists('maket_user', 't_user', 'comment_banned', "TINYINT DEFAULT 0 COMMENT '禁止评论 0否 1是'");
CALL maket_admin.add_col_if_not_exists('maket_user', 't_user', 'order_banned', "TINYINT DEFAULT 0 COMMENT '禁止下单 0否 1是'");
CALL maket_admin.add_col_if_not_exists('maket_user', 't_user', 'purchase_limit', "DECIMAL(10,2) DEFAULT NULL COMMENT '购买金额上限 NULL=不限制'");

-- ============================================================
-- 7. 系统配置增强数据（来自 init_admin_enhance.sql）
-- ============================================================
USE maket_admin;
INSERT IGNORE INTO t_sys_config (id, config_name, config_key, config_value, config_type, is_system, remark) VALUES
(2001, '最大购物车商品数', 'cart.max_items', '99', 'cart', 1, '单个用户购物车最多可添加商品数'),
(2002, '购物车商品保留天数', 'cart.retain_days', '30', 'cart', 1, '购物车商品超过此天数自动清理'),
(2003, '积分抵扣比例', 'points.deduct_rate', '0.01', 'points', 1, '1积分抵扣多少元，如0.01表示1积分=1分钱'),
(2004, '积分抵扣上限比例', 'points.deduct_max_ratio', '0.5', 'points', 1, '单笔订单积分抵扣金额占订单总额的最大比例'),
(2005, '下单返积分比例', 'points.order_reward_rate', '0.01', 'points', 1, '每消费1元返多少积分'),
(2006, '注册赠送积分', 'points.register_gift', '100', 'points', 1, '新用户注册赠送积分数量'),
(2007, '用户注册开关', 'security.register_enabled', 'true', 'security', 1, '是否允许新用户注册 true/false'),
(2008, '短信验证码频次限制(秒)', 'security.sms_interval', '60', 'security', 1, '同一手机号两次发送短信的最小间隔秒数'),
(2009, '邮件验证码频次限制(秒)', 'security.email_interval', '60', 'security', 1, '同一邮箱两次发送邮件的最小间隔秒数'),
(2010, '登录失败最大次数', 'security.login_max_retry', '5', 'security', 1, '连续登录失败超过此次数将临时锁定'),
(2011, '登录锁定时间(分钟)', 'security.login_lock_minutes', '30', 'security', 1, '登录失败锁定后的解锁等待时间'),
(2012, '全站维护模式开关', 'maintenance.enabled', 'false', 'maintenance', 1, '开启后仅管理员可访问 true/false'),
(2013, '维护模式提示文案', 'maintenance.message', '系统维护中，预计2小时内恢复，敬请谅解', 'maintenance', 1, '维护模式下用户端展示的提示信息'),
(2014, '维护模式白名单IP', 'maintenance.whitelist_ips', '', 'maintenance', 1, '维护模式下允许访问的IP，多个用逗号分隔'),
(2015, '支付宝支付开关', 'pay.alipay_enabled', 'true', 'pay', 1, '是否启用支付宝支付 true/false'),
(2016, '微信支付开关', 'pay.wechat_enabled', 'true', 'pay', 1, '是否启用微信支付 true/false'),
(2017, '银联支付开关', 'pay.unionpay_enabled', 'false', 'pay', 1, '是否启用银联支付 true/false');

-- ============================================================
-- 8. 系统字典增强数据（来自 init_admin_enhance.sql）
-- ============================================================
INSERT IGNORE INTO t_sys_dict (id, dict_code, dict_name, item_key, item_value, sort, status) VALUES
(802001, 'product_type', '商品类型', 'physical', '实物商品', 1, 1),
(802002, 'product_type', '商品类型', 'virtual', '虚拟商品', 2, 1),
(802003, 'product_type', '商品类型', 'service', '服务商品', 3, 1),
(802004, 'brand', '品牌', 'apple', 'Apple/苹果', 1, 1),
(802005, 'brand', '品牌', 'huawei', 'Huawei/华为', 2, 1),
(802006, 'brand', '品牌', 'xiaomi', 'Xiaomi/小米', 3, 1),
(802007, 'color', '颜色', 'red', '红色', 1, 1),
(802008, 'color', '颜色', 'blue', '蓝色', 2, 1),
(802009, 'color', '颜色', 'black', '黑色', 3, 1),
(802010, 'color', '颜色', 'white', '白色', 4, 1),
(802011, 'color', '颜色', 'green', '绿色', 5, 1),
(802012, 'color', '颜色', 'yellow', '黄色', 6, 1),
(802013, 'size', '尺码', 'S', 'S', 1, 1),
(802014, 'size', '尺码', 'M', 'M', 2, 1),
(802015, 'size', '尺码', 'L', 'L', 3, 1),
(802016, 'size', '尺码', 'XL', 'XL', 4, 1),
(802017, 'size', '尺码', 'XXL', 'XXL', 5, 1),
(802018, 'after_sale_reason', '售后原因', 'quality', '质量问题', 1, 1),
(802019, 'after_sale_reason', '售后原因', 'damage', '商品破损', 2, 1),
(802020, 'after_sale_reason', '售后原因', 'wrong_item', '发错货/漏发', 3, 1),
(802021, 'after_sale_reason', '售后原因', 'not_match', '实物与描述不符', 4, 1),
(802022, 'after_sale_reason', '售后原因', 'not_want', '不想要了', 5, 1),
(802023, 'logistics_company', '物流公司', 'sf', '顺丰速运', 1, 1),
(802024, 'logistics_company', '物流公司', 'yto', '圆通速递', 2, 1),
(802025, 'logistics_company', '物流公司', 'zto', '中通快递', 3, 1),
(802026, 'logistics_company', '物流公司', 'sto', '申通快递', 4, 1),
(802027, 'logistics_company', '物流公司', 'yunda', '韵达快递', 5, 1),
(802028, 'logistics_company', '物流公司', 'jd', '京东物流', 6, 1),
(802029, 'user_tag', '用户标签', 'vip', 'VIP会员', 1, 1),
(802030, 'user_tag', '用户标签', 'new_user', '新用户', 2, 1),
(802031, 'user_tag', '用户标签', 'high_value', '高价值用户', 3, 1),
(802032, 'user_tag', '用户标签', 'active', '活跃用户', 4, 1),
(802033, 'user_tag', '用户标签', 'silent', '沉默用户', 5, 1),
(802034, 'evaluation_level', '评价等级', '1', '很差', 1, 1),
(802035, 'evaluation_level', '评价等级', '2', '较差', 2, 1),
(802036, 'evaluation_level', '评价等级', '3', '一般', 3, 1),
(802037, 'evaluation_level', '评价等级', '4', '较好', 4, 1),
(802038, 'evaluation_level', '评价等级', '5', '很好', 5, 1),
(802039, 'popup_frequency', '弹窗频次', 'once', '仅首次', 1, 1),
(802040, 'popup_frequency', '弹窗频次', 'daily', '每天一次', 2, 1),
(802041, 'popup_frequency', '弹窗频次', 'always', '每次打开', 3, 1),
(802042, 'notice_type', '公告类型', 'system', '系统公告', 1, 1),
(802043, 'notice_type', '公告类型', 'activity', '活动公告', 2, 1),
(802044, 'notice_type', '公告类型', 'maintain', '维护公告', 3, 1),
(802045, 'notice_type', '公告类型', 'policy', '政策变更', 4, 1),
(802046, 'notice_type', '公告类型', 'scroll', '滚动通知', 5, 1),
(802047, 'notice_type', '公告类型', 'banner', '横幅通告', 6, 1);

-- ============================================================
-- 9. 系统弹窗表增强字段（兼容 MySQL 5.7）
-- ============================================================
CALL add_col_if_not_exists('maket_admin', 't_sys_popup', 'frequency', "VARCHAR(20) DEFAULT 'always' COMMENT '展示频次 once/daily/always'");
CALL add_col_if_not_exists('maket_admin', 't_sys_popup', 'target_audience', "TEXT COMMENT '定向人群配置(JSON) {\"userLevels\":[],\"tags\":[],\"regions\":[]}'");
CALL add_col_if_not_exists('maket_admin', 't_sys_popup', 'closeable', "TINYINT DEFAULT 1 COMMENT '是否可关闭 0否 1是'");

-- ============================================================
-- 10. 系统公告表增强字段（兼容 MySQL 5.7）
-- ============================================================
CALL add_col_if_not_exists('maket_admin', 't_sys_notice', 'closeable', "TINYINT DEFAULT 1 COMMENT '是否可关闭 0否 1是'");
CALL add_col_if_not_exists('maket_admin', 't_sys_notice', 'effective_time', "DATETIME COMMENT '生效时间'");
CALL add_col_if_not_exists('maket_admin', 't_sys_notice', 'expire_time', "DATETIME COMMENT '失效时间'");
CALL add_col_if_not_exists('maket_admin', 't_sys_notice', 'priority', "INT DEFAULT 0 COMMENT '优先级 数值越大越靠前'");
CALL add_col_if_not_exists('maket_admin', 't_sys_notice', 'subtitle', "VARCHAR(200) COMMENT '副标题/摘要'");

-- ============================================================
-- 11. 系统渠道表增强字段（兼容 MySQL 5.7）
-- ============================================================
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'channel_group', "VARCHAR(50) DEFAULT 'platform' COMMENT '渠道分组 platform=平台渠道 marketing=推广渠道 payment=支付渠道'");
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'utm_source', "VARCHAR(50) COMMENT 'UTM来源标识'");
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'landing_page', "VARCHAR(500) COMMENT '专属落地页URL'");
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'commission_rule', "TEXT COMMENT '分佣规则配置(JSON)'");
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'tracking_code', "VARCHAR(100) COMMENT '渠道追踪码'");
CALL add_col_if_not_exists('maket_admin', 't_sys_channel', 'description', "VARCHAR(500) COMMENT '渠道说明'");

-- ============================================================
-- 12. 渠道表营销推广渠道初始数据（来自 init_admin_enhance.sql）
-- ============================================================
INSERT IGNORE INTO t_sys_channel (id, channel_code, channel_name, channel_type, channel_group, utm_source, landing_page, description, config, status) VALUES
(803001, 'douyin_feed', '抖音信息流', 'social', 'marketing', 'douyin', '', '抖音信息流广告推广渠道', '{"platform":"douyin","adType":"feed","trackingId":""}', 1),
(803002, 'wechat_moments', '微信朋友圈广告', 'social', 'marketing', 'wechat', '', '微信朋友圈广告投放渠道', '{"platform":"wechat","adType":"moments","trackingId":""}', 1),
(803003, 'baidu_sem', '百度SEM', 'search', 'marketing', 'baidu', '', '百度搜索引擎营销渠道', '{"platform":"baidu","campaignType":"sem","trackingId":""}', 1),
(803004, 'offline_qrcode', '线下扫码', 'offline', 'marketing', 'qrcode', '', '线下扫码推广渠道', '{"type":"qrcode","locations":[],"trackingId":""}', 1),
(803005, 'kuaishou_live', '快手直播', 'live', 'marketing', 'kuaishou', '', '快手直播带货渠道', '{"platform":"kuaishou","type":"live","trackingId":""}', 1),
(803006, 'xiaohongshu_note', '小红书笔记', 'social', 'marketing', 'xiaohongshu', '', '小红书种草笔记推广', '{"platform":"xiaohongshu","type":"note","trackingId":""}', 1);

-- ============================================================
-- 清理辅助存储过程
-- ============================================================
DROP PROCEDURE IF EXISTS add_col_if_not_exists;
