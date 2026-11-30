-- 20261130_01_add_org_term_semester_text.sql
-- 目的：
-- 1. 为 org_term 增加 semester_text，作为学期对外的稳定文本标识（如 2025-2026-1）
-- 2. 用「学年名 + 学期顺序」回填现有 4 条学期，并核对任务备注里的学期文本
-- 3. 建唯一索引，保证同一学期不会出现两个文本标识
--
-- 背景：
-- - 库里学期文本目前只存在于 sch_task.remark 的 semester=... 片段，任务分页与学期下拉都靠字符串匹配
-- - 前端手输学期会造出 2025-2026-1 / 2025-2026学年第一学期 这类无法对齐的写法
-- - 本次把文本固化进学期档案，任务与课表统一从这里取
--
-- 说明：
-- - 脚本可重复执行：加列与索引前都做存在性判断，回填只处理空值

-- 1) 加列（MySQL 8 不支持 ADD COLUMN IF NOT EXISTS）
SET @col_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'org_term' AND COLUMN_NAME = 'semester_text'
);
SET @ddl := IF(@col_exists = 0,
  'ALTER TABLE `org_term` ADD COLUMN `semester_text` varchar(32) DEFAULT NULL COMMENT ''学期文本标识，如 2025-2026-1'' AFTER `term_name`',
  'SELECT ''org_term.semester_text 已存在，跳过'' AS message');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2) 回填：学年名去掉「学年」后缀 + 学期顺序（第一/第二/暑期）
UPDATE `org_term` t
JOIN `org_school_year` y ON y.`id` = t.`school_year_id`
SET t.`semester_text` = CONCAT(
    TRIM(SUBSTRING_INDEX(y.`year_name`, '学年', 1)),
    '-',
    CASE
      WHEN t.`term_name` LIKE '%第一学期%' THEN '1'
      WHEN t.`term_name` LIKE '%第二学期%' THEN '2'
      WHEN t.`term_name` LIKE '%暑期%' THEN 'S'
      ELSE '0'
    END)
WHERE t.`deleted` = 0
  AND (t.`semester_text` IS NULL OR t.`semester_text` = '');

-- 3) 核对：任务备注里出现的学期文本必须都能在学期档案中找到
SELECT t.`semester` AS task_semester,
       (SELECT COUNT(*) FROM `org_term` o WHERE o.`semester_text` = t.`semester` AND o.`deleted` = 0) AS matched_terms
FROM (
  SELECT DISTINCT SUBSTRING_INDEX(SUBSTRING_INDEX(`remark`, 'semester=', -1), ',', 1) AS `semester`
  FROM `sch_task`
  WHERE `deleted` = 0
) t
WHERE t.`semester` IS NOT NULL AND t.`semester` <> '';

-- 4) 唯一索引前的重复检查：应返回空集
SELECT `semester_text`, COUNT(*) AS dup_count
FROM `org_term`
WHERE `deleted` = 0 AND `semester_text` IS NOT NULL AND `semester_text` <> ''
GROUP BY `semester_text`
HAVING COUNT(*) > 1;

-- 5) 建唯一索引
SET @idx_exists := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'org_term' AND INDEX_NAME = 'uk_org_term_semester_text'
);
SET @ddl := IF(@idx_exists = 0,
  'ALTER TABLE `org_term` ADD UNIQUE KEY `uk_org_term_semester_text` (`semester_text`)',
  'SELECT ''uk_org_term_semester_text 已存在，跳过'' AS message');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 6) 校验：4 条学期均应有值
SELECT `id`, `term_name`, `semester_text`, `school_year_id` FROM `org_term` WHERE `deleted` = 0 ORDER BY `start_date`;
