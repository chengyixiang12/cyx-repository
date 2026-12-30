# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Module Layout

仓库根目录（`cyx-repository/`）下并列存放后端 `imba-radish/` 与前端 `imba-radish-ui/`（Vue 3 + Vite，前端另有自己的 `CLAUDE.md`）。本文档聚焦后端，涉及页面时给出相对仓库根的路径。

后端为多模块 Maven 工程，共三个模块（构建顺序：common → websocket → monolithic）：

| Module | Type | Port | Purpose |
|---|---|---|---|
| `radish-common` | 库 | — | 公共基础件：统一响应、异常、常量、枚举、工具、注解、共享工作流契约/DSL 模型。包名 `com.soft.common.*` |
| `radish-websocket` | 库 | — | WebSocket 公共内核：契约/SPI、会话管理、指令路由、心跳、下行门面。包名 `com.soft.websocket.*` |
| `radish-monolithic` | 可执行 | 8081 | 唯一可运行应用，承载全部系统/业务代码 |

根 `pom.xml` 是父 POM：继承 `spring-boot-starter-parent:4.0.7`，`dependencyManagement` 统一钉版本（`spring-ai-bom`、内部模块、第三方依赖），`pluginManagement` 配置 compiler（启用 `-parameters` 与 Lombok 注解处理）、surefire（**默认跳过测试**）与 `spring-boot-maven-plugin`，并在 `<dependencies>` 中为所有子模块统一提供 `lombok`、`spring-boot-starter-logging`、`spring-boot-starter-test`。

**模块约束（改动时务必遵守）**：

- `radish-common` 是「库」不是应用：**绝不**声明 `spring-boot-maven-plugin`（否则 repackage 找不到主类而失败），不带任何 `application.yml` / `logback-spring.xml`（避免污染使用方 classpath）。
- `radish-common` 的框架依赖（spring-context / spring-tx / spring-webmvc / spring-webflux、servlet-api、validation-api、swagger annotations 等）一律 `<optional>true</optional>`（servlet-api 另加 `provided`），由使用方提供。
- `radish-websocket` 同样是「库」：不声明 `spring-boot-maven-plugin`、不带 `application.yml`；框架依赖（starter-websocket / starter-webmvc / spring-boot / spring-context / spring-data-redis、commons-lang3、jakarta.annotation-api）一律 `<optional>true</optional>`，由使用方提供。硬依赖仅 `radish-common` 与 `fastjson2`。
- **依赖方向单向**：`radish-websocket` 只依赖 `radish-common`，**绝不**依赖 `com.soft.sys.*` / `com.soft.module.*`；业务模块依赖 `radish-websocket` 并实现其 `api` 包下的 SPI，由 Spring 容器运行期回调（依赖倒置）。
- 两个库模块的 `@Component` / `@Configuration` 靠主类 `com.soft.ImbaRadishApplication` 的 `com.soft.**` 包扫描生效，无需 `AutoConfiguration.imports`；新增使用方须保证扫描覆盖 `com.soft.websocket`。
- `com.soft.common.handle.GlobalExceptionHandler` **不得引用任何 Spring Security 异常类型**；认证/授权异常已拆到 `com.soft.sys.core.handle.SecurityExceptionHandler`。
- `com.soft.common.utils.HttpUtil` 是 `@Component` 且构造器注入 `WebClient`：未引入 webflux 的新模块需注意依赖与包扫描范围。

## Build & Run Commands

```bash
# 全量构建（父 POM 的 surefire 配置默认跳过测试）
mvn clean package

# 只构建可执行模块及其依赖
mvn -pl radish-monolithic -am clean package

# 运行单体（dev profile 默认）
mvn -pl radish-monolithic spring-boot:run
# 或直接跑 fat jar
java -jar radish-monolithic/target/radish-monolithic-1.0-SNAPSHOT.jar

# prod profile
java -jar radish-monolithic/target/radish-monolithic-1.0-SNAPSHOT.jar --spring.profiles.active=prod

# 跑单个测试
# 注意：父 POM 的 surefire pluginManagement 写死了 <skipTests>true</skipTests>，
# 命令行 -DskipTests=false 不会生效；需先临时移除该配置，再执行：
mvn test -Dtest=SelfEngineLogicTest -DfailIfNoTests=false
```

现有测试：`radish-monolithic/src/test/java/com/test/AESTest.java`、`SelfEngineLogicTest.java`（自研工作流引擎逻辑测试）。

端口：monolithic `8081`（应用内 context-path `/`）。

## Prerequisites

