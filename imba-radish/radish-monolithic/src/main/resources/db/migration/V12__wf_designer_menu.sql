-- ============================================================
-- 流程设计器菜单（自研拖拽式设计器）
--
-- 说明：
-- 1. system/workflow/Designer.vue 为自研可视化设计器（SVG 画布 + 拖拽），
--    直接读写自有 DSL（/workflow/process/designerDsl、/designerSave），不依赖 warm-flow 前端。
-- 2. 本脚本只挂菜单；设计器接口沿用已有权限码 sys_workflow_process_edit，
--    不新增按钮权限，避免同一动作两套鉴权口径。
-- 3. 手工执行（项目 spring.flyway.enabled=false）。
-- ============================================================

INSERT INTO sys_menu
(id, parent_id, create_by, create_time, update_by, update_time, del_flag,
 name, `path`, component, icon, `type`, sort_order, status, visible, quick_entry_flag, remark)
SELECT 2100000000000000107, 1984485400598355969, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0',
       '流程设计器', '/process-designer', 'system/workflow/Designer', 'EditPen', '1', 10, '1', '1', '0',
       'warm-flow 官方可视化设计器，按流程目录选择后在线绘制'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE `path` = '/process-designer');

-- 授予管理员角色（ROLE_ADMIN），否则菜单不显示
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 1984489247068725249, 2100000000000000107
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu
                  WHERE role_id = 1984489247068725249 AND menu_id = 2100000000000000107);
