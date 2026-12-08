-- 20261208_01_seed_scheduling_prerequisites.sql
-- 目的：为排课前置校验准备可复用的虚拟数据
-- 1. 按现有排课任务补全教师-课程授课关系（覆盖课程已维护、教师具备资格的场景）
-- 2. 补充 ART / LAB / COMPUTER 类型教室，填平「需专用教室任务数 > 专用教室数」的缺口
--
-- 说明：
-- - 全部使用 NOT EXISTS 判重，可重复执行
-- - 不修改 sys_* 权限数据，不删除任何业务数据
-- - 回滚：删除 res_teacher_course 中本轮新增的关系，以及 res_classroom 中 code 以 SE26B01-ART / -LAB / -CMP 开头的行

-- 1. 补全授课关系：教师 × 课程 去重，范围取任务上的校区/学院/学段
INSERT INTO `res_teacher_course`
(`teacher_id`, `course_id`, `campus_id`, `college_id`, `stage_id`, `priority_level`, `created_at`, `updated_at`, `deleted`)
SELECT DISTINCT t.`teacher_id`, t.`course_id`, t.`campus_id`, t.`college_id`, t.`stage_id`, 1, NOW(), NOW(), 0
FROM `sch_task` t
WHERE t.`deleted` = 0
  AND t.`teacher_id` IS NOT NULL AND t.`teacher_id` > 0
  AND t.`course_id` IS NOT NULL AND t.`course_id` > 0
  AND NOT EXISTS (
      SELECT 1 FROM `res_teacher_course` tc
      WHERE tc.`deleted` = 0 AND tc.`teacher_id` = t.`teacher_id` AND tc.`course_id` = t.`course_id`
  );

-- 2. 补充专用教室：ART 2 间、LAB 3 间、COMPUTER 2 间，挂到已有教学楼 SE26B01
INSERT INTO `res_classroom`
(`classroom_code`, `classroom_name`, `campus_id`, `college_id`, `building_id`, `floor_no`, `room_type`, `seat_count`, `is_shared`, `status`, `created_at`, `updated_at`, `deleted`)
SELECT src.`code`, src.`name`, 16, 16, 32, 1, src.`room_type`, 50, 1, 1, NOW(), NOW(), 0
FROM (
    SELECT 'SE26B01-ART01' AS `code`, '美术教室一' AS `name`, 'ART' AS `room_type`
    UNION ALL SELECT 'SE26B01-ART02', '美术教室二', 'ART'
    UNION ALL SELECT 'SE26B01-LAB01', '物理实验室一', 'LAB'
    UNION ALL SELECT 'SE26B01-LAB02', '化学实验室一', 'LAB'
    UNION ALL SELECT 'SE26B01-LAB03', '生物实验室一', 'LAB'
    UNION ALL SELECT 'SE26B01-CMP01', '计算机房一', 'COMPUTER'
    UNION ALL SELECT 'SE26B01-CMP02', '计算机房二', 'COMPUTER'
) src
WHERE NOT EXISTS (
    SELECT 1 FROM `res_classroom` r WHERE r.`deleted` = 0 AND r.`classroom_code` = src.`code`
);

-- 校验：授课关系覆盖全部任务的教师-课程对；专用教室数量不少于需求
SELECT '教师课程对未覆盖数' AS `check_item`,
       COUNT(*) AS `value`
FROM `sch_task` t
WHERE t.`deleted` = 0
  AND NOT EXISTS (
      SELECT 1 FROM `res_teacher_course` tc
      WHERE tc.`deleted` = 0 AND tc.`teacher_id` = t.`teacher_id` AND tc.`course_id` = t.`course_id`
  )
UNION ALL
SELECT '需专用教室任务数', COUNT(*)
FROM `sch_task` t JOIN `res_course` c ON c.`id` = t.`course_id`
WHERE t.`deleted` = 0 AND c.`need_special_room` = 1
UNION ALL
SELECT '专用教室数量', COUNT(*)
FROM `res_classroom` WHERE `deleted` = 0 AND `room_type` IN ('ART', 'LAB', 'COMPUTER', 'SPORTS');