- Java 21
- Maven 3.6.3+（Spring Boot 4 的最低要求；多模块构建建议 3.9.x）
- External services declared in `.env` — MySQL (master), PostgreSQL (dev slave；prod 仅 master), Redis (dev DB 15 / prod DB 14), MinIO, DeepSeek API, SMTP (QQ 邮箱), 高德地图 API。

  ⚠️ `.env` 必须位于**启动进程的工作目录**下：`EnvLoaderHandler`（`com.soft.common.handle`）用相对路径 `new FileInputStream(".env")` 读取，文件缺失会直接抛异常终止启动。当前 `.env` 位于 `imba-radish/` 根目录，需包含以下变量：
  `EMAIL_USERNAME`、`EMAIL_PASSWORD`、`DATASOURCE_URL/USERNAME/PASSWORD_MYSQL_MASTER`、`DATASOURCE_URL/USERNAME/PASSWORD_MYSQL_SLAVE`、`REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`、`MINIO_URL`、`MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY`、`MINIO_DEFAULT_BUCKET`、`DEEPSEEK_API_KEY`、`DEEPSEEK_BASE_URL`、`DEEPSEEK_MODEL`、`GAO_DE_API_KEY`。

## Architecture Overview

**Tech Stack**: Spring Boot 4.0.7 / Java 21（虚拟线程）/ MyBatis Plus 3.5.16 / dynamic-datasource 4.3.1 / Spring Security / WebSocket / Redis / MinIO / Flyway / Spring AI 2.0.0 (DeepSeek) / Quartz / Spring Modulith 1.4.9 / EasyExcel + POI / Knife4j / Hutool + Fastjson2 + OkHttp。

**事件驱动（`com.soft.sys.event`）**：通知改为 Spring `ApplicationEvent` 驱动，**不再使用 RabbitMQ**（无 RabbitMQ 依赖/配置/消费者）：
- `EmailPublisher` 发布 `EmailDTO` 事件 → `MessageEventListener.sendCaptcha`（`@Async @EventListener`）用 `JavaMailSender` 发信（主题优先取事件自带 subject，否则回退 `radish.captcha.topic`）。
- `SysLogPublisher` 发布 `LogDTO` 事件 → `MessageEventListener.saveSysLog` 异步落库（`SysLogAspect`、`LoginLogFilter`、`SecurityConfig` 均通过它写日志）。
- `WorkflowEventPublisher` 发布 `WorkflowEventDTO` → `WorkflowEventListener`（`@Async @EventListener`）向接收人所有在线设备推送 `WORKFLOW_NOTIFY` WebSocket 消息，并按 `radish.workflow.email-enable` 决定是否发邮件。

**AI 对话（WebSocket `AI` 指令）**：
- `ChatHandler` 用 Spring AI `ChatClient`（DeepSeek）流式回答；问题/答案落 `sys_dialogue_details`。流式 token 按 60ms 间隔攒批推送（降低 WS 帧频率），`retry(10)`，完成时冲刷缓冲并落库。
- **Function Calling**：`tools(thirdInterface)` 注册 `com.soft.module.thirdapi.gaode.ThirdInterface` 中的 `@Tool` 方法（高德天气查询、民政部行政区划编码查询）。
- **上下文管理**（`DialogueContextServiceImpl`）：保留最近 `spring.ai.max-context-num`（默认 7）轮原文；更早的历史在被挤出窗口后触发异步压缩（`spring.ai.summary-*` 配置），摘要写入 `sys_dialogue.context_summary`，下次请求注入 system prompt 并以不可信背景内容方式包裹；同一会话用 `ReentrantLock` 保证压缩任务串行。

**Workflow engine**：`wf_process` 是业务流程目录与流程元数据的唯一来源；发起下拉读取 `/workflow/process/getOptions`，而非字典。引擎完全自研（`workflow/self`，`WorkflowEngine` / `ProcessEngineGateway` 背后的唯一实现），无外部流程引擎依赖、无 `flow_*` 表：
- 共享契约与 DSL 模型已抽到 `radish-common`：`com.soft.common.workflow.ProcessEngineGateway`、`com.soft.common.workflow.model`（`FlowDefinition` / `FlowNode` / `FlowEdge` / `FlowListenerDef`）、`com.soft.common.workflow.listener`（`FlowEventContext` / `FlowEventType` / `FlowListener`）。引擎实现与调度器留在单体：`com.soft.sys.workflow.WorkflowEngine`、`workflow/self`（`SelfWorkflowEngine` / `SelfProcessEngineGateway` / `AssigneeResolver` / `OrgResolver` / `FlowExpressionEvaluator`）、`workflow/listener/FlowEventListenerInvoker`。
- 定义存 `wf_flow_definition`（每版本一条，整份 DSL JSON；`publish_status`：0 草稿 / 1 已发布 / 9 失效；发布新版本会把同编码旧版本置 9），运行时游标 + 变量存 `wf_engine_runtime`；默认模板在 `resources/flow/default.json`。
- 自有 DSL，节点类型 start / approval / condition / countersign / orSign / parallel / end。`parallel` 节点入度 > 1 时是汇聚点：到达记录累计在运行时变量 `__joinArrivals`，凑齐所有入边才继续下游，否则返回 `Resolution.waiting()`（实例保持运行）。
- 多人办理语义：`approval` 强制单人（发布校验禁止 role:/多用户）；`countersign` 会签按 `approveRatio` 达到比例才推进；`orSign` 或签任一人通过即推进并作废同节点其余待办（驳回均为人驳回即退回）。同一批派发任务共享 `arrive_time` 作为轮次分组标识。
- 条件边由安全的极简表达式求值器 `FlowExpressionEvaluator` 计算（仅「变量 比较符 字面量」+ `&&`/`||`，**绝不用脚本引擎**）；表达式为空视为 true。
- 办理人由节点 `config.assignee` 表达式解析（`AssigneeResolver`）：`user:{id}`、`role:{code}`、`deptLeader`（发起人部门负责人）、`initiator`（发起人本人）。发起方不再指定审批人；发布时强制校验任务节点均已配置办理人。
- 驳回回退到 `targetNodeKey`（未指定则回退到已走路径中最近的任务节点），截断已走路径、清空并行到达登记并作废兄弟分支待办；无可回退节点时才终止实例。转办只换办理人不推进节点。
- 流程可发起条件：`wf_process.status = 1` **且**存在已发布且生效的定义。`process_key` = `flow_code`，存在实例后不可变。业务表 `wf_instance` / `wf_task` / `wf_record` 仍是事实来源。

