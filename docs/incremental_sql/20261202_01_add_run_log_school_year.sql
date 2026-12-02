-- 20261202_01_add_run_log_school_year.sql
-- 目的：
-- 1. 为 sch_schedule_run_log 增加 school_year_id，使执行记录具备完整学年维度
-- 2. 先按 term_id 关联学期回填学年，term_id 为 0 时按 remark 里的学期文本匹配
-- 3. 输出仍无法回填的记录，便于人工确认
--
-- 说明：
-- - 脚本可重复执行：加列前判存，回填只处理空值或 0
-- - 学校若尚未维护学期档案，回填会留空并进入清单，不影响后续手工处理

-- 1) 加列
SET @col_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sch_schedule_run_log' AND COLUMN_NAME = 'school_year_id'
);
SET @ddl := IF(@col_exists = 0,
  'ALTER TABLE `sch_schedule_run_log` ADD COLUMN `school_year_id` bigint DEFAULT NULL COMMENT ''所属学年ID'' AFTER `term_id`',
  'SELECT ''sch_schedule_run_log.school_year_id 已存在，跳过'' AS message');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2) 按 term_id 回填
UPDATE `sch_schedule_run_log` l
JOIN `org_term` t ON t.`id` = l.`term_id`
SET l.`school_year_id` = t.`school_year_id`
WHERE (l.`school_year_id` IS NULL OR l.`school_year_id` = 0);

-- 3) term_id 缺失时按 remark 的学期文本回填 term_id 与学年
UPDATE `sch_schedule_run_log` l
JOIN `org_term` t ON t.`semester_text` = l.`remark` AND t.`deleted` = 0
SET l.`term_id` = t.`id`,
    l.`school_year_id` = t.`school_year_id`
WHERE (l.`term_id` IS NULL OR l.`term_id` = 0);

-- 4) 清单：仍无法回填的记录
SELECT l.`id`, l.`run_code`, l.`term_id`, l.`remark` AS semester_text
FROM `sch_schedule_run_log` l
WHERE (l.`school_year_id` IS NULL OR l.`school_year_id` = 0)
  AND l.`deleted` = 0;

-- 5) 校验
SELECT COUNT(*) AS total,
       SUM(l.`term_id` IS NULL OR l.`term_id` = 0) AS term_zero,
       SUM(l.`school_year_id` IS NULL OR l.`school_year_id` = 0) AS year_zero
FROM `sch_schedule_run_log` l WHERE l.`deleted` = 0;
