-- 检查并添加 published 列到 schedule 表
-- 此脚本在 MySQL 中安全执行

SET @dbname = DATABASE();
SET @tablename = "schedule";
SET @columnname = "published";
SET @preparedStatement = (
    SELECT IF(
        (
            SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
            WHERE TABLE_SCHEMA = @dbname
            AND TABLE_NAME = @tablename
            AND COLUMN_NAME = @columnname
        ) > 0,
        "SELECT 1",
        CONCAT("ALTER TABLE ", @tablename, " ADD COLUMN ", @columnname, " BOOLEAN NOT NULL DEFAULT FALSE")
    )
);

PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 确保 published 字段值正确
UPDATE schedule SET published = TRUE WHERE status = 'PUBLISHED' AND published = FALSE;
UPDATE schedule SET published = FALSE WHERE status != 'PUBLISHED' AND published = TRUE;