**Workflow listeners**：`workflow/listener` 是「流程到达节点 X / 条件命中边 Y 时调用某个 Bean 方法」的扩展点。
- `FlowEventListenerInvoker` 按 Bean 名从 Spring 容器取 Bean，调用 `onEvent(FlowEventContext)`（实现 `FlowListener` 接口时）或指定方法（优先 `method(FlowEventContext)`，其次无参 `method()`）。
- 三种事件：`node_enter`（到达节点）、`node_leave`（审批通过/驳回后）、`edge_taken`（连线被选中）。
- 配置在 DSL 里：`FlowNode.listeners` / `FlowEdge.listeners`，在设计器属性面板编辑。`event` 省略时按挂载位置取**固定默认值**：节点默认 `node_enter`，连线默认 `edge_taken`（不能取「当前正在触发的事件」，否则同一配置会被触发两次）。
- 监听器在任务事务内同步执行；`ignoreError` 默认 `true`（记 ERROR 日志继续），置 `false` 才随事务回滚。`publish` 会校验每个引用的 Bean/方法/事件是否可用。已注册的 `FlowListener` Bean 通过 `GET /workflow/process/listenerOptions` 暴露给设计器。

**Workflow designer**：`imba-radish-ui/src/views/system/workflow/Designer.vue` 是**自研**可视化设计器（SVG 画布 + 拖拽，零第三方图库），通过 `/workflow/process/designerDsl` 读取、`/workflow/process/designerSave` 保存自研 DSL。节点图形遵循 BPMN（事件圆 / 任务圆角矩形 / 网关菱形），样式全部使用 `theme.css` token；监听器编辑位于 `imba-radish-ui/src/views/system/workflow/components/FlowListenerEditor.vue`；办理人级联下拉使用 `GET /workflow/process/roleUsers`。不要另造设计器——扩展这个自研设计器。

**监控模块（`com.soft.sys.monitor` + `MonitorService`）**：
- `MetricCollector` 每 30 秒采集一次：对 Micrometer 累积值（`http.server.requests`、`jvm.gc.pause`）做相邻两拍差分，得到窗口 QPS / 5xx 占比 / GC 停顿；利用直方图桶差分计算 P95（依赖 `management.metrics.distribution.percentiles-histogram`）；连同 CPU、堆/非堆、线程、连接池等待、磁盘等写入 `sys_metric_sample`，并刷新 `MetricSnapshotHolder` 内存快照供总览接口直接读取（不查库）。
- `MetricRollupJob` 每 5 分钟重算最近 6 个 5 分钟桶、每小时重算最近 6 个 1 小时桶（1 小时桶由 5 分钟桶汇总）；`MonitorAggregateService` 采用「先删桶再插入」保证幂等，并分批清理过期数据。保留策略：原始样本 3 天、5 分钟聚合 30 天、1 小时聚合 1 年。
- `HealthProbe` 每 60 秒探测 db / redis / diskSpace / ssl（Actuator `HealthEndpoint`），状态只在变化时追加 `sys_component_health_log`；未注册的检查项标为 `DISABLED` 而非 `UNKNOWN`。
- `SysActuatorController`：`/actuator/overview`（读内存快照）、`/actuator/trend`（`range`：15m/1h/6h/1d/7d/30d；≤120 分钟读原始样本，≤2 天读 5m 聚合，更长读 1h 聚合）、`/actuator/components`（当前状态 + 最近 20 条变更）。指标 key 见 `MonitorServiceImpl.METRICS`（cpu_usage、process_cpu_usage、heap_usage、heap_used、nonheap_used、threads_live、gc_pause_ms、qps、p95_ms、error_rate、pool_pending、disk_free）。
- **Redis 缓存监控**（`SysRedisController` `/redis/*` + `RedisMonitorServiceImpl`）：全程只读，使用 `SCAN` 游标遍历（禁用 `KEYS`），有扫描上限、集合值预览上限，敏感值脱敏；前缀分组/中文含义/敏感标记统一由 `com.soft.common.enums.RedisKeyPrefix` 枚举承载（新增缓存前缀只需在该枚举登记）。

