-- ============================================================
-- V14: 移除 warm-flow 引擎，工作流完全由自研引擎承载
--
-- 背景：
--   warm-flow 1.8.9 的 starter / 官方设计器已从依赖与代码中移除，
--   流程定义与运行时状态改由 wf_flow_definition / wf_engine_runtime 持有，
--   本脚本清理历史集成残留，使库结构与代码保持一致。
--
-- 注意：
--   1. V9 保留不动（已执行环境不会再跑）；本脚本负责收尾。
--   2. flow_* 7 张表只存 warm-flow 的引擎数据，自研引擎不读写，直接删除。
--   3. wf_instance.engine_data 仍在使用（发起时审批人序列），不要删。
--   4. 手工执行（项目 spring.flyway.enabled=false）。
-- ============================================================

-- 1) 删除 warm-flow 引擎表（无外键依赖，顺序不敏感）
DROP TABLE IF EXISTS `flow_user`;
DROP TABLE IF EXISTS `flow_his_task`;
DROP TABLE IF EXISTS `flow_task`;
DROP TABLE IF EXISTS `flow_instance`;
DROP TABLE IF EXISTS `flow_skip`;
DROP TABLE IF EXISTS `flow_node`;
DROP TABLE IF EXISTS `flow_definition`;

-- 2) 移除与 warm-flow 对齐用的映射列
ALTER TABLE `wf_instance` DROP INDEX `idx_wf_instance_engine_ins`;
ALTER TABLE `wf_instance`
    DROP COLUMN `engine_instance_id`;

ALTER TABLE `wf_task` DROP INDEX `idx_wf_task_engine_task`;
ALTER TABLE `wf_task`
    DROP COLUMN `engine_task_id`;

-- 3) 引擎标识默认值改为自研引擎
ALTER TABLE `wf_instance`
    MODIFY COLUMN `engine` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'self'
        COMMENT '执行引擎标识（self：自研引擎）';

UPDATE `wf_instance` SET `engine` = 'self' WHERE `engine` <> 'self';

-- 4) 修正设计器菜单描述
UPDATE `sys_menu`
SET `remark` = '自研拖拽式流程设计器，支持审批/条件/会签/并行分支与汇聚'
WHERE `path` = '/process-designer';
