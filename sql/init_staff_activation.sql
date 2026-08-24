-- ==========================================
-- 员工激活字段：为 t_user 表增加激活相关字段
-- 在 init.sql 基础上执行
-- ==========================================
USE maket_auth;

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

CALL add_col_if_not_exists('maket_auth', 't_user', 'activation_token', "VARCHAR(64) COMMENT '一次性激活Token'");
CALL add_col_if_not_exists('maket_auth', 't_user', 'activation_expire_time', "DATETIME COMMENT 'Token过期时间'");

DROP PROCEDURE IF EXISTS add_col_if_not_exists;

ALTER TABLE t_user
    MODIFY COLUMN status TINYINT DEFAULT 1 COMMENT '状态 0禁用 1正常 2待激活';