**文件管理**：
- 分片上传：`com.soft.sys.file.ChunkStorage` 管理用户级分片目录 `${tmp.path}/upload-chunks/{userId}/{md5}`，`.part` 原子落盘后再移动为最终分片，支持断点续传进度校验，合并为固定名 `merged.tmp`；`ChunkCleanupJob`（`com.soft.sys.schedule`）按 `radish.upload.*` 每小时清理超过 TTL（24h）的孤儿分片。上传/下载/秒传/预览走 MinIO，`FileDeleteAsync` 后台清理 MinIO 对象。
- 文件夹：`SysFolder` 树形文件夹（`parent_id` 为 NULL 表示根目录，内置系统文件夹 `BaseConstant.SYSTEM_FOLDER_ID`）；支持按文件夹列表、文件夹增删改、树查询、文件移动，权限码 `sys_folder_add` / `sys_folder_edit` / `sys_folder_del` 等。

**首页工作台**：`DashboardController` / `DashboardServiceImpl` 只返回当前登录人数据（`SecurityUtil.getUserInfo()` 强制过滤，管理员也不跨用户）：最近 5 次登录记录、最近 5 条 AI 对话。

### Package Layout

| Package | Purpose |
|---|---|
| `com.soft.ImbaRadishApplication` | 入口。通过 `SpringApplicationBuilder` 注入 `EnvLoaderHandler` 读取 `.env` → Spring Environment。注解 `@EnableCaching` + `@EnableScheduling`。 |
| `com.soft.sys.controller` | REST 控制器（22 个）：用户、角色、菜单、权限、部门、字典、日志、文件、公告、对话/对话详情、定时任务/记录、密钥、仪表盘（`DashboardController`）、监控（`SysActuatorController`）、Redis 监控（`SysRedisController`）、认证（`AuthController`）、验证码/邮件（`MessageController`）、流程目录（`WfProcessController` `/workflow/process`）与流程办理（`WorkflowController` `/workflow`）。 |
| `com.soft.sys.service` / `impl` | 23 个接口 + 24 个实现（`*ServiceImpl` 继承 MyBatis Plus `ServiceImpl<M, E>`）。含 `UsersDetailServiceImpl`（Spring Security `UserDetailsService`）、`SecretKeyService`、`MonitorService`、`RedisMonitorService`、`DashboardService`、`DialogueContextService`、`WfProcessService`、`WorkflowService` 等。 |
| `com.soft.sys.mapper` | 27 个 MyBatis Plus Mapper，对应 `.xml` 位于 `src/main/resources/mapper/sys/`。 |
| `com.soft.sys.entity` | 27 个业务实体 + `BaseEntity`。`BaseEntity` 提供 `id`、`createBy/Time`、`updateBy/Time`、`delFlag`（自动填充；**逻辑删除已停用**，`delFlag` 仅保留兼容历史数据，插入恒为 0，不参与查询）。主键策略由全局配置 `id-type: assign_id` 控制。 |
| `com.soft.common.constants` | 5 个常量类：`BaseConstant`、`DictConstant`、`RegexConstant`、`TokenConstant`、`WebSocketConstant`（原 `RedisConstant` 已升级为 `com.soft.common.enums.RedisKeyPrefix` 枚举；`RabbitmqConstant` 已随 RabbitMQ 移除）。 |
| `com.soft.common.enums` | 共享枚举（12 个）：`ResultEnum`、`LogModuleEnum`、`LogTypeEnum`、`KeyTypeEnum`、`QuartzIntervalEnum`、`DeviceTypeEnum`、`RedisKeyPrefix`、`WorkflowInstanceStatusEnum`、`WorkflowRecordActionEnum`、`WorkflowTaskActionEnum`、`WorkflowTaskStatusEnum`。仍留在 `com.soft.sys.enums`：`LogLevelEnum`、`WebSocketOrderEnum`。 |
| `com.soft.sys.model.dto` | 内部传输对象（16 个，含 `EmailDTO`、`LogDTO`、`WorkflowEventDTO`、`MetricRowDTO` 等）。 |
| `com.soft.sys.model.vo` | 响应视图对象（73 个）。 |
| `com.soft.sys.model.request` | 入参请求体（58 个）。 |
| `com.soft.common.model.ctf` | `MenuTree` 树接口。 |
| `com.soft.sys.core.conf` | `@Configuration` 类（12 个）：`AsyncConfig`（`@Async` 默认虚拟线程执行器）、`CaptchaConfig`、`JacksonConfig`、`Knife4jConfig`、`MinioConfig`、`MybatisPlusConfig`、`QuartzConfig`、`RedisConfig`、`SecurityConfig`、`ThreadPoolConfig`、`TransactionConfig`、`WebClientConfig`。`WebSocketConfig` 已移至 `radish-websocket`。 |
| `com.soft.sys.core.filter` | Servlet 过滤器：`LoginLogFilter`、`RateLimitFilter`、`AuthorizationVerifyFilter`。过滤器链顺序敏感：**LoginLogFilter → RateLimitFilter → AuthorizationVerifyFilter → 业务**（`LoginLogFilter` 在最外层以完整包装请求/响应，未加 `@Component`，由 `SecurityConfig` 手动注册避免重复执行；它只拦截 `POST /auth/login`，对 password/验证码等字段脱敏后记录登录日志）。 |
| `com.soft.sys.core.aspect` | AOP：`SysLogAspect`（`@SysLog` 审计日志，经 `SysLogPublisher` 发布事件）、`SysLockAspect`（`@SysLock` 分布式锁）、`AccessControlAspect`。 |
| `com.soft.sys.core.handle` | `AuthenticationHandler`、`CustomAccessDeniedHandler`、`LogoutAfterSuccessHandler`、`ScheduleJobLoadHandler`（启动时从 `sys_schedule_job` 加载已启用任务并注册 Quartz）、`SecurityExceptionHandler`。`EnvLoaderHandler` 与 `GlobalExceptionHandler` 在 `com.soft.common.handle`。 |
| `com.soft.common.annotation` | `AccessControl`、`LogIgnore`、`SysLock`、`SysLog`。 |
| `com.soft.sys.core.listener` | `ApplicationShutdownListener`（`ContextClosedEvent` 最高优先级优雅关闭全部 WebSocket 会话）、`SystemConfigInitializer`（启动补齐品牌配置数据）、`LoginSecretKeyInitializer`（启动兜底生成登录 RSA 密钥）。 |
| `com.soft.sys.core.permission` | `CustomPermissionService`（Bean 名 `cps`，权限表达式 `@PreAuthorize("@cps.hasPermission('...')")`；权限禁用或不存在时放行，否则按角色权限码匹配）。 |
| `com.soft.websocket`（`radish-websocket`） | WebSocket 公共内核，注册表模式（见下）。子包：`api/`（契约与 SPI）、`config/`、`constant/`、`decorator/`、`handler/`（路由器 + PING）、`interceptor/`、`receive/`、`registry/`、`send/`、`service/`、`session/`、`task/`。 |
| `com.soft.sys.websocket`（单体残留） | 业务侧实现：`handler/` 中 8 个业务 handler、`interceptor/WebSocketInterceptor`（握手鉴权 SPI 实现）、`service/ForceOfflineService` 与 `LocalWebSocketPresenceService`（认证域/门面实现）。后续按域拆到各业务模块。 |
| `com.soft.sys.event` | Spring Event 事件驱动：`EmailPublisher`、`SysLogPublisher`、`WorkflowEventPublisher`、`MessageEventListener`、`WorkflowEventListener`。 |
| `com.soft.sys.quartz` | `annotation/`：`@QuartzJob`（含 `@Component` 元注解，code→类的白名单）；`registry/`：`QuartzJobRegistry`（启动时扫描内存注册表，供下拉框与反射解析）；`core/`：`QuartzJobConfigurer`（校验、Trigger 构建与幂等同步）；`job/`：`NmapScanScheduler`、`UpdatePrimaryKey`（`@QuartzJob` + `@DisallowConcurrentExecution`）；`listener/`：`LoggingJobListener`；`log/`：`QuartzAppender`。Quartz 为内存 JobStore，线程数 5，`sys_schedule_job.job_class` 存 `@QuartzJob.code`，同时作为 Quartz `JobKey`/`TriggerKey` 的 name，唯一键 `(job_group, job_class)`；原 `job_type` 字段及字典已移除。 |
| `com.soft.sys.async` | 异步操作：`FileDeleteAsync`（后台 MinIO 对象清理）。`SendPingAsync` 已移至 `com.soft.websocket.task`。 |
| `com.soft.sys.schedule` | 调度任务：`ChunkCleanupJob`（按 `radish.upload.*` 周期回收超时分片目录）。`WebSocketHeardHeatTimer` 已移至 `com.soft.websocket.task`。 |
| `com.soft.sys.monitor` | 指标与健康监控：`MetricCollector`、`MetricSnapshotHolder`、`MetricRollupJob`、`HealthProbe`、`MonitorAggregateService`。 |
| `com.soft.sys.file` | `ChunkStorage`：用户级上传分片目录与原子落盘/合并。 |
| `com.soft.common.utils` | `AESUtil`、`RSAUtil`、`CommonUtil`（AES/RSA 均为静态工具）、`ResponseUtil`、`HttpUtil`、`FileNameUtil`、`TreeCascadeUtil`。仍留 `com.soft.sys.utils`：`SecurityUtil`（静态方法 + SecurityContext/UserDTO）、`MinioUtil`（MinioClient）。 |
| `com.soft.sys.workflow` | `WorkflowEngine` 接口；`listener/FlowEventListenerInvoker`；`self/` 自研引擎实现（见 Workflow engine）。共享模型与契约在 `com.soft.common.workflow`。 |
| `com.soft.sys.properties` | `@ConfigurationProperties`（5 个）：`RadishProperty`（`radish.*`：captcha/graphics/token/lock/log/workflow/upload）、`AuthorizationIgnoreProperty`（`spring.security.permit.url`）、`RateLimitProperty`（`rate-limit.*`）、`MinioProperty`（`minio.*`）、`WebClientProperty`（`web-client.*`）。`WebSocketProperty` 已移至 `com.soft.websocket.config`。 |
| `com.soft.module` | Spring Modulith `@ApplicationModule` 扩展模块，`allowedDependencies` 为 `sys::utils`、`sys::service`、`sys::entity`（`sys::websocket` 命名接口已随 `radish-websocket` 抽出而移除；`sys::exception` 与 `sys::resultapi` 已随 radish-common 抽离）。包含高德天气第三方 API 封装（`ThirdInterface`，同时作为 AI `@Tool` 工具）与 `TestController`。 |
| `com.soft.common.handle` | `EnvLoaderHandler`、`GlobalExceptionHandler`。 |
| `com.soft.common.resultapi.R<T>` | 统一 REST 响应 `{timestamp, code, msg, data, extra}`，工厂方法 `R.ok(data)`、`R.fail(msg)`。 |
| `com.soft.common.exception` | `GlobalException`。 |

