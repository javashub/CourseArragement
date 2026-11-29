-- 20261129_02_add_cfg_time_slot_group.sql
-- 目的：
-- 1. 新增 cfg_time_slot_group，承载「上午 / 下午 / 晚间」等时段分组的编码、名称、排序与起止时间
-- 2. 按现有 cfg_time_slot.time_group 去重回填，保证升级后历史规则也能在配置中心按分组展示与校验
--
-- 背景：
-- - 设计方案 9.6 规划了 cfg_time_slot_group，但库中一直不存在，时段划分只存在于前端常量与
--   cfg_time_slot.time_group 字符串里，导致不同学段无法自定义分组名称与顺序
-- - 本次只新增表并回填，不改 cfg_time_slot 结构；算法仍只读 is_teaching / is_fixed_break
--
-- 说明：
-- - 脚本可重复执行：建表用 IF NOT EXISTS，回填带 NOT EXISTS 去重

CREATE TABLE IF NOT EXISTS `cfg_time_slot_group` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `schedule_rule_id` bigint NOT NULL COMMENT '所属排课规则',
  `group_code` varchar(32) NOT NULL COMMENT '分组编码：MORNING / AFTERNOON / NIGHT / 自定义',
  `group_name` varchar(32) NOT NULL COMMENT '分组名称：上午 / 下午 / 晚间',
  `sort_no` int NOT NULL DEFAULT 0 COMMENT '展示顺序',
  `start_time_text` varchar(8) DEFAULT NULL COMMENT '该组最早开始时间',
  `end_time_text` varchar(8) DEFAULT NULL COMMENT '该组最晚结束时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注（与其它 cfg 表保持一致的审计字段）',
  `created_by` bigint DEFAULT NULL,
  `updated_by` bigint DEFAULT NULL,
  `created_at` datetime DEFAULT NULL,
  `updated_at` datetime DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除：1 删除 / 0 正常',
  PRIMARY KEY (`id`),
  KEY `idx_slot_group_rule` (`schedule_rule_id`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='时间片时段分组';

-- 表已存在时补列：MySQL 8 不支持 ADD COLUMN IF NOT EXISTS，用 information_schema 判断
SET @col_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'cfg_time_slot_group'
    AND COLUMN_NAME = 'remark'
);
SET @ddl := IF(@col_exists = 0,
  'ALTER TABLE `cfg_time_slot_group` ADD COLUMN `remark` varchar(255) DEFAULT NULL COMMENT ''备注''',
  'SELECT ''cfg_time_slot_group.remark 已存在，跳过'' AS message');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 回填：按每条规则已使用的时间分组生成一行，名称与顺序沿用现有约定
INSERT INTO `cfg_time_slot_group`
(`schedule_rule_id`, `group_code`, `group_name`, `sort_no`, `start_time_text`, `end_time_text`, `created_at`, `updated_at`, `deleted`)
SELECT t.`schedule_rule_id`,
       t.`time_group`,
       CASE t.`time_group`
         WHEN 'MORNING' THEN '上午'
         WHEN 'AFTERNOON' THEN '下午'
         WHEN 'NIGHT' THEN '晚间'
         WHEN 'EVENING' THEN '晚间'
         ELSE t.`time_group`
       END,
       CASE t.`time_group`
         WHEN 'MORNING' THEN 1
         WHEN 'AFTERNOON' THEN 2
         WHEN 'NIGHT' THEN 3
         WHEN 'EVENING' THEN 3
         ELSE 9
       END,
       MIN(t.`start_time_text`),
       MAX(t.`end_time_text`),
       NOW(),
       NOW(),
       0
FROM `cfg_time_slot` t
WHERE t.`deleted` = 0
  AND t.`time_group` IS NOT NULL
  AND t.`time_group` <> ''
  AND NOT EXISTS (
    SELECT 1 FROM `cfg_time_slot_group` g
    WHERE g.`schedule_rule_id` = t.`schedule_rule_id`
      AND g.`group_code` = t.`time_group`
      AND g.`deleted` = 0
  )
GROUP BY t.`schedule_rule_id`, t.`time_group`;

-- 校验：每条规则的分组应覆盖其时间片用到的全部 time_group
SELECT t.`schedule_rule_id`,
       t.`time_group` AS missing_group
FROM `cfg_time_slot` t
LEFT JOIN `cfg_time_slot_group` g
       ON g.`schedule_rule_id` = t.`schedule_rule_id`
      AND g.`group_code` = t.`time_group`
      AND g.`deleted` = 0
WHERE t.`deleted` = 0
  AND t.`time_group` IS NOT NULL
  AND t.`time_group` <> ''
  AND g.`id` IS NULL
GROUP BY t.`schedule_rule_id`, t.`time_group`;
