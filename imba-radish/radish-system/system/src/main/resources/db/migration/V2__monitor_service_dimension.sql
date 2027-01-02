-- 监控指标增加服务名与实例维度，支持多模块统一监控
-- 存量数据归入 radish-system 默认实例，历史趋势不受影响

ALTER TABLE `sys_metric_sample`
  ADD COLUMN `service_name` varchar(64) NOT NULL DEFAULT 'radish-system' COMMENT '服务名' AFTER `id`,
  ADD COLUMN `instance_id` varchar(128) NOT NULL DEFAULT '' COMMENT '实例标识(ip:port)' AFTER `service_name`,
  DROP INDEX `uk_metric_sample_time`,
  ADD UNIQUE KEY `uk_metric_sample_service_time` (`service_name`, `instance_id`, `collect_time`),
  ADD KEY `idx_metric_sample_service_time` (`service_name`, `collect_time`);

ALTER TABLE `sys_metric_rollup`
  ADD COLUMN `service_name` varchar(64) NOT NULL DEFAULT 'radish-system' COMMENT '服务名',
  ADD COLUMN `instance_id` varchar(128) NOT NULL DEFAULT '' COMMENT '实例标识(ip:port)',
  DROP PRIMARY KEY,
  ADD PRIMARY KEY (`granularity`, `service_name`, `instance_id`, `bucket_time`),
  ADD KEY `idx_metric_rollup_service_time` (`granularity`, `service_name`, `bucket_time`);
