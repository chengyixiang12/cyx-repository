-- ============================================================
-- V11: 移除 noop 内置引擎遗留，wf_instance.engine 默认值改为 warm
--
-- 背景：仅保留 warm-flow 引擎，noop 内置线性引擎已删除。
--   engine 列语义由「执行引擎标识」简化为固定 warm。
--
-- 注意：application-*.yml 中 spring.flyway.enabled=false，本脚本需手工执行，
--       或临时开启 Flyway 执行后关闭；请勿重复执行。
-- ============================================================

ALTER TABLE `wf_instance`
    MODIFY COLUMN `engine` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'warm'
        COMMENT '执行引擎标识（固定 warm：warm-flow 适配器）';

ALTER TABLE `wf_instance`
    MODIFY COLUMN `engine_data` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL
        COMMENT '引擎私有数据；门面层回退用的串行审批人id序列';
