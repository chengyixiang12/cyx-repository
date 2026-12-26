-- 公告模块权限与菜单初始化
-- CustomPermissionService：权限码不存在或禁用时默认放行；启用后按角色权限码匹配
INSERT IGNORE INTO `sys_permission` (`id`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `name`, `code`, `type`, `status`, `description`) VALUES
(2132000000000000001, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0', '查看公告', 'sys_announcement_view', '1', '1', '公告列表/详情'),
(2132000000000000002, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0', '新增公告', 'sys_announcement_add', '2', '1', ''),
(2132000000000000003, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0', '编辑公告', 'sys_announcement_edit', '2', '1', '编辑/发布/撤回草稿'),
(2132000000000000004, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0', '删除公告', 'sys_announcement_del', '2', '1', '');

-- 管理员角色（ROLE_ADMIN）默认拥有全部公告权限
INSERT IGNORE INTO `sys_role_permission` (`role_id`, `permission_id`) VALUES
(1984489247068725249, 2132000000000000001),
(1984489247068725249, 2132000000000000002),
(1984489247068725249, 2132000000000000003),
(1984489247068725249, 2132000000000000004);

-- 公告管理菜单：挂在「系统管理」目录下，不自动授予任何角色，需在「角色管理 → 赋予菜单」手动勾选
INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `name`, `path`, `component`, `icon`, `type`, `sort_order`, `status`, `visible`, `remark`, `quick_entry_flag`)
VALUES (2132000000000000101, 1984485400598355969, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0', '公告管理', '/announcement', 'system/Announcement', 'Bell', '3', 12, '1', '1', '管理登录页公告', '0');
