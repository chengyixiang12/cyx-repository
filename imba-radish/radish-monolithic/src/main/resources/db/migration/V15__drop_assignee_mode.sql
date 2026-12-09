-- ============================================================
-- V15: 移除流程目录表的 assignee_mode（默认审批人策略）列
--
-- 背景：
--   发起流程时手选审批人的机制已移除，办理人改由流程设计器在各审批节点的
--   config.assignee 中固定（user/role/deptLeader/initiator）。
--   wf_process.assignee_mode 作为旧的"默认审批人策略"字段不再有任何业务
--   读写，随代码层一并清理，使库结构与实体/VO/DTO 保持一致。
--
-- 注意：
--   1. V10 历史脚本保留不动（已执行环境不会再跑）；本脚本负责收尾。
--   2. mapper XML 未显式投影该列，实体已删对应字段，删列安全。
--   3. 手工执行（项目 spring.flyway.enabled=false）。
-- ============================================================

ALTER TABLE `wf_process`
    DROP COLUMN `assignee_mode`;
