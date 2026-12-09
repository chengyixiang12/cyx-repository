-- 自研工作流引擎：定义表 + 运行时表
-- 手工执行（项目 spring.flyway.enabled=false）

CREATE TABLE IF NOT EXISTS `wf_flow_definition` (
  `id` bigint NOT NULL COMMENT '主键（雪花）',
  `flow_code` varchar(64) NOT NULL COMMENT '流程编码，与 wf_process.process_key 对齐',
  `flow_name` varchar(100) DEFAULT NULL COMMENT '流程名称',
  `version` int NOT NULL DEFAULT 1 COMMENT '版本号',
  `dsl_json` text NOT NULL COMMENT '完整 DSL JSON',
  `publish_status` int NOT NULL DEFAULT 0 COMMENT '0=未发布 1=已发布 9=已失效',
  `activity_status` int NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
  `category` varchar(64) DEFAULT NULL COMMENT '分类',
  `form_path` varchar(255) DEFAULT NULL COMMENT '表单路径',
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `del_flag` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_flow_code_version` (`flow_code`, `version`),
  KEY `idx_flow_code_publish` (`flow_code`, `publish_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自研引擎流程定义';

CREATE TABLE IF NOT EXISTS `wf_engine_runtime` (
  `id` bigint NOT NULL COMMENT '主键（雪花）',
  `instance_id` bigint NOT NULL COMMENT '关联 wf_instance.id',
  `definition_id` bigint NOT NULL COMMENT '绑定的定义 id',
  `current_node_id` varchar(64) DEFAULT NULL COMMENT '当前节点 id',
  `visited_path` text COMMENT '已走节点 id 序列',
  `variables_json` text COMMENT '流程变量快照',
  `status` int NOT NULL DEFAULT 1 COMMENT '1=运行中 2=已完成',
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `del_flag` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_instance` (`instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自研引擎运行时状态';