### WebSocket Architecture (公共内核 + 依赖倒置)

`radish-websocket`（`com.soft.websocket.*`）只放内核与契约；业务逻辑始终写在业务模块，通过实现内核 `api` 包的 SPI 由 Spring 容器回调注册。

```
[使用方: radish-monolithic / 未来的业务服务]
  implements WebSocketConcreteHandler<T>        (业务指令，@Component 自动发现)
  implements WebSocketHandshakeAuthenticator   (握手鉴权，认证域)
  依赖 WebSocketMessageSender / WebSocketPresenceService 门面
        │ 编译期依赖（单向）
        ▼
[radish-websocket 内核]
  WebSocketConfig → WebSocketHandshakeInterceptor → SPI
  WebSocketHandler (路由器，按 order 取注册表)
    → WebSocketConcreteRegistry (@PostConstruct 扫描所有 WebSocketConcreteHandler<?> Bean)
      → WebSocketConcreteHolder (order string → handler)
```

**公共内核包结构（`radish-websocket`）**

| Sub-package | Content |
|---|---|
| `api/` | 契约与 SPI：`WebSocketConcreteHandler<T>`、`WsContext`、`WebSocketConcreteHolder`、`WebSocketHandshakeAuthenticator`；门面 `WebSocketMessageSender` / `WebSocketPresenceService` |
| `config/` | `WebSocketConfig`（`@EnableWebSocket` 注册 `/ws`）、`WebSocketProperty`（`websocket.*`） |
| `constant/` | `WebSocketOrders` — 内核框架指令常量 `PING` / `PONG` / `FORCE_OFFLINE` |
| `decorator/` | `CustomWebSocketHandlerDecorator`（用 `WsContext` 取 userId/deviceType，不碰 UserDTO） |
| `handler/` | `WebSocketHandler`（路由器）、`PingHandler`（唯一内核指令处理器） |
| `interceptor/` | `WebSocketHandshakeInterceptor`（Spring `HandshakeInterceptor` 适配器，委托 SPI） |
| `receive/` / `send/` | 上行请求与下行响应 POJO |
| `registry/` | `WebSocketConcreteRegistry` — `@PostConstruct` 自动发现所有 `WebSocketConcreteHandler<?>` Bean |
| `service/` | `LocalWebSocketMessageSender`（门面本地实现） |
| `session/` | `WebSocketSessionManager` — 静态内存 `ConcurrentHashMap`，key 为 `userId:deviceType` |
| `task/` | `SendPingAsync`、`WebSocketHeardHeatTimer`（心跳调度） |

