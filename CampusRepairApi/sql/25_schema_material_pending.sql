-- 第 2 批：维修员缺料待料（挂起）流程
-- 1) 新增状态 WAITING_MATERIAL，维修员在处理中时可上报缺料，材料到货后恢复处理
-- 2) 待料期间 SLA 暂停计时：不计入超时筛选，恢复时按待料时长顺延 sla_deadline_at
-- 3) 学生端可见缺料原因并可点「我已了解」，不阻塞维修员恢复处理
USE campus_repair;

SET @schema_name = DATABASE();

SET @column_exists = (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @schema_name
    AND TABLE_NAME = 'repair_ticket'
    AND COLUMN_NAME = 'material_reason'
);
SET @sql = IF(
  @column_exists = 0,
  'ALTER TABLE repair_ticket ADD COLUMN material_reason VARCHAR(500) NULL COMMENT ''缺料待料原因说明'' AFTER urge_remark',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @schema_name
    AND TABLE_NAME = 'repair_ticket'
    AND COLUMN_NAME = 'material_expected_at'
);
SET @sql = IF(
  @column_exists = 0,
  'ALTER TABLE repair_ticket ADD COLUMN material_expected_at DATETIME NULL COMMENT ''预计材料到货时间'' AFTER material_reason',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @schema_name
    AND TABLE_NAME = 'repair_ticket'
    AND COLUMN_NAME = 'material_pending_at'
);
SET @sql = IF(
  @column_exists = 0,
  'ALTER TABLE repair_ticket ADD COLUMN material_pending_at DATETIME NULL COMMENT ''本次进入待料的时间'' AFTER material_expected_at',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @schema_name
    AND TABLE_NAME = 'repair_ticket'
    AND COLUMN_NAME = 'material_pending_seconds'
);
SET @sql = IF(
  @column_exists = 0,
  'ALTER TABLE repair_ticket ADD COLUMN material_pending_seconds BIGINT NOT NULL DEFAULT 0 COMMENT ''累计待料时长（秒），SLA 已按该时长顺延'' AFTER material_pending_at',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @schema_name
    AND TABLE_NAME = 'repair_ticket'
    AND COLUMN_NAME = 'material_ack_at'
);
SET @sql = IF(
  @column_exists = 0,
  'ALTER TABLE repair_ticket ADD COLUMN material_ack_at DATETIME NULL COMMENT ''学生确认已知晓缺料的时间'' AFTER material_pending_seconds',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @schema_name
    AND TABLE_NAME = 'repair_ticket'
    AND COLUMN_NAME = 'material_ack_by'
);
SET @sql = IF(
  @column_exists = 0,
  'ALTER TABLE repair_ticket ADD COLUMN material_ack_by BIGINT NULL COMMENT ''确认已知晓的学生ID'' AFTER material_ack_at',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @index_exists = (
  SELECT COUNT(*)
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = @schema_name
    AND TABLE_NAME = 'repair_ticket'
    AND INDEX_NAME = 'idx_repair_ticket_material'
);
SET @sql = IF(
  @index_exists = 0,
  'ALTER TABLE repair_ticket ADD INDEX idx_repair_ticket_material (status, material_pending_at)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 历史数据：已有工单的累计待料时长归零兜底（列默认值已为 0，此处仅防手工改表后为 NULL）
UPDATE repair_ticket SET material_pending_seconds = 0 WHERE material_pending_seconds IS NULL;
