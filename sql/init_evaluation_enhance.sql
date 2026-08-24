-- ==========================================
-- 评价表增强：商家回复、申诉、店铺关联
-- ==========================================
USE maket_product;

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

CALL add_col_if_not_exists('maket_product', 't_product_evaluation', 'reply_content', "VARCHAR(500) COMMENT '商家回复内容'");
CALL add_col_if_not_exists('maket_product', 't_product_evaluation', 'reply_time', "DATETIME COMMENT '回复时间'");
CALL add_col_if_not_exists('maket_product', 't_product_evaluation', 'appeal_reason', "VARCHAR(500) COMMENT '申诉理由'");
CALL add_col_if_not_exists('maket_product', 't_product_evaluation', 'appeal_status', "TINYINT DEFAULT 0 COMMENT '申诉状态 0无 1申诉中 2通过 3驳回'");
CALL add_col_if_not_exists('maket_product', 't_product_evaluation', 'store_id', "BIGINT COMMENT '店铺ID'");

DROP PROCEDURE IF EXISTS add_col_if_not_exists;