**业务侧残留（`radish-monolithic`，后续按域拆出）**：`com.soft.sys.websocket.handler` 的 8 个业务 handler（`ChatHandler`、`FileTransfer*`、`PongHandler`、`PushMessageHandler`、`RefreshTokenHandler`）、`interceptor/WebSocketInterceptor`（SPI 实现，依赖 `UserDetailsService` / `UserDTO`）、`service/ForceOfflineService` 与 `LocalWebSocketPresenceService`（认证域）。`WebSocketOrderEnum` 留在 `com.soft.sys.enums`，只是业务侧指令取值集合。

- **SPI 契约**：`WebSocketConcreteHandler<T>`（`handle(WsContext, message)` + `String getOrder()`）、`WebSocketHandshakeAuthenticator`（`authenticate(ServerHttpRequest, attributes)`）。`WsContext` 屏蔽底层 `WebSocketSession`（`userId` / `deviceType` / `attributes` / `send`；`session()` 仅作过渡期使用），便于网关化时替换为远程上下文；用户 ID 由握手鉴权实现以 `WebSocketConstant.WS_USER_ID` 写入 attributes。
- **使用方必须提供的 Bean**：`WebSocketHandshakeAuthenticator`（握手鉴权，实现方须写入 `WS_USER_ID`、`DEVICE_TYPE`、`WEBSOCKET_USER`、`AUTHORIZATION`）、`WebSocketPresenceService`（在线状态/踢下线，`WebSocketHeardHeatTimer` 依赖它）、`RedisTemplate<String, Object>`（`WebSocketConfig` 与装饰器依赖）。缺少任一会导致启动失败；单体中分别由 `WebSocketInterceptor`、`LocalWebSocketPresenceService`、`RedisConfig` 提供。
- 新增指令：实现 `WebSocketConcreteHandler<T>` 并声明为 Spring Bean，`WebSocketConcreteRegistry` 自动发现，无需改动内核；指令标识为字符串，业务侧自定义即可。
- **门面（业务侧只依赖这两个接口）**：`WebSocketMessageSender`（`send` / `sendToDevice` / `sendToUser`）与 `WebSocketPresenceService`（在线状态、关闭会话、`kick`、`sessionKeys`）。`LocalWebSocketMessageSender` 在内核模块；`LocalWebSocketPresenceService` 因 `kick` 要清理 token/设备/指纹而留在单体认证域。业务侧（Auth/用户/工作流/登出/关闭监听/心跳调度）已全部收口到门面，不再直接 import `WebSocketSessionManager` 或 `ForceOfflineService`；微服务阶段换成远程投递实现即可。
- **仅服务端下发的指令**：`FORCE_OFFLINE`、`WORKFLOW_NOTIFY` 不注册客户端处理器，客户端上行会被 `WebSocketHandler` 拒绝。
- **WebSocket 配置**：`WebSocketProperty` 提供 `websocket.allowed-origins`（允许来源）与 `websocket.binary-order`（二进制帧路由指令，dev/prod 均为 `FILE_TRANSFER`）；内核不内置任何业务指令名，未配置时二进制帧忽略。
- **指令白名单**：注册表本身即白名单——未注册的指令（含仅服务端下发的 `FORCE_OFFLINE` / `WORKFLOW_NOTIFY`）一律拒绝。
- **多设备与互踢**：`DeviceTypeEnum`（`web` / `app` / `mini-program`，缺省归为 `web`）。不同设备类型可同时在线，同类型互斥：新登录时 `AuthServiceImpl` 通过 `WebSocketPresenceService.kick` 踢掉同类型旧会话。`WebSocketSessionManager` 按 `userId:deviceType` 存会话。
- **心跳**：`WebSocketHeardHeatTimer` 每 15 秒通过 `SendPingAsync`（`@Async` 虚拟线程）给所有会话发 PING，同时在 Redis `PING_STATUS` 写入 40 秒占位标记；客户端回 `PONG` 后 `PongHandler` 清除标记，标记过期未清除说明客户端失联，下一次心跳会移除会话。`PongHandler` 还会检查 token 剩余 TTL `< 60s` 时在响应里带 `refreshFlag` 提示刷新 token。
- **微服务演进**：多实例后 `WebSocketSessionManager` 的静态 Map 与本地直发会失效，终局形态为「WS 网关服务独占长连接 + Redis 连接注册表 + Pub/Sub 上下行」，业务服务只依赖内核门面，业务 handler 代码无需重写。

