-- 余额账户与运费模板。在已有库上执行一次即可。
USE maket_user;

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
        WHERE table_schema = p_db AND table_name = p_table AND column_name = p_col
    ) THEN
        SET @sql = CONCAT('ALTER TABLE ', p_db, '.', p_table, ' ADD COLUMN ', p_col, ' ', p_def);
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

CALL add_col_if_not_exists('maket_user', 't_user', 'balance', "DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '账户余额'");
DROP PROCEDURE IF EXISTS add_col_if_not_exists;

CREATE TABLE IF NOT EXISTS t_balance_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  amount DECIMAL(10,2) NOT NULL,
  direction TINYINT NOT NULL COMMENT '1收入 2支出',
  biz_no VARCHAR(64) NOT NULL,
  remark VARCHAR(128) DEFAULT NULL,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_biz_no (biz_no),
  KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='余额流水';

USE maket_product;

CREATE TABLE IF NOT EXISTS t_freight_template (
  id BIGINT NOT NULL,
  name VARCHAR(64) NOT NULL,
  fee DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  status TINYINT DEFAULT 1 COMMENT '1启用',
  create_time DATETIME DEFAULT NULL,
  update_time DATETIME DEFAULT NULL,
  create_by VARCHAR(64) DEFAULT NULL,
  update_by VARCHAR(64) DEFAULT NULL,
  deleted TINYINT DEFAULT 0,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运费模板';

INSERT IGNORE INTO t_freight_template (id, name, fee, status, deleted)
VALUES (1, '按件计费', 8.00, 1, 0), (2, '按重计费', 12.00, 1, 0);
