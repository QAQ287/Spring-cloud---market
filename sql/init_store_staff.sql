-- ============================================================
-- 商家子账号表：t_store_staff
-- 作用：存储商家端子账号（管理员/运营/客服/仓管）与店铺的关联关系
-- 说明：
--   1. 使用 IF NOT EXISTS，表已存在则不创建
--   2. 兼容 MySQL 5.7（不依赖 ADD COLUMN IF NOT EXISTS）
--   3. t_user.user_id 与本表 user_id 关联，t_store.id 与本表 store_id 关联
-- 前置依赖：init.sql 已执行（t_store、t_user 已存在）
-- ============================================================

USE maket_store;

CREATE TABLE IF NOT EXISTS t_store_staff (
    id BIGINT PRIMARY KEY COMMENT '主键ID',
    store_id BIGINT NOT NULL COMMENT '店铺ID，关联 t_store.id',
    user_id BIGINT NOT NULL COMMENT '子账号用户ID，关联 maket_auth.t_user.id',
    role VARCHAR(20) NOT NULL DEFAULT 'operator' COMMENT '角色：admin(管理员)/operator(运营)/cs(客服)/warehouse(仓管)',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0禁用 1正常',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    create_by VARCHAR(50) COMMENT '创建人',
    update_by VARCHAR(50) COMMENT '更新人',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除 1已删除',
    UNIQUE KEY uk_store_user (store_id, user_id, deleted),
    INDEX idx_store_id (store_id),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商家子账号表';
