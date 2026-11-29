-- 20261129_01_normalize_campus_region_codes.sql
-- 目的：
-- 1. 把 org_campus 早期示例数据里的 6 位区划编码（省 XX0000、市 XXXX00）归一为
--    行政区划字典现有规则：省 2 位、市 4 位、区县 6 位（如 42 / 4201 / 420111）
-- 2. 让校区表单的省 / 市 / 区县三级下拉能按编码回显中文名称，而不是退化成显示编码
--
-- 背景：
-- - org_region_division 的 region_code 采用 2/4/6 位分级编码（20261123_01 导入）
-- - 校区示例数据仍沿用旧的 6 位编码（420000 / 420100 / 310000 / 310100），
--   字典中查不到，编辑时只能按码兜底显示
-- - 区县编码本身就是 6 位，与字典一致，保持不变
--
-- 说明：
-- - 只转换目标编码在 org_region_division 中真实存在且未软停用的记录，避免把未知编码改错
-- - 脚本可重复执行：转换后长度已是 2/4 位，不满足 CHAR_LENGTH = 6，不会被二次截断

-- 第一步：省编码 XX0000 → XX
UPDATE org_campus c
JOIN org_region_division p
  ON p.region_code = LEFT(c.province_code, 2)
 AND p.region_level = 1
 AND p.deleted = 0
SET c.province_code = LEFT(c.province_code, 2),
    c.updated_at = NOW()
WHERE c.deleted = 0
  AND CHAR_LENGTH(c.province_code) = 6;

-- 第二步：市编码 XXXX00 → XXXX，并要求其父级等于已归一的省编码
UPDATE org_campus c
JOIN org_region_division ct
  ON ct.region_code = LEFT(c.city_code, 4)
 AND ct.region_level = 2
 AND ct.parent_code = c.province_code
 AND ct.deleted = 0
SET c.city_code = LEFT(c.city_code, 4),
    c.updated_at = NOW()
WHERE c.deleted = 0
  AND CHAR_LENGTH(c.city_code) = 6;

-- 校验：列出仍引用字典外编码的校区（正常情况下只应有省市区为空的记录）
SELECT c.id,
       c.campus_code,
       c.province_code,
       c.city_code,
       c.district_code
FROM org_campus c
LEFT JOIN org_region_division p
       ON p.region_code = c.province_code AND p.deleted = 0
LEFT JOIN org_region_division ct
       ON ct.region_code = c.city_code AND ct.deleted = 0
LEFT JOIN org_region_division d
       ON d.region_code = c.district_code AND d.deleted = 0
WHERE c.deleted = 0
  AND (c.province_code IS NOT NULL AND c.province_code <> '' AND p.id IS NULL
    OR c.city_code IS NOT NULL AND c.city_code <> '' AND ct.id IS NULL
    OR c.district_code IS NOT NULL AND c.district_code <> '' AND d.id IS NULL);
