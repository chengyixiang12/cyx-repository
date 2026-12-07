-- ============================================================
-- V10: 流程目录表 wf_process（替代 workflow_process 字典）
--
-- 分层约定：
--   wf_process       业务侧事实源，一行一个流程，字段可自由扩展；
--   flow_definition  warm-flow 引擎私有表，版本/发布状态/节点由引擎维护，
--                    只读投影到页面，绝不由业务代码直接增删改。
--   两者仅通过 process_key = flow_code 关联，不存 definition_id（会随版本变化）。
--
-- 注意：application-*.yml 中 spring.flyway.enabled=false，本脚本需手工执行，
--       或临时开启 Flyway 执行后关闭；脚本不含 IF NOT EXISTS，请勿重复执行。
-- ============================================================

CREATE TABLE `wf_process`
(
    `id`                     bigint       NOT NULL COMMENT '主键',
    `create_by`              bigint                DEFAULT NULL COMMENT '创建人',
    `create_time`            datetime              DEFAULT NULL COMMENT '创建时间',
    `update_by`              bigint                DEFAULT NULL COMMENT '修改人',
    `update_time`            datetime              DEFAULT NULL COMMENT '修改时间',
    `del_flag`               char(1)               DEFAULT '0' COMMENT '逻辑删除（已停用，恒为0，仅兼容历史）',
    `process_key`            varchar(64)  NOT NULL COMMENT '流程编码；= flow_definition.flow_code = wf_instance.process_key',
    `process_name`           varchar(100) NOT NULL COMMENT '流程名称',
    `category`               varchar(64)           DEFAULT NULL COMMENT '流程分类/分组',
    `icon`                   varchar(64)           DEFAULT NULL COMMENT '前端图标名（走主题令牌，不存颜色值）',
    `sort_order`             int          NOT NULL DEFAULT '0' COMMENT '排序，数字越小越靠前',
    `status`                 tinyint      NOT NULL DEFAULT '1' COMMENT '业务启停；1启用 0停用',
    `form_path`              varchar(255)          DEFAULT NULL COMMENT '发起表单/设计器组件路径（预留）',
    `business_key_required`  char(1)               DEFAULT 'N' COMMENT '发起时是否必填业务标识；Y/N',
    `assignee_mode`          varchar(32)           DEFAULT 'MANUAL' COMMENT '默认审批人策略；MANUAL 手选 / DEPT_LEADER 部门负责人',
    `start_permission`       varchar(100)          DEFAULT 'sys_workflow_start' COMMENT '发起权限码',
    `description`            varchar(500)          DEFAULT NULL COMMENT '流程说明（发起页展示）',
    `remark`                 varchar(500)          DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`) USING BTREE,
    UNIQUE KEY `uk_wf_process_key` (`process_key`) USING BTREE,
    KEY `idx_wf_process_status_sort` (`status`, `sort_order`) USING BTREE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '流程目录表（业务侧）';

-- 从数据字典 workflow_process 迁移既有流程类型；字典保留但不再是事实源，
-- 后续所有新增/编辑都走 wf_process 管理页。
INSERT INTO wf_process
(id, create_by, create_time, update_by, update_time, del_flag,
 process_key, process_name, category, icon, sort_order, status,
 form_path, business_key_required, assignee_mode, start_permission, description, remark)
SELECT d.id,
       1984481955388682242,
       NOW(),
       1984481955388682242,
       NOW(),
       '0',
       d.value,
       d.label,
       NULL,
       NULL,
       IFNULL(d.sort_order, 0),
       IFNULL(d.status, 1),
       NULL,
       'N',
       'MANUAL',
       'sys_workflow_start',
       NULL,
       CONCAT('由字典 workflow_process 迁移；原备注：', IFNULL(d.remark, ''))
FROM sys_dict_data d
         JOIN sys_dict_type t ON d.dict_type_id = t.id
WHERE t.dict_type = 'workflow_process'
  AND NOT EXISTS (SELECT 1 FROM wf_process p WHERE p.process_key = d.value);

-- 若字典里没有任何流程类型，至少给一条通用串行流程，避免管理页/下拉空白。
INSERT INTO wf_process
(id, create_by, create_time, update_by, update_time, del_flag,
 process_key, process_name, category, icon, sort_order, status,
 form_path, business_key_required, assignee_mode, start_permission, description, remark)
SELECT 2100000000000000003, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0',
       'radish_serial', '通用串行审批', '通用', NULL, 0, 1,
       NULL, 'N', 'MANUAL', 'sys_workflow_start', '两级串行审批默认流程', '字典无流程类型时的兜底数据'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM wf_process);

-- 流程定义管理菜单（挂在 V1 的「系统管理」目录下；如需挪到自定义工作流目录，改 parent_id 即可）
INSERT INTO sys_menu
(id, parent_id, create_by, create_time, update_by, update_time, del_flag,
 name, `path`, component, icon, `type`, sort_order, status, visible, quick_entry_flag, remark)
SELECT 2100000000000000101, 1984485400598355969, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0',
       '流程定义', '/process', 'system/workflow/ProcessDefinition', 'Connection', '1', 9, '1', '1', '1',
       '流程目录与引擎定义发布状态管理'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE `path` = '/process');

-- 按钮权限码
INSERT INTO sys_permission
(id, create_by, create_time, update_by, update_time, del_flag, name, code, `type`, status, description)
SELECT 2100000000000000102, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0',
       '流程定义查看', 'sys_workflow_process_page', '2', '1', '流程目录列表与详情'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'sys_workflow_process_page');

INSERT INTO sys_permission
(id, create_by, create_time, update_by, update_time, del_flag, name, code, `type`, status, description)
SELECT 2100000000000000103, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0',
       '新增流程定义', 'sys_workflow_process_add', '2', '1', NULL
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'sys_workflow_process_add');

INSERT INTO sys_permission
(id, create_by, create_time, update_by, update_time, del_flag, name, code, `type`, status, description)
SELECT 2100000000000000104, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0',
       '编辑流程定义', 'sys_workflow_process_edit', '2', '1', NULL
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'sys_workflow_process_edit');

INSERT INTO sys_permission
(id, create_by, create_time, update_by, update_time, del_flag, name, code, `type`, status, description)
SELECT 2100000000000000105, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0',
       '删除流程定义', 'sys_workflow_process_del', '2', '1', NULL
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'sys_workflow_process_del');

INSERT INTO sys_permission
(id, create_by, create_time, update_by, update_time, del_flag, name, code, `type`, status, description)
SELECT 2100000000000000106, 1984481955388682242, NOW(), 1984481955388682242, NOW(), '0',
       '流程发布管理', 'sys_workflow_process_publish', '2', '1', '发布/取消发布/复制/导入导出定义'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE code = 'sys_workflow_process_publish');

-- 授予管理员角色（ROLE_ADMIN）
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 1984489247068725249, p.id
FROM sys_permission p
WHERE p.code IN ('sys_workflow_process_page', 'sys_workflow_process_add',
                 'sys_workflow_process_edit', 'sys_workflow_process_del',
                 'sys_workflow_process_publish')
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission rp
                  WHERE rp.role_id = 1984489247068725249 AND rp.permission_id = p.id);
