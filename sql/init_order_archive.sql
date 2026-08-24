-- ===================================================================
-- 订单归档表 DDL
-- 用途：高并发优化 - 容量治理预案
--       将已完结/取消超过保留期（默认 90 天）的订单从 t_order / t_order_item
--       迁移到 t_order_history / t_order_item_history，保持主表数据规模可控。
--
-- 使用方式：
--   1. 在 maket_order 数据库执行本脚本创建归档表
--   2. 由 OrderArchiveService 定时任务（每天 02:30）自动迁移数据
--   3. 历史订单查询接口可走归档表（如有需要可单独提供查询接口）
-- ===================================================================

-- ----------------------------
-- 订单历史归档表（与 t_order 字段保持一致，去除 version / deleted 字段）
-- ----------------------------
DROP TABLE IF EXISTS `t_order_history`;
CREATE TABLE `t_order_history` (
  `id` bigint NOT NULL COMMENT '主键ID（与原表一致）',
  `order_sn` varchar(64) NOT NULL COMMENT '订单编号',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `store_id` bigint DEFAULT NULL COMMENT '店铺ID',
  `store_name` varchar(128) DEFAULT NULL COMMENT '店铺名称',

  `total_amount` decimal(10,2) DEFAULT '0.00' COMMENT '商品总金额',
  `pay_amount` decimal(10,2) DEFAULT '0.00' COMMENT '实付金额',
  `freight_amount` decimal(10,2) DEFAULT '0.00' COMMENT '运费',
  `discount_amount` decimal(10,2) DEFAULT '0.00' COMMENT '优惠金额',
  `coupon_amount` decimal(10,2) DEFAULT '0.00' COMMENT '优惠券金额',
  `coupon_id` bigint DEFAULT NULL COMMENT '使用的优惠券ID',
  `red_packet_amount` decimal(10,2) DEFAULT '0.00' COMMENT '红包金额',
  `red_packet_id` bigint DEFAULT NULL COMMENT '使用的红包ID',
  `full_reduction_amount` decimal(10,2) DEFAULT '0.00' COMMENT '满减金额',

  `receiver_name` varchar(64) DEFAULT NULL COMMENT '收货人姓名',
  `receiver_phone` varchar(32) DEFAULT NULL COMMENT '收货人电话',
  `receiver_province` varchar(64) DEFAULT NULL COMMENT '省',
  `receiver_city` varchar(64) DEFAULT NULL COMMENT '市',
  `receiver_district` varchar(64) DEFAULT NULL COMMENT '区',
  `receiver_detail_address` varchar(256) DEFAULT NULL COMMENT '详细地址',

  `status` tinyint NOT NULL COMMENT '0待付款 1待发货 2待收货 3已完成 4已取消 5售后中',
  `pay_type` tinyint DEFAULT NULL COMMENT '0微信 1支付宝 2余额',
  `pay_sn` varchar(64) DEFAULT NULL COMMENT '支付流水号',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `delivery_time` datetime DEFAULT NULL COMMENT '发货时间',
  `receive_time` datetime DEFAULT NULL COMMENT '收货时间',
  `complete_time` datetime DEFAULT NULL COMMENT '完结时间',
  `cancel_time` datetime DEFAULT NULL COMMENT '取消时间',
  `cancel_reason` varchar(256) DEFAULT NULL COMMENT '取消原因',

  `express_company` varchar(64) DEFAULT NULL COMMENT '物流公司',
  `express_no` varchar(64) DEFAULT NULL COMMENT '物流单号',

  `remark` varchar(256) DEFAULT NULL COMMENT '买家备注',
  `seller_remark` varchar(256) DEFAULT NULL COMMENT '卖家备注',
  `order_type` tinyint DEFAULT '0' COMMENT '0普通 1秒杀 2拼团 3预售',
  `source` tinyint DEFAULT '0' COMMENT '来源 0PC 1H5 2小程序 3APP',
  `use_points` int DEFAULT '0' COMMENT '使用积分',

  `create_time` datetime DEFAULT NULL COMMENT '原表创建时间（归档保留）',
  `update_time` datetime DEFAULT NULL COMMENT '原表更新时间（归档保留）',
  `create_by` varchar(64) DEFAULT NULL,
  `update_by` varchar(64) DEFAULT NULL,
  `archive_time` datetime NOT NULL COMMENT '归档时间（本次迁移到归档表的时间）',

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_sn` (`order_sn`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_store_id` (`store_id`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`),
  KEY `idx_archive_time` (`archive_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单历史归档表（只读，由 OrderArchiveService 定时迁移）';


-- ----------------------------
-- 订单明细历史归档表（与 t_order_item 字段保持一致，去除 version / deleted 字段）
-- ----------------------------
DROP TABLE IF EXISTS `t_order_item_history`;
CREATE TABLE `t_order_item_history` (
  `id` bigint NOT NULL COMMENT '主键ID（与原表一致）',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `order_sn` varchar(64) NOT NULL COMMENT '订单编号',
  `spu_id` bigint DEFAULT NULL COMMENT '商品SPU ID',
  `sku_id` bigint DEFAULT NULL COMMENT '商品SKU ID',
  `product_name` varchar(256) DEFAULT NULL COMMENT '商品名称',
  `product_image` varchar(512) DEFAULT NULL COMMENT '商品主图',
  `sku_spec` varchar(256) DEFAULT NULL COMMENT 'SKU规格',
  `price` decimal(10,2) DEFAULT '0.00' COMMENT '单价',
  `quantity` int DEFAULT '1' COMMENT '购买数量',
  `total_price` decimal(10,2) DEFAULT '0.00' COMMENT '小计',
  `store_id` bigint DEFAULT NULL COMMENT '店铺ID',
  `is_refund` tinyint DEFAULT '0' COMMENT '是否退款 0否 1是',

  `create_time` datetime DEFAULT NULL COMMENT '原表创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '原表更新时间',
  `create_by` varchar(64) DEFAULT NULL,
  `update_by` varchar(64) DEFAULT NULL,
  `archive_time` datetime NOT NULL COMMENT '归档时间',

  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_order_sn` (`order_sn`),
  KEY `idx_sku_id` (`sku_id`),
  KEY `idx_store_id` (`store_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细历史归档表（只读）';