### Secret Key Management

- `sys_secret_key` 表存储 RSA 密钥对，由 `SecretKeyService` / `SecretKeyServiceImpl` 提供 `getPublicKey` / `getPrivateKey` / `generateKey` / `ensureLoginKeyExists` / `getSecretKeyList`。
- 快照不内置密钥数据；`LoginSecretKeyInitializer`（`ApplicationRunner`）每次启动检查是否存在可用的登录密码 RSA 密钥（`type=0`、`status=1`、`secret_type='1'`、`del_flag=0`、公私钥非空），缺失时自动生成并停用同用途其它启用密钥、清空缓存。
- `KeyTypeEnum` 区分密钥用途（当前仅 `USER_PASSWORD_KEY`），已迁至 `com.soft.common.enums`；登录/用户模块按类型取出私钥解密前端 RSA 加密的密码。
- 列表接口（`SysSecretKeyVO`）对公钥/私钥做脱敏显示。

### Security Flow

- **Auth**：无状态 JWT/UUID token，由 `AuthorizationVerifyFilter` 校验。Token 以 `RedisKeyPrefix.AUTHORIZATION_USERNAME`（`radish:token:<token>` → username）存 Redis，TTL 由 `radish.token.expire-time` 控制（dev 60000s / prod 600s）。
- **Login**：`AuthService.authenticate()` 支持 password（RSA 解密后交给 `AuthenticationManager`）与 email-captcha 两种方式；登录成功记录设备 token（`USER_DEVICES` Hash：userId → deviceType → token）、客户端指纹（`FINGERPRINT`），同类型旧会话先强制下线。
- **Password**：前端 RSA 加密传输 → 服务端用 `SecretKeyService.getPrivateKey(KeyTypeEnum.USER_PASSWORD_KEY)` 解密 → BCrypt 存储/比对。
- **权限**：`@PreAuthorize("@cps.hasPermission('sys_redis_view')")` 等，`CustomPermissionService` 为 `cps` Bean。
- **白名单 URL**：`spring.security.permit.url`（`AuthorizationIgnoreProperty`），如 `/auth/**`、`/ws/**`、`/secretKey/getPublicKey`、`/message/send*Captcha`、`/error`。
- **并发会话**：同设备类型新登录经 `WebSocketPresenceService.kick` 踢掉旧会话（实现委托 `ForceOfflineService`）；应用关闭时 `ApplicationShutdownListener` 在最高优先级优雅关闭全部 WebSocket 会话。

