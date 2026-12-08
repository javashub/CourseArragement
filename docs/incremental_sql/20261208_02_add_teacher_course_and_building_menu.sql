-- 20261208_02_add_teacher_course_and_building_menu.sql
-- 目的：
-- 1. 新增「基础数据 → 授课关系」菜单与页面权限点
-- 2. 新增「基础数据 → 教学楼」菜单与页面权限点
-- 3. 授予 ADMIN 角色，教师与学生不可见
--
-- 说明：
-- - 脚本可重复执行：先按主键/编码删除旧行再插入
-- - menu id 940034 / 940035、permission id 930031 / 930032 为当前最大 id 之后的顺延值
-- - 回滚：删除本脚本插入的两条菜单、两条权限及对应授权行即可

DELETE FROM `sys_role_menu` WHERE `menu_id` IN (940034, 940035);
DELETE FROM `sys_role_permission` WHERE `permission_id` IN (930031, 930032);
DELETE FROM `sys_menu` WHERE `id` IN (940034, 940035) OR `menu_code` IN ('teacher-course', 'building');
DELETE FROM `sys_permission` WHERE `id` IN (930031, 930032) OR `permission_code` IN ('page:teacher-course:view', 'page:building:view');

INSERT INTO `sys_permission`
(`id`, `permission_code`, `permission_name`, `permission_type`, `resource_path`, `http_method`, `status`, `remark`, `created_at`, `updated_at`, `deleted`)
VALUES
(930031, 'page:teacher-course:view', '查看授课关系', 'PAGE', '/base-data/teacher-courses', 'GET', 1, '教师可授课程关系页面权限', NOW(), NOW(), 0),
(930032, 'page:building:view', '查看教学楼', 'PAGE', '/base-data/buildings', 'GET', 1, '教学楼档案页面权限', NOW(), NOW(), 0);

INSERT INTO `sys_menu`
(`id`, `menu_code`, `parent_id`, `menu_name`, `menu_type`, `route_name`, `route_path`, `component_path`, `icon`, `permission_code`, `is_hidden`, `is_keep_alive`, `sort_no`, `status`, `remark`, `created_at`, `updated_at`, `deleted`)
VALUES
(940034, 'teacher-course', 940009, '授课关系', 'MENU', 'TeacherCoursePage', '/base-data/teacher-courses', 'views/base/TeacherCourseView.vue', 'Connection', 'page:teacher-course:view', 0, 1, 5, 1, '维护教师可授课程，是排课资格校验的数据来源', NOW(), NOW(), 0),
(940035, 'building', 940009, '教学楼', 'MENU', 'BuildingPage', '/base-data/buildings', 'views/base/BuildingView.vue', 'OfficeBuilding', 'page:building:view', 0, 1, 6, 1, '教学楼档案，教室的归属单位', NOW(), NOW(), 0);

INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `created_at`, `updated_at`, `deleted`)
SELECT 920001, m.`id`, NOW(), NOW(), 0
FROM `sys_menu` m
WHERE m.`id` IN (940034, 940035)
  AND NOT EXISTS (SELECT 1 FROM `sys_role_menu` rm WHERE rm.`role_id` = 920001 AND rm.`menu_id` = m.`id` AND rm.`deleted` = 0);

INSERT INTO `sys_role_permission` (`role_id`, `permission_id`, `created_at`, `updated_at`, `deleted`)
SELECT 920001, p.`id`, NOW(), NOW(), 0
FROM `sys_permission` p
WHERE p.`id` IN (930031, 930032)
  AND NOT EXISTS (SELECT 1 FROM `sys_role_permission` rp WHERE rp.`role_id` = 920001 AND rp.`permission_id` = p.`id` AND rp.`deleted` = 0);

-- 校验：两条菜单、两条权限、两条授权
SELECT m.`id`, m.`menu_name`, m.`route_path`, m.`permission_code`
FROM `sys_menu` m
WHERE m.`id` IN (940034, 940035) AND m.`deleted` = 0;
