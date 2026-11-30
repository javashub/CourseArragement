-- 20261130_02_add_academic_calendar_menu.sql
-- 目的：
-- 1. 新增「组织架构 → 学年学期」菜单与页面权限点
-- 2. 授予 ADMIN 角色菜单与权限，保证管理员可见、教师与学生不可见
--
-- 背景：
-- - org_school_year / org_term 已有数据，但一直没有入口页面
-- - 学年学期是排课任务与系统配置的学期来源，属于管理员能力
--
-- 说明：
-- - 脚本可重复执行：先按主键删除旧行再插入
-- - menu id 940033、permission id 930030 为当前最大 id 之后的顺延值

DELETE FROM `sys_role_menu` WHERE `menu_id` = 940033;
DELETE FROM `sys_role_permission` WHERE `permission_id` = 930030;
DELETE FROM `sys_menu` WHERE `id` = 940033 OR `menu_code` = 'academic-calendar';
DELETE FROM `sys_permission` WHERE `id` = 930030 OR `permission_code` = 'page:academic-calendar:view';

INSERT INTO `sys_permission`
(`id`, `permission_code`, `permission_name`, `permission_type`, `resource_path`, `http_method`, `status`, `remark`, `created_at`, `updated_at`, `deleted`)
VALUES
(930030, 'page:academic-calendar:view', '查看学年学期', 'PAGE', '/organization/academic-calendar', 'GET', 1, '学年学期页面权限', NOW(), NOW(), 0);

INSERT INTO `sys_menu`
(`id`, `menu_code`, `parent_id`, `menu_name`, `menu_type`, `route_name`, `route_path`, `component_path`, `icon`, `permission_code`, `is_hidden`, `is_keep_alive`, `sort_no`, `status`, `remark`, `created_at`, `updated_at`, `deleted`)
VALUES
(940033, 'academic-calendar', 940012, '学年学期', 'MENU', 'AcademicCalendarPage', '/organization/academic-calendar', 'views/organization/AcademicCalendarView.vue', 'Calendar', 'page:academic-calendar:view', 0, 1, 5, 1, '学年与学期维护，学期是任务与配置的时间口径', NOW(), NOW(), 0);

-- ADMIN 角色授权（教师 / 学生不授予）
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`, `created_at`, `updated_at`, `deleted`)
SELECT 920001, 940033, NOW(), NOW(), 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_menu` WHERE `role_id` = 920001 AND `menu_id` = 940033 AND `deleted` = 0);

INSERT INTO `sys_role_permission` (`role_id`, `permission_id`, `created_at`, `updated_at`, `deleted`)
SELECT 920001, 930030, NOW(), NOW(), 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_permission` WHERE `role_id` = 920001 AND `permission_id` = 930030 AND `deleted` = 0);

-- 校验：菜单与授权都应各有一条
SELECT m.`id`, m.`menu_name`, m.`route_path`, m.`permission_code`
FROM `sys_menu` m
WHERE m.`id` = 940033 AND m.`deleted` = 0;

SELECT rm.`role_id`, rm.`menu_id`
FROM `sys_role_menu` rm
WHERE rm.`menu_id` = 940033 AND rm.`deleted` = 0;