### Database

- **MySQL**（master，主库）+ **PostgreSQL**（slave，仅 dev 配置）经 `dynamic-datasource` 动态数据源切换；prod 仅 master。
- **Flyway** 迁移位于 `radish-monolithic/src/main/resources/db/migration/`，当前只有单个基线快照 `V1__init_database.sql`，以线上库导出、幂等可重复执行（`CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`）：31 张业务表 DDL（含 `sys_config`、`sys_region`，`sys_menu.type` 为 `char(1)`），15 张表共 325 行种子数据；行政区、监控、日志、文件、对话、工作流运行态、`sys_announcement`、`sys_secret_key` 仅导出 DDL。后续 schema 变更追加新版本号文件即可。
- 注意：**dev 与 prod 配置里 `spring.flyway.enabled: false`**，当前不会在启动时自动执行迁移，schema 需另行同步。
- MyBatis Plus：全局 `id-type: assign_id`、`map-underscore-to-camel-case`，自动填充时间/操作人；`delFlag` 字段保留但逻辑删除已停用。

### Configuration Patterns

- `radish.*` — `RadishProperty`：`captcha`、`graphics`、`token.expire-time`、`lock.*`（分布式锁）、`log.enable/location`、`workflow.topic/email-enable`、`upload.*`（`max-total-file-size`、`chunk-ttl-hours`、`cleanup-interval-ms`、`cleanup-initial-delay-ms`、`cleanup-legacy`）。
- `websocket.*` — 允许来源与二进制帧路由指令（`com.soft.websocket.config.WebSocketProperty`，`binary-order` dev/prod 均为 `FILE_TRANSFER`）。
- `spring.security.permit.url` — 鉴权白名单（`AuthorizationIgnoreProperty`）。
- `rate-limit.*` — 限流开关/窗口/白名单路径（`RateLimitProperty`）。
- `minio.*` — 地址、密钥、默认桶、签名过期（`MinioProperty`）。
- `web-client.*` — WebClient 超时与连接池（`WebClientProperty`）。
- `spring.ai.*` — DeepSeek API key / base-url / model，及 `max-context-num`、`summary-enabled`、`summary-trigger-count`、`summary-batch-size`、`summary-max-chars`。
- `geo.gao-de.api-key`、`tmp.path`、`management.*`（Actuator/metrics 直方图桶配置）。
- `.env` 文件位于项目根目录，由 `EnvLoaderHandler` 注入 Spring Environment。
- Dev vs. Prod 差异：数据库（prod 无 slave）、Redis DB 索引（15 vs 14）、Knife4j/SpringDoc 开关（prod 关闭）、临时路径、日志级别、WebSocket 允许来源（`*` vs `imba-radish.top`）、token 过期时间（60000s vs 600s）。

## Docker Deployment

```bash
# 先在 imba-radish 根目录构建 fat jar
mvn clean package
# Dockerfile 位于 imba-radish/，以 imba-radish 为构建上下文
docker build -t imba-radish .
```

- Dockerfile 基于 `eclipse-temurin:21-jre-jammy`，直接 COPY `radish-monolithic/src/main/resources/application.yml` 与 `application-prod.yml` 到 `/app/config/`，COPY fat jar 到 `/app/app.jar`；JVM 参数为 G1GC、堆 256m、Metaspace 256m 等；ENTRYPOINT 固定 `--spring.profiles.active=prod`；暴露 8081。
- `script/start.sh <jar 路径>` 管理优雅重启：按 jar 名查找进程、`kill -15` 等待最多 30 秒、超时 `kill -9`、后台启动并把 PID 写入 `app.pid`（固定 prod profile）。
