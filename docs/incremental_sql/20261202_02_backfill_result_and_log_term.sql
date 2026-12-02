-- 20261202_02_backfill_result_and_log_term.sql
-- 目的：
-- 1. 按排课任务回填 sch_schedule_result 的 term_id / school_year_id
-- 2. 按源结果回填 sch_schedule_adjust_log 的 term_id / school_year_id
-- 3. 为三张表的 term_id 建索引，支撑按学期查询
--
-- 说明：
-- - 脚本可重复执行：回填只处理 0/空值，索引前判存
-- - 任务或学期缺失时不会强行写值，而是进入清单由人工确认

-- 1) 结果：按任务回填（任务即使已软删仍可取到学期）
UPDATE `sch_schedule_result` r
JOIN `sch_task` t ON t.`id` = r.`task_id`
SET r.`term_id` = t.`term_id`,
    r.`school_year_id` = t.`school_year_id`
WHERE (r.`term_id` IS NULL OR r.`term_id` = 0)
  AND t.`term_id` IS NOT NULL AND t.`term_id` <> 0;

-- 2) 结果：任务上也没有学期时，按 remark 的学期文本匹配档案
UPDATE `sch_schedule_result` r
JOIN `org_term` t ON t.`semester_text` = r.`remark` AND t.`deleted` = 0
SET r.`term_id` = t.`id`,
    r.`school_year_id` = t.`school_year_id`
WHERE (r.`term_id` IS NULL OR r.`term_id` = 0);

-- 3) 结果：仍无法回填的清单
SELECT r.`id`, r.`task_id`, r.`remark` AS semester_text
FROM `sch_schedule_result` r
WHERE (r.`term_id` IS NULL OR r.`term_id` = 0) AND r.`deleted` = 0;

-- 4) 调课日志补 school_year_id（规范要求调课日志同时记学年与学期）
SET @col_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sch_schedule_adjust_log' AND COLUMN_NAME = 'school_year_id'
);
SET @ddl := IF(@col_exists = 0,
  'ALTER TABLE `sch_schedule_adjust_log` ADD COLUMN `school_year_id` bigint DEFAULT NULL COMMENT ''所属学年ID'' AFTER `term_id`',
  'SELECT ''sch_schedule_adjust_log.school_year_id 已存在，跳过'' AS message');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 5) 调课日志：按源结果回填
UPDATE `sch_schedule_adjust_log` a
JOIN `sch_schedule_result` r ON r.`id` = a.`source_result_id`
SET a.`term_id` = r.`term_id`,
    a.`school_year_id` = r.`school_year_id`
WHERE (a.`term_id` IS NULL OR a.`term_id` = 0);

-- 6) 调课日志：仍无法回填的清单
SELECT a.`id`, a.`adjust_code`, a.`source_result_id`
FROM `sch_schedule_adjust_log` a
WHERE (a.`term_id` IS NULL OR a.`term_id` = 0) AND a.`deleted` = 0;

-- 7) 索引（幂等）
SET @exists := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sch_schedule_result' AND INDEX_NAME = 'idx_sch_result_term');
SET @ddl := IF(@exists = 0,
  'ALTER TABLE `sch_schedule_result` ADD KEY `idx_sch_result_term` (`term_id`)',
  'SELECT ''idx_sch_result_term 已存在'' AS message');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exists := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sch_schedule_run_log' AND INDEX_NAME = 'idx_sch_runlog_term');
SET @ddl := IF(@exists = 0,
  'ALTER TABLE `sch_schedule_run_log` ADD KEY `idx_sch_runlog_term` (`term_id`)',
  'SELECT ''idx_sch_runlog_term 已存在'' AS message');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exists := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sch_schedule_adjust_log' AND INDEX_NAME = 'idx_sch_adjust_term');
SET @ddl := IF(@exists = 0,
  'ALTER TABLE `sch_schedule_adjust_log` ADD KEY `idx_sch_adjust_term` (`term_id`)',
  'SELECT ''idx_sch_adjust_term 已存在'' AS message');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 8) 校验
SELECT COUNT(*) AS results_total,
       SUM(`term_id` IS NULL OR `term_id` = 0) AS term_zero,
       SUM(`school_year_id` IS NULL OR `school_year_id` = 0) AS year_zero
FROM `sch_schedule_result` WHERE `deleted` = 0;
