-- 20261129_03_dedupe_cfg_feature_toggle.sql
-- 目的：
-- 1. 合并 cfg_feature_toggle 中「同一开关编码 + 同一作用域」的重复行，每个组合只保留一条
-- 2. 为后续按（编码 + 作用域）upsert 的写入方式准备好干净底数
--
-- 背景：
-- - 现有 14 行数据只对应 7 个 toggle_code，重复来源是历史批量保存按前端 id 判断 insert/update
-- - 重复行会被前端 merge 掩盖，但会导致开关名称/备注不一致，也让「继承合并」无法确定取值
--
-- 说明：
-- - 保留规则：updated_at 最新的一条；updated_at 相同则保留 id 最大的一条
-- - 执行前把整表备份到 cfg_feature_toggle_bak_20261129，便于回滚
-- - 脚本可重复执行：重复执行时没有多余行，DELETE 影响 0 行

CREATE TABLE IF NOT EXISTS `cfg_feature_toggle_bak_20261129` AS
SELECT * FROM `cfg_feature_toggle`;

-- 1) 输出重复清单，便于人工复核将保留哪一条
SELECT `toggle_code`,
       IFNULL(`campus_id`, 0) AS campus_id,
       IFNULL(`college_id`, 0) AS college_id,
       IFNULL(`stage_id`, 0) AS stage_id,
       IFNULL(`term_id`, 0) AS term_id,
       COUNT(*) AS dup_count,
       SUBSTRING_INDEX(GROUP_CONCAT(`id` ORDER BY `updated_at` DESC, `id` DESC), ',', 1) AS keep_id
FROM `cfg_feature_toggle`
WHERE `deleted` = 0
GROUP BY `toggle_code`, IFNULL(`campus_id`, 0), IFNULL(`college_id`, 0), IFNULL(`stage_id`, 0), IFNULL(`term_id`, 0)
HAVING COUNT(*) > 1;

-- 2) 删除重复行，仅保留 keep_id
DELETE t
FROM `cfg_feature_toggle` t
JOIN (
    SELECT `toggle_code`,
           IFNULL(`campus_id`, 0) AS campus_key,
           IFNULL(`college_id`, 0) AS college_key,
           IFNULL(`stage_id`, 0) AS stage_key,
           IFNULL(`term_id`, 0) AS term_key,
           SUBSTRING_INDEX(GROUP_CONCAT(`id` ORDER BY `updated_at` DESC, `id` DESC), ',', 1) AS keep_id
    FROM `cfg_feature_toggle`
    WHERE `deleted` = 0
    GROUP BY `toggle_code`, IFNULL(`campus_id`, 0), IFNULL(`college_id`, 0), IFNULL(`stage_id`, 0), IFNULL(`term_id`, 0)
    HAVING COUNT(*) > 1
) d
  ON d.`toggle_code` = t.`toggle_code`
 AND d.`campus_key` = IFNULL(t.`campus_id`, 0)
 AND d.`college_key` = IFNULL(t.`college_id`, 0)
 AND d.`stage_key` = IFNULL(t.`stage_id`, 0)
 AND d.`term_key` = IFNULL(t.`term_id`, 0)
 AND t.`id` <> d.`keep_id`
WHERE t.`deleted` = 0;

-- 3) 校验：应返回空集
SELECT `toggle_code`, COUNT(*) AS cnt
FROM `cfg_feature_toggle`
WHERE `deleted` = 0
GROUP BY `toggle_code`
HAVING COUNT(*) > 1;
