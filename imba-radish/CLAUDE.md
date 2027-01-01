# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Module Layout

仓库根目录（`cyx-repository/`）下并列存放后端 `imba-radish/` 与前端 `imba-radish-ui/`（Vue 3 + Vite，前端另有自己的 `CLAUDE.md`）。本文档聚焦后端，涉及页面时给出相对仓库根的路径。

后端为多模块 Maven 工程：顶层 5 个模块，其中 `radish-common` 是聚合父模块（`radish-common-parent`，`packaging=pom`），下含 `common`、`common-security` 两个库；`radish-websocket` 也是聚合父（`radish-websocket-parent`），下含 `radish-websocket-api`（对外契约库）与 `app`（可执行服务）；`radish-business` 同为聚合父（`radish-business-parent`），下含 `business-api`（对外契约库）与 `business`（业务实现）。构建顺序：`radish-common`（父）→ `radish-common`（库）→ `common-security` → `radish-websocket-api` → `radish-websocket/app`、`radish-system`、`radish-gateway`、`radish-business`。

| Module | Type | Port | Purpose |
|---|---|---|---|
| `radish-common`（目录，坐标 `radish-common-parent`） | 聚合父 | — | 公共库聚合 POM，声明 `<modules>common, common-security</modules>` |
| `common`（目录 `radish-common/common`，坐标 `radish-common`） | 库 | — | 公共基础件：统一响应、异常、常量、枚举、工具、注解、共享工作流契约/DSL 模型。包名 `com.soft.common.*` |
| `radish-websocket-api`（目录 `radish-websocket/api`） | 库 | — | WS 服务对外契约：SPI 接口、`WsContext`、请求/响应模型、内核指令常量。包名 `com.soft.websocket.{api,send,receive,constant}`，不含实现 |
| `common-security`（目录 `radish-common/common-security`，坐标 `com.soft:common-security`） | 库 | — | Spring Security 公共内核：自动装配的无状态过滤器链、网关身份头认证、方法级权限、统一认证/授权异常响应、SPI 契约。包名 `com.soft.security.*` |
| `radish-monolithic` | 可执行 | 8081 | 原单体应用，保留可独立运行，作为拆分 system 服务与各业务服务的迁移源 |
| `radish-gateway` | 可执行 | 8080 | 微服务网关（Spring Cloud Gateway Server WebFlux）：路由转发、统一 token 鉴权、入口限流、WebSocket 握手代理。包名 `com.soft.gateway.*`（cloud 分支） |
| `radish-websocket`（聚合父 `radish-websocket-parent`，可执行子模块 `app`，原 `radish-ws`） | 可执行 | 8082 | WebSocket 连接服务：唯一建立并持有长连接，内含内核实现与 SPI 实现（统一在 `com.soft.websocket.*`），主类 `com.soft.WebSocketApplication`（cloud 分支） |
| `radish-business`（目录，坐标 `radish-business-parent`） | 聚合父 | — | 业务聚合 POM，声明 `<modules>business-api, business</modules>` |
| `business-api`（目录 `radish-business/business-api`） | 库 | — | business 服务对外纯数据契约，硬依赖仅 `radish-common`，不含实现 |
| `radish-business`（目录 `radish-business/business`，坐标 `com.soft:radish-business`） | 可执行 | — | 业务服务：`com.soft.module.*` 扩展模块（高德天气 `ThirdInterface`、`TestController`），主类 `com.soft.BusinessApplication`；带 `application{,-dev,-prod}.yml` + `logback-spring.xml`，打 fat jar，端口由 Nacos `radish-business.yml` 下发 |

> 目录与坐标对应：`radish-common` 父目录的 artifactId 为 `radish-common-parent`，避免与子模块 `common` 的 `radish-common` 坐标冲突；原 `radish-websocket` 内核库改名 `common-websocket` 后又并入 `radish-websocket/app`，对外契约拆到 `radish-websocket-api`，坐标 `radish-websocket` 已改为聚合父 `radish-websocket-parent`，可执行子模块坐标为 `websocket`；`radish-business` 目录的 artifactId 为 `radish-business-parent`，子模块坐标为 `business-api` 与 `radish-business`。Java 包名、`spring.application.name`（`radish-ws`）、Nacos dataId（`radish-ws.yml`）与日志目录（`logs/radish-ws`）保持不变，未随模块目录改名。

> `radish-system` 为聚合父（`packaging=pom`，坐标 `com.soft:radish-system-parent`），下分 `system-api`（坐标 `com.soft:system-api`，纯库）与 `system`（坐标 `com.soft:system`，可执行 fat jar，依赖 `api`）。`api` 只存放跨模块**纯数据契约**：`com.soft.sys.enums`、`com.soft.sys.model.{dto,request,vo}`，**保持原包名不变**，因此 `system` 与其它模块无需改 import；`com.soft.sys.entity`、`com.soft.sys.service` 顶层接口与 `service.impl`、以及 easyexcel 导出模型 `ExportDeptExcelDTO` 全部留在 `system`，避免 `@TableName`/`@Alias`/`IService<T>`/`@ExcelProperty` 等持久层与导出能力及 Spring AI / Security / MultipartFile 等重依赖泄漏到 `api`。`api` 已彻底移除 MyBatis 依赖（model 类的 `@Alias` 注解已删除，由 system 侧 `mybatis-plus.type-aliases-package: com.soft.sys.entity, com.soft.sys.model.request, com.soft.sys.model.vo, com.soft.sys.model.dto` 扫描按类名自动注册别名），仅硬依赖 `spring-context`、`spring-security-core`、`validation-api`、`swagger-annotations`、`jackson-annotations`、`radish-common`（全仓已移除 `spring-modulith-starter-core` 及其 `@NamedInterface` / `@ApplicationModule` 注解，且 api 已无 MyBatis / EasyExcel 依赖）。依赖方向：`system → api → radish-common`，`api` 绝不可反向依赖 `system` 的实现包，也不声明 `spring-boot-maven-plugin`。

根 `pom.xml` 是父 POM：继承 `spring-boot-starter-parent:4.0.7`，`dependencyManagement` 统一钉版本（`spring-ai-bom`、`spring-cloud-dependencies:2025.1.0`（Oakwood，Boot 4.0.x 对应版本线）、`spring-cloud-alibaba-dependencies:2025.1.0.0`（适配 Boot 4.0.x / Cloud 2025.1.x，内置 nacos-client 3.1.1；官方 Spring Cloud BOM 在前、Alibaba BOM 在后）、内部模块、第三方依赖），`pluginManagement` 配置 compiler（启用 `-parameters` 与 Lombok 注解处理）、surefire（**默认跳过测试**）与 `spring-boot-maven-plugin`，并在 `<dependencies>` 中为所有子模块统一提供 `lombok`、`spring-boot-starter-logging`、`spring-boot-starter-test`。

**模块约束（改动时务必遵守）**：

- **常量使用边界**：只有字典值、枚举值、共享键名（请求头 / session attributes / 配置键 / Redis Hash field 等）放常量类或枚举类；URL、服务名、接口路径、超时数值、返回给前端的消息文案一律直接写字符串/字面量，**不进常量类**。
- `common`（坐标 `radish-common`）、`common-security`、`radish-websocket-api`、`business-api` 都是「库」不是应用：**绝不**声明 `spring-boot-maven-plugin`（否则 repackage 找不到主类而失败），不带任何 `application.yml` / `logback-spring.xml`（避免污染使用方 classpath）。`common` / `common-security` 的 `<parent>` 为 `radish-common-parent`，`radish-websocket-api` 的 `<parent>` 为 `radish-websocket-parent`，`system-api` / `system` 的 `<parent>` 为 `radish-system-parent`，`business-api` / `radish-business` 的 `<parent>` 为 `radish-business-parent`。
- `common`（坐标 `radish-common`）的框架依赖（spring-context / spring-tx / spring-webmvc / spring-webflux、servlet-api、validation-api、swagger annotations 等）一律 `<optional>true</optional>`（servlet-api 另加 `provided`），由使用方提供。
- `radish-websocket-api` 同样是「库」：不声明 `spring-boot-maven-plugin`、不带 `application.yml`；硬依赖仅 `radish-common`（传递 `fastjson2`），契约签名所需的 `spring-boot-starter-websocket` 为 `<optional>true</optional>`，由使用方按需提供（system 不需要 Servlet 栈 websocket，避免误装配端点）。内核实现的框架依赖全部归 `radish-websocket/app`。
- `common-security` 的硬依赖仅 `radish-common` 与 `spring-boot-starter-security`（**刻意非 optional**：这是该库的核心能力，使用方只需加一个依赖），servlet-api 为 `provided` + `optional`。它是唯一把 spring-security 传递给使用方的库；网关与 WS 服务**不引**本模块，classpath 保持无 spring-security。
- **依赖方向单向**：`radish-websocket-api` / `common-security` 只依赖 `radish-common`，**绝不**依赖 `com.soft.sys.*` / `com.soft.module.*`；业务模块依赖契约库并实现其 `api` 包下的 SPI，由 Spring 容器运行期回调（依赖倒置）。`radish-websocket/app` 依赖 `radish-websocket-api`，其它模块只拿契约、拿不到内核实现；`radish-business` 依赖 `business-api` + `radish-common` + `common-security`，是第二个接入 Spring Security 公共内核的业务模块。
- `common` 的 `@Component` / `@Configuration` 靠包扫描生效；**`common-security` 例外**：通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 的 `SecurityAutoConfiguration` 自动装配，主类无需把 `com.soft.security` 加进 `scanBasePackages`，后续业务模块加依赖即可用。system 主类 `com.soft.SystemApplication` 扫 `com.soft.sys` + `com.soft.module` + `com.soft.common`（**不扫 `com.soft.websocket`**，且 classpath 上已无内核实现类；`com.soft.module` 下的类已迁至 `radish-business`，此处为空扫）；网关主类 `com.soft.GatewayApplication` 扫 `com.soft.gateway`；WS 服务主类 `com.soft.WebSocketApplication` 扫 `com.soft.websocket`（本模块内的内核实现与 SPI 实现类，不再来自公共库）；business 主类 `com.soft.BusinessApplication` 扫 `com.soft.module` + `com.soft.common`（后者为 `HttpUtil` 等 `@Component`）。
- `com.soft.common.handle.GlobalExceptionHandler` **不得引用任何 Spring Security 异常类型**；认证/授权异常已拆到 `common-security` 的 `com.soft.security.handle.SecurityExceptionHandler`（由自动配置注册）。
- `com.soft.common.utils.HttpUtil` 是 `@Component` 且构造器注入 `WebClient`：网关与 ws 服务都不扫 `com.soft.common`，避免产生多余 Bean；common 的 R / 常量 / 枚举按类直接引用即可。`ResponseUtil` 依赖 Servlet 的 `HttpServletResponse`，**WebFlux 网关不可用**，改用 `GatewayResponseWriter`。
- `radish-gateway` 基于 **Spring Cloud Gateway Server WebFlux**（`spring-cloud-starter-gateway-server-webflux:5.0.0`，WebFlux + Reactor + Netty），**classpath 不得出现 spring-webmvc、不引 spring-boot-starter-security、不依赖 radish-websocket-api**：Servlet 栈的 `@EnableWebSocket` 内核无法在 Netty 上运行。因此 WebSocket 长连接独立拆到 `radish-websocket`（Servlet/Tomcat），网关只用 `ws://` 路由代理握手。网关只做认证，权限判定留在业务服务。依赖方向：`radish-gateway → radish-common`；`radish-websocket/app → radish-websocket-api → radish-common`（两者互不依赖）。
- **配置中心（cloud 分支）**：四个可执行模块均引入 `spring-cloud-starter-alibaba-nacos-config`，业务配置全部发布在 Nacos，源码副本位于 `nacos/dev/` 与 `nacos/prod/`（namespace 隔离环境，group `RADISH_GROUP`，5 个 dataId）。2025.1.x 起 **不再支持 `bootstrap.yml`**，只能 `spring.config.import`。Nacos 引导参数（`server-addr` / `namespace` / `username` / `password` / `group` / `enabled`）**写死在各模块 `application-dev.yml` / `application-prod.yml`，不用占位符**，且 `spring.config.import` 的 nacos 条目必须与它们放在同一 profile 文件（import 在该文件被处理时就要连 Nacos，参数只能来自同文件）；`application.yml` **只保留 4 类引导配置**：`spring.application.name`、`spring.profiles.active`、`optional:file:.env[.properties]`、以及 gateway/ws 的 `spring.main.web-application-type`（容器栈硬约束）；其余 `server.*`、`spring.ai.*`、`spring.mail.*`、`mybatis-plus.*`、`springdoc.*`、`knife4j.*`、`web-client.*`、`minio.*`、`geo.*`、路由/限流/日志/`management.*` 全部迁入 `nacos/`。⚠️ import 保留 `optional:` 前缀是为了让应急开关可用（实测去掉后 `--spring.cloud.nacos.config.enabled=false` 会报 `Unable to load config data` 而失效），代价是 Nacos 可达但 dataId 缺失时会静默跳过、配置退回默认值，上线前必须确认 namespace 下 4 个 dataId 齐全。profile 文件**只放引导参数，禁止放业务配置**（profile-specific 优先级高于 import 导入的配置中心内容，写业务配置会覆盖 Nacos）。敏感值仍由 `.env` / 环境变量以 `${...}` 注入，不落 Nacos；应急可用 `--spring.cloud.nacos.config.enabled=false` 覆盖写死值跳过配置中心。

- **服务注册与发现（cloud 分支）**：四个可执行模块均引入 `spring-cloud-starter-alibaba-nacos-discovery`（2025.1.0.0，nacos-client 3.1.1），由 `NacosServiceRegistryAutoConfiguration` 在 Web 容器就绪后自动注册，服务名取 `spring.application.name`（`radish-gateway` / `radish-system` / `radish-ws` / `radish-business`，与模块目录 `radish-websocket` 不同）。`spring.cloud.nacos.discovery.*` 引导参数（`enabled` / `server-addr` / `username` / `password` / `namespace`）与 config 引导参数一起**写死在各 `application-{profile}.yml`**，namespace 同样必须是**命名空间 ID**。**注册分组保持默认 `DEFAULT_GROUP`**：配置中心的 `RADISH_GROUP` 是另一套概念，若把 `discovery.group` 设成 `RADISH_GROUP`，控制台默认分组的服务列表里看不到服务。注册实例为临时实例（ephemeral），心跳 5s / 超时 15s；`/actuator/health` 的 `discoveryClient` 会列出已发现服务。路由 URI 仍是 `${SYSTEM_SERVICE_URI}` / `${WS_SERVICE_URI}` 静态占位符，切 `lb://` 需另行改动。

## Build & Run Commands

```bash
# 全量构建（父 POM 的 surefire 配置默认跳过测试）
mvn clean package

# 只构建可执行模块及其依赖
mvn -pl radish-monolithic -am clean package
mvn -pl radish-gateway -am clean package
mvn -pl radish-websocket/app -am clean package
mvn -pl radish-business/business -am clean package

# 运行单体（dev profile 默认）
mvn -pl radish-monolithic spring-boot:run
# 或直接跑 fat jar
java -jar radish-monolithic/target/radish-monolithic-1.0-SNAPSHOT.jar

# prod profile
java -jar radish-monolithic/target/radish-monolithic-1.0-SNAPSHOT.jar --spring.profiles.active=prod

# ========== 本地联调环境（Nacos 3.x + Redis，仅开发用）==========
# 在 imba-radish/ 目录执行；compose 自动读取同目录 .env 的 REDIS_PASSWORD / REDIS_PORT
docker compose -f docker-compose.local.yml up -d
NACOS_NAMESPACE_ID_DEV=e6515e90-9528-47fc-94ae-5751463f8b5a \
  bash script/nacos-import.sh http://192.168.226.130:8848   # 同步 8 个 dataId（v3 Admin API）
# 控制台 http://127.0.0.1:18080/（容器 8080 映射到 18080，避开网关 8080）

# 运行网关与 WS 服务（dev profile 默认；三者需共用同一 Redis 库，且需先启动 Nacos Server 3.x）
java -jar radish-gateway/target/radish-gateway-1.0-SNAPSHOT.jar
java -jar radish-websocket/app/target/radish-websocket-1.0-SNAPSHOT.jar
java -jar radish-business/business/target/radish-business-1.0-SNAPSHOT.jar

# 本地无 Nacos Server 时应急启动（命令行覆盖 profile 文件里写死的 enabled）
# 注意：此时业务配置全无，端口/数据源/路由等需自行补 --server.port 等参数
java -jar radish-gateway/target/radish-gateway-1.0-SNAPSHOT.jar --spring.cloud.nacos.config.enabled=false

# 跑单个测试
# 注意：父 POM 的 surefire pluginManagement 写死了 <skipTests>true</skipTests>，
# 命令行 -DskipTests=false 不会生效；需先临时移除该配置，再执行：
mvn test -Dtest=SelfEngineLogicTest -DfailIfNoTests=false
```

现有测试：`radish-monolithic/src/test/java/com/test/AESTest.java`、`SelfEngineLogicTest.java`（自研工作流引擎逻辑测试）。

端口：monolithic `8081`、gateway `8080`（Netty）、ws `8082`（Tomcat），context-path 均为 `/`。

## Prerequisites

- Java 21
- Maven 3.6.3+（Spring Boot 4 的最低要求；多模块构建建议 3.9.x）
- Nacos Server **3.x**（8848 HTTP + 9848 gRPC；nacos-client 3.1.1 要求 3.x Server）。`spring.cloud.nacos.config.namespace` 必须是**命名空间 ID 而不是名称**：dev 命名空间名称为 `radish-dev`，实际 ID 为 `e6515e90-9528-47fc-94ae-5751463f8b5a`；`radish-prod` 命名空间尚未创建，创建时把 ID 显式填成 `radish-prod`（若由 Nacos 自动生成 UUID，需同步改 profile 文件）。group `RADISH_GROUP`。地址 / 命名空间 / 账号密码**写死**在各模块 `application-dev.yml` / `application-prod.yml`（dev 为 `192.168.226.130:8848` + `nacos/nacos`；prod 上线前必须改成实际值，且文件会入库，生产凭据建议用 `SPRING_CLOUD_NACOS_CONFIG_USERNAME` / `SPRING_CLOUD_NACOS_CONFIG_PASSWORD` 环境变量覆盖）。配置源文件在 `nacos/`，需先导入对应 namespace。已有 Nacos 时无需 compose，直接 `NACOS_NAMESPACE_ID_DEV=e6515e90-9528-47fc-94ae-5751463f8b5a bash script/nacos-import.sh http://192.168.226.130:8848` 同步/发布配置（不指定 namespace ID 会新建同名 ID 的命名空间，应用读不到）。本机无 Nacos 时用 `docker-compose.local.yml`（`nacos/nacos-server:v3.3.2` + `redis:7-alpine`，控制台 18080、API 8848、gRPC 9848）起环境再导入；3.3+ 默认开启鉴权且无内置默认密码，脚本会先走 `/nacos/v1/auth/users/admin` 初始化。
- External services declared in `.env` — MySQL (master), PostgreSQL (dev slave；prod 仅 master), Redis (dev DB 15 / prod DB 14，现由共享配置 `radish-common.yaml` 统一), MinIO, DeepSeek API, SMTP (QQ 邮箱), 高德地图 API。

  ⚠️ `.env` 必须位于**启动进程的工作目录**下，由 `application.yml` 的 `spring.config.import: optional:file:.env[.properties]` 加载（可选，原 `EnvLoaderHandler` 已停用）。当前 `.env` 位于 `imba-radish/` 根目录，需包含以下变量：
  `EMAIL_USERNAME`、`EMAIL_PASSWORD`、`DATASOURCE_URL/USERNAME/PASSWORD_MYSQL_MASTER`、`DATASOURCE_URL/USERNAME/PASSWORD_MYSQL_SLAVE`、`REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`、`MINIO_URL`、`MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY`、`MINIO_DEFAULT_BUCKET`、`DEEPSEEK_API_KEY`、`DEEPSEEK_BASE_URL`、`DEEPSEEK_MODEL`、`GAO_DE_API_KEY`。

  ⚠️ Nacos 下发配置里的 `${REDIS_HOST}` / `${REDIS_PORT}` / `${REDIS_PASSWORD}` 均取自 `.env`：若 `REDIS_HOST` 指向外部 Redis，导入配置后应用仍连该外部实例，此时可只启动 `nacos` 服务；若想用 compose 的本地 Redis，把 `REDIS_HOST` 改为 `127.0.0.1`（compose 已用同一个 `REDIS_PASSWORD` 给容器设密码）。

## Architecture Overview

**Tech Stack**: Spring Boot 4.0.7 / Java 21（虚拟线程）/ MyBatis Plus 3.5.16 / dynamic-datasource 4.3.1 / Spring Security / WebSocket / Redis / MinIO / Flyway / Spring AI 2.0.0 (DeepSeek) / Quartz / EasyExcel + POI / Knife4j / Hutool + Fastjson2 + OkHttp。

**事件驱动（`com.soft.sys.event`）**：通知改为 Spring `ApplicationEvent` 驱动，**不再使用 RabbitMQ**（无 RabbitMQ 依赖/配置/消费者）：
- `EmailPublisher` 发布 `EmailDTO` 事件 → `MessageEventListener.sendCaptcha`（`@Async @EventListener`）用 `JavaMailSender` 发信（主题优先取事件自带 subject，否则回退 `radish.captcha.topic`）。
- `SysLogPublisher` 发布 `LogDTO` 事件 → `MessageEventListener.saveSysLog` 异步落库（`SysLogAspect`、`LoginLogFilter` 均通过它写日志）。
- `WorkflowEventPublisher` 发布 `WorkflowEventDTO` → `WorkflowEventListener`（`@Async @EventListener`）向接收人所有在线设备推送 `WORKFLOW_NOTIFY` WebSocket 消息，并按 `radish.workflow.email-enable` 决定是否发邮件。

**AI 对话（WebSocket `AI` 指令）**：
- `ChatHandler` 用 Spring AI `ChatClient`（DeepSeek）流式回答；问题/答案落 `sys_dialogue_details`。流式 token 按 60ms 间隔攒批推送（降低 WS 帧频率），`retry(10)`，完成时冲刷缓冲并落库。
- **Function Calling**：原 `tools(thirdInterface)`（`com.soft.module.thirdapi.gaode.ThirdInterface` 的高德天气 / 行政区划 `@Tool` 方法）已随业务模块拆分移除，`AIHandler` 不再注册外部工具；相关类在 `radish-business`。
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
| `com.soft.SystemApplication` | 入口。通过 `SpringApplicationBuilder` 注入 `EnvLoaderHandler` 读取 `.env` → Spring Environment。注解 `@EnableCaching` + `@EnableScheduling`。 |
| `com.soft.sys.controller` | REST 控制器（22 个）：用户、角色、菜单、权限、部门、字典、日志、文件、公告、对话/对话详情、定时任务/记录、密钥、仪表盘（`DashboardController`）、监控（`SysActuatorController`）、Redis 监控（`SysRedisController`）、认证（`AuthController`）、验证码/邮件（`MessageController`）、流程目录（`WfProcessController` `/workflow/process`）与流程办理（`WorkflowController` `/workflow`）。 |
| `com.soft.sys.service` / `impl` | 23 个接口 + 24 个实现（`*ServiceImpl` 继承 MyBatis Plus `ServiceImpl<M, E>`）。含 `UsersDetailServiceImpl`（Spring Security `UserDetailsService`）、`SecretKeyService`、`MonitorService`、`RedisMonitorService`、`DashboardService`、`DialogueContextService`、`WfProcessService`、`WorkflowService` 等。 |
| `com.soft.sys.mapper` | 27 个 MyBatis Plus Mapper，对应 `.xml` 位于 `src/main/resources/mapper/sys/`。 |
| `com.soft.sys.entity` | 27 个业务实体 + `BaseEntity`。`BaseEntity` 提供 `id`、`createBy/Time`、`updateBy/Time`、`delFlag`（自动填充；**逻辑删除已停用**，`delFlag` 仅保留兼容历史数据，插入恒为 0，不参与查询）。主键策略由全局配置 `id-type: assign_id` 控制。 |
| `com.soft.common.constants` | 6 个常量类：`BaseConstant`、`DictConstant`、`GatewayIdentityConstant`、`RegexConstant`、`TokenConstant`、`WebSocketConstant`（只放共享键名/字典值类常量；URL、服务名、超时、返回消息直接写字符串，不进常量类。原 `RedisConstant` 已升级为 `com.soft.common.enums.RedisKeyPrefix` 枚举；`RabbitmqConstant` 已随 RabbitMQ 移除）。 |
| `com.soft.common.enums` | 共享枚举（12 个）：`ResultEnum`、`LogModuleEnum`、`LogTypeEnum`、`KeyTypeEnum`、`QuartzIntervalEnum`、`DeviceTypeEnum`、`RedisKeyPrefix`、`WorkflowInstanceStatusEnum`、`WorkflowRecordActionEnum`、`WorkflowTaskActionEnum`、`WorkflowTaskStatusEnum`。仍留在 `com.soft.sys.enums`：`LogLevelEnum`、`WebSocketOrderEnum`。 |
| `com.soft.sys.model.dto` | 内部传输对象（16 个，含 `EmailDTO`、`LogDTO`、`WorkflowEventDTO`、`MetricRowDTO` 等）。 |
| `com.soft.sys.model.vo` | 响应视图对象（73 个）。 |
| `com.soft.sys.model.request` | 入参请求体（58 个）。 |
| `com.soft.common.model.ctf` | `MenuTree` 树接口。 |
| `com.soft.sys.core.conf` | `@Configuration` 类（13 个）：`AsyncConfig`（`@Async` 默认虚拟线程执行器）、`CacheErrorHandlerConfig`（缓存反序列化失败自愈）、`CaptchaConfig`、`HttpServiceConfig`（注册 `WsInternalApi` 声明式代理）、`JacksonConfig`、`Knife4jConfig`、`MinioConfig`、`MybatisPlusConfig`、`QuartzConfig`、`RedisConfig`、`ThreadPoolConfig`、`TransactionConfig`、`WebClientConfig`（仅服务 `HttpUtil` 的第三方 HTTP 调用）。`WebSocketConfig` 已移至 `radish-websocket/app`，`SecurityConfig` 已移至 `common-security`（改为自动装配）。 |
| `com.soft.sys.core.filter` | 仅剩 `LoginLogFilter`（只拦截 `POST /auth/login`，对 password/验证码等字段脱敏后记录登录日志），不加 `@Component`，由 `com.soft.sys.core.security.LoginLogFilterCustomizer` 经公共 SPI 注册。`GatewayIdentityAuthenticationFilter` 已移至 `common-security`。过滤器链顺序仍敏感：**LoginLogFilter → GatewayIdentityAuthenticationFilter → 业务**。`RateLimitFilter` 已移除，限流由网关统一执行。 |
| `com.soft.sys.core.aspect` | AOP：`SysLogAspect`（`@SysLog` 审计日志，经 `SysLogPublisher` 发布事件）、`SysLockAspect`（`@SysLock` 分布式锁）、`AccessControlAspect`。 |
| `com.soft.sys.core.handle` | `LogoutAfterSuccessHandler`（实现 `SecurityLogoutHandler` SPI，清理 token / 设备 / 指纹 / WS 会话）、`ScheduleJobLoadHandler`（启动时从 `sys_schedule_job` 加载已启用任务并注册 Quartz）。`AuthenticationHandler` / `CustomAccessDeniedHandler` / `SecurityExceptionHandler` 已移至 `common-security`；`EnvLoaderHandler` 与 `GlobalExceptionHandler` 在 `com.soft.common.handle`。 |
| `com.soft.sys.core.security` | system 对公共内核 SPI 的实现：`SystemPermissionProvider`（权限数据取 `sys_permission`）、`LoginLogFilterCustomizer`（挂登录日志 Filter）。 |
| `com.soft.common.annotation` | `AccessControl`、`LogIgnore`、`SysLock`、`SysLog`。 |
| `com.soft.sys.core.listener` | `SystemConfigInitializer`（启动补齐品牌配置数据）、`LoginSecretKeyInitializer`（启动兜底生成登录 RSA 密钥）。原 `ApplicationShutdownListener` 已迁至 `radish-websocket/app` 的 `com.soft.websocket.listener.WsShutdownListener`。 |
| `com.soft.security.*`（`common-security`） | Spring Security 公共内核，见下方「Spring Security 公共内核」章节。 |
| `com.soft.gateway`（`radish-gateway`） | WebFlux 网关，主类 `com.soft.GatewayApplication`。`auth/`（`GatewayIdentity`、`GatewayIdentityResolver` 响应式 SPI、`RedisGatewayIdentityResolver`）、`constant/GatewayConstant`、`config/`（`RedisConfig` 与单体同款序列化、`GatewayErrorWebExceptionHandler` 统一异常响应）、`filter/`（`RateLimitGlobalFilter` → `AuthorizationGlobalFilter`，均为 `GlobalFilter`）、`properties/`（`AuthorizationIgnoreProperty`、`RateLimitProperty`）、`util/GatewayResponseWriter`（WebFlux 写 JSON）。 |
| `com.soft.websocket`（`radish-websocket-api` + `radish-websocket/app`） | 契约、内核实现与 WS 服务自身类共用包名：`api/`（SPI 接口、`WsContext`）、`constant/`（`WebSocketOrders`）、`receive/`、`send/` 在 api 库；app 内含 `config/`（`WebSocketConfig`、`WebSocketProperty`、`RedisConfig`、`AsyncConfig` 虚拟线程、`HttpServiceConfig` 注册 `SystemUpstreamApi` 声明式代理）、`auth/`（`WsIdentity`、`WsIdentityResolver` SPI、`RedisWsIdentityResolver`）、`controller/WsInternalController`（`/internal/ws/**` 内部接口，仅服务间调用）、`forward/WsBusinessForwarder`（经声明式契约转发上行指令）、`listener/WsShutdownListener`（关闭时清理连接）、`decorator/`、`handler/`（路由器 + PING）、`interceptor/`、`registry/`、`session/`、`task/`，以及根包下 `WsHandshakeAuthenticator`（实现内核 SPI）、`WsPresenceService`（`WebSocketPresenceService` 门面实现）、`LocalWebSocketMessageSender`（`WebSocketMessageSender` 本地实现）三个 SPI 实现（原 `com.soft.ws` 包已并入、不再存在）。主类 `com.soft.WebSocketApplication` 在 `com.soft`。 |
| `com.soft.sys.websocket.remote`（system） | 远程门面：`RemoteWebSocketMessageSender`、`RemoteWebSocketPresenceService`（含踢下线时的 token / USER_DEVICES / FINGERPRINT 认证域清理）均注入 `com.soft.common.api.WsInternalApi` 声明式契约，`RemoteWsFallback` 统一容错（下发类只记日志、查询类返回兜底值），`WsUpstreamController` 接收 WS 服务转发的上行指令。原 `RemoteWsClient`（手写 `LoadBalancerClient.choose()` + 每次 clone `WebClient.Builder`）已删除。单体残留的 8 个 handler、`ForceOfflineService`、`LocalWebSocketPresenceService` 已删除。 |
| `com.soft.common.api` | 跨进程契约接口：`WsInternalApi`（system → WS 的 `/internal/ws/**` 11 个端点）、`SystemUpstreamApi`（WS → system 的 `/internal/ws/upstream`）。基于 `@HttpExchange` / `@PostExchange` / `@GetExchange`，参数名显式写进 `@RequestParam`，文本负载统一 UTF-8。公共模块只留契约，不注册 Bean。 |
| `com.soft.common.http` | `HttpServiceClientFactory`（`RestClient` + `RestClientAdapter` + `HttpServiceProxyFactory` 生成单例声明式代理）与 `ServiceDiscoveryInterceptor`（逐请求用 `LoadBalancerClient` 把 baseUrl 的服务名占位 host 换成 Nacos 实例地址）。内部端点超时直接在工厂内配置（连接 3s / 读取 10s）。 |
| `com.soft.sys.event` | Spring Event 事件驱动：`EmailPublisher`、`SysLogPublisher`、`WorkflowEventPublisher`、`MessageEventListener`、`WorkflowEventListener`。 |
| `com.soft.sys.quartz` | `annotation/`：`@QuartzJob`（含 `@Component` 元注解，code→类的白名单）；`registry/`：`QuartzJobRegistry`（启动时扫描内存注册表，供下拉框与反射解析）；`core/`：`QuartzJobConfigurer`（校验、Trigger 构建与幂等同步）；`job/`：`NmapScanScheduler`、`UpdatePrimaryKey`（`@QuartzJob` + `@DisallowConcurrentExecution`）；`listener/`：`LoggingJobListener`；`log/`：`QuartzAppender`。Quartz 为内存 JobStore，线程数 5，`sys_schedule_job.job_class` 存 `@QuartzJob.code`，同时作为 Quartz `JobKey`/`TriggerKey` 的 name，唯一键 `(job_group, job_class)`；原 `job_type` 字段及字典已移除。 |
| `com.soft.sys.async` | 异步操作：`FileDeleteAsync`（后台 MinIO 对象清理）。`SendPingAsync` 已移至 `radish-websocket/app` 的 `com.soft.websocket.task`。 |
| `com.soft.sys.schedule` | 调度任务：`ChunkCleanupJob`（按 `radish.upload.*` 周期回收超时分片目录）。`WebSocketHeardHeatTimer` 已移至 `radish-websocket/app` 的 `com.soft.websocket.task`。 |
| `com.soft.sys.monitor` | 指标与健康监控：`MetricCollector`、`MetricSnapshotHolder`、`MetricRollupJob`、`HealthProbe`、`MonitorAggregateService`。 |
| `com.soft.sys.file` | `ChunkStorage`：用户级上传分片目录与原子落盘/合并。 |
| `com.soft.common.utils` | `AESUtil`、`RSAUtil`、`CommonUtil`（AES/RSA 均为静态工具）、`ResponseUtil`、`HttpUtil`、`FileNameUtil`、`TreeCascadeUtil`、`TokenIdentityUtil`（token 身份 Hash 的统一读写，供 system / 网关 / WS 共用）。仍留 `com.soft.sys.utils`：`MinioUtil`（MinioClient）；`SecurityUtil` 已移至 `com.soft.security.util`（基于 `SecurityUser` 契约的泛型 `getUserInfo()`）。 |
| `com.soft.sys.workflow` | `WorkflowEngine` 接口；`listener/FlowEventListenerInvoker`；`self/` 自研引擎实现（见 Workflow engine）。共享模型与契约在 `com.soft.common.workflow`。 |
| `com.soft.sys.properties` | `@ConfigurationProperties`（3 个）：`RadishProperty`（`radish.*`：captcha/graphics/token/lock/log/workflow/upload）、`MinioProperty`（`minio.*`）、`WebClientProperty`（`web-client.*`）。`AuthorizationIgnoreProperty`（`spring.security.permit.url`）已移至 `com.soft.security.config`，由 `@EnableConfigurationProperties` 注册；`WebSocketProperty` 已移至 `radish-websocket/app` 的 `com.soft.websocket.config`；`RateLimitProperty` 已随 system 限流移除，仅网关保留。 |
| `com.soft.module` | 扩展模块（原 Modulith 边界注解已移除，改为按包名与人工约定隔离）。**已从 `radish-system/system` 迁至 `radish-business/business`**，含高德天气第三方 API 封装（`ThirdInterface`，带 `@Tool` 注解）与 `TestController`；`system` 侧不再有该包下的类。 |
| `com.soft.common.handle` | `EnvLoaderHandler`、`GlobalExceptionHandler`。 |
| `com.soft.common.resultapi.R<T>` | 统一 REST 响应 `{timestamp, code, msg, data, extra}`，工厂方法 `R.ok(data)`、`R.fail(msg)`。 |
| `com.soft.common.exception` | `GlobalException`。 |

### Spring Security 公共内核（common-security）

`common-security`（`com.soft.security.*`）是与 `radish-websocket-api` 同构的「契约库 + 依赖倒置」模块：**只需在业务模块 POM 加一个 `com.soft:common-security` 依赖**，`SecurityAutoConfiguration` 通过 `AutoConfiguration.imports` 自动装配，无需改主类扫描包、无需重复声明 `spring-boot-starter-security`、无需再写 `SecurityConfig`。

开箱即得：`@EnableWebSecurity` + `@EnableMethodSecurity`、无状态 `SecurityFilterChain`（`SessionCreationPolicy.STATELESS` + `RequestAttributeSecurityContextRepository`）、网关注入身份头认证、`cps` 权限判定 Bean、`PasswordEncoder` / `AuthenticationManager`、认证/授权异常统一 `R` 响应、白名单属性 `spring.security.permit.url`。网关（WebFlux）与 WS 服务刻意不引本模块。

| 子包 | 内容 |
|---|---|
| `api/` | SPI 契约：`SecurityUser`（登录用户契约，`extends UserDetails` + `Long getId()`）、`GatewaySecurityUser`（无用户库时的轻量主体）、`PermissionProvider`（权限数据）、`SecurityLogoutHandler`（登出清理）、`SecurityFilterChainCustomizer`（过滤器链扩展） |
| `config/` | `SecurityAutoConfiguration`（自动装配，`beforeName` 指向 Boot 的 `ServletWebSecurityAutoConfiguration`）、`AuthorizationIgnoreProperty`（`spring.security.permit`） |
| `constant/` | `SecurityConstant`（登出路径、白名单前缀、`cps` Bean 名等） |
| `filter/` | `GatewayIdentityAuthenticationFilter`（信任 `X-User-Id` / `X-User-Name`，装配安全上下文） |
| `handle/` | `AuthenticationHandler`、`CustomAccessDeniedHandler`、`DefaultLogoutSuccessHandler`、`SecurityExceptionHandler` |
| `permission/` | `CustomPermissionService`（`cps`）、`DefaultPermissionProvider`（未配置权限数据时放行） |
| `util/` | `SecurityUtil`（泛型 `getUserInfo()` / `getRoleCodes()` / `isAdmin()`） |

**后续业务模块接入步骤**：① POM 加 `common-security`；② Nacos dataId 配 `spring.security.permit.url`（剥离网关前缀后的原路径）；③ 需要用户库时提供 `UserDetailsService`，其返回类型实现 `SecurityUser`（如 system 的 `UserDTO`），内核会核对网关 `X-User-Id` 与用户主键；不提供则只用身份头建立轻量上下文；④ 需要权限码判定时提供 `PermissionProvider` Bean，`@PreAuthorize("@cps.hasPermission('...')")` 立即生效；⑤ 需要清理 token/设备/会话时提供 `SecurityLogoutHandler` Bean；⑥ 需要追加业务 Filter 时提供 `SecurityFilterChainCustomizer` Bean。所有 SPI 均可缺省（`cps` 判定放行、登出仅返回成功响应）。

注意：`SecurityExceptionHandler` 由自动配置以 `@Bean` 注册，不能搬进 `radish-common` 的 `GlobalExceptionHandler`（网关等未引 spring-security 的模块启动会 `NoClassDefFoundError`）。`GatewayIdentityAuthenticationFilter` 只把身份解析包在 try 里，业务异常继续抛给 `GlobalExceptionHandler`，不会被吞成 401。

### WebSocket Architecture (契约库 + 内核实现 + 依赖倒置)

`radish-websocket-api` 只放契约（SPI 接口、`WsContext`、请求/响应模型、内核指令常量），内核实现只在 `radish-websocket/app`；业务逻辑始终写在业务模块，通过实现 `api` 包的 SPI 由 Spring 容器回调注册。

```
[使用方: radish-monolithic / 未来的业务服务]
  implements WebSocketConcreteHandler<T>        (业务指令，@Component 自动发现)
  implements WebSocketHandshakeAuthenticator   (仅 radish-websocket 实现)
  依赖 WebSocketMessageSender / WebSocketPresenceService 门面
        │ 编译期依赖（单向）
        ▼
[radish-websocket/app 内核]
  WebSocketConfig → WebSocketHandshakeInterceptor → SPI
  WebSocketHandler (路由器，按 order 取注册表)
    → WebSocketConcreteRegistry (@PostConstruct 扫描所有 WebSocketConcreteHandler<?> Bean)
      → WebSocketConcreteHolder (order string → handler)
```

**契约与内核包结构（`radish-websocket-api` + `radish-websocket/app`）**

`api/` / `constant/` / `receive/` / `send/` 在 api 库（其它模块只依赖它）；`config/` / `decorator/` / `handler/` / `interceptor/` / `registry/` / `session/` / `task/` 只在 app 内。

| Sub-package | Content |
|---|---|
| `api/` | 契约与 SPI：`WebSocketConcreteHandler<T>`、`WsContext`、`WebSocketConcreteHolder`、`WebSocketHandshakeAuthenticator`、`WebSocketBusinessForwarder`（上行业务指令转发 SPI）、`WsUpstreamHandler<T>` / `WsUpstreamContext`（业务侧上行契约）；门面 `WebSocketMessageSender` / `WebSocketPresenceService` |
| `config/` | `WebSocketConfig`（`@EnableWebSocket` 注册 `/ws`，随 app 模块加载，无开关）、`WebSocketProperty`（`websocket.*`：`allowed-origins` / `binary-order` / `business-orders`） |
| `constant/` | `WebSocketOrders` — 内核框架指令常量 `PING` / `PONG` / `FORCE_OFFLINE` |
| `decorator/` | `CustomWebSocketHandlerDecorator`（用 `WsContext` 取 userId/deviceType，不碰 UserDTO） |
| `handler/` | `WebSocketHandler`（路由器）、`PingHandler` / `PongHandler`（内核心跳闭环处理器，`PONG` 已按 `WsContext` 契约重写并迁回内核） |
| `interceptor/` | `WebSocketHandshakeInterceptor`（Spring `HandshakeInterceptor` 适配器，委托 SPI） |
| `receive/` / `send/` | 上行请求与下行响应 POJO |
| `registry/` | `WebSocketConcreteRegistry` — `@PostConstruct` 自动发现所有 `WebSocketConcreteHandler<?>` Bean |
| `session/` | `WebSocketSessionManager` — 静态内存 `ConcurrentHashMap`，key 为 `userId:deviceType` |
| `task/` | `SendPingAsync`、`WebSocketHeardHeatTimer`（心跳调度） |

**业务侧 handler 分层**：框架级心跳处理器 `PongHandler` 已按 `WsContext` 契约重写并迁回 `radish-websocket/app` 内核，与 `PingHandler` 构成心跳闭环；单体残留的本地内存版门面实现已删除。业务指令不再在 WS 连接服务执行，改由 `radish-system` 实现 `WsUpstreamHandler<T>`（`AIHandler`、`RefreshTokenHandler`），经 `WsUpstreamController` 接收转发并用 `WebSocketMessageSender` 定向回写。`WebSocketOrderEnum` 留在 `com.soft.sys.enums`，供业务侧指令取值使用。

- **SPI 契约**：`WebSocketConcreteHandler<T>`（`handle(WsContext, message)` + `String getOrder()`）、`WebSocketHandshakeAuthenticator`（`authenticate(ServerHttpRequest, attributes)`）。`WsContext` 屏蔽底层 `WebSocketSession`（`userId` / `deviceType` / `attributes` / `send`；`session()` 仅作过渡期使用），便于网关化时替换为远程上下文；用户 ID 由握手鉴权实现以 `WebSocketConstant.WS_USER_ID` 写入 attributes。
- **开启 `/ws` 的服务必须提供的 Bean**：`WebSocketHandshakeAuthenticator`（握手鉴权，实现方须写入 `WS_USER_ID`、`DEVICE_TYPE`、`WEBSOCKET_USER`、`AUTHORIZATION`）、`WebSocketPresenceService`（在线状态/踢下线，`WebSocketHeardHeatTimer` 依赖它）、`WebSocketMessageSender`（`/internal/ws/**` 下发与 `WsPresenceService.kick` 依赖它）、`RedisTemplate<String, Object>`（`WebSocketConfig` 与装饰器依赖）。缺少任一会导致启动失败；目前仅 `radish-websocket` 开启端点，分别由 `WsHandshakeAuthenticator`、`WsPresenceService`、`com.soft.websocket.LocalWebSocketMessageSender`、`com.soft.websocket.config.RedisConfig` 提供；内核只保留 SPI 接口，不自带实现；`radish-system` 由 `RemoteWebSocketPresenceService` / `RemoteWebSocketMessageSender`（经 `WsInternalApi` 声明式契约调用 `radish-websocket` 的 `/internal/ws/**`）提供门面实现，但不注册 `/ws`，无需握手鉴权实现。
- 新增内核指令：实现 `WebSocketConcreteHandler<T>` 并声明为 Spring Bean，`WebSocketConcreteRegistry` 自动发现，无需改动内核；指令标识为字符串。
- 新增业务指令：在 `radish-system` 实现 `WsUpstreamHandler<T>` 并声明为 Spring Bean，同时在 Nacos `radish-websocket.yml` 的 `websocket.business-orders` 白名单加入该指令；WS 服务通过 `WebSocketBusinessForwarder` 转发给 `WsUpstreamController`，业务侧用 `WsUpstreamContext.send` 定向回写。
- **门面（业务侧只依赖这两个接口）**：`WebSocketMessageSender`（`send` / `sendToDevice` / `sendToUser`）与 `WebSocketPresenceService`（在线状态、关闭会话、`kick`、`sessionKeys`）。「本地 / 远程」实现分属不同进程、不是新旧两版：`LocalWebSocketMessageSender` 放在 `radish-websocket/app` 的 `com.soft.websocket`（与 `WsPresenceService` 并列），由唯一持有会话表的连接服务加载，负责把 `/internal/ws/**` 下发请求落到本地 `WebSocketSessionManager`；实现放在使用方模块、内核只留 SPI，与 `WebSocketPresenceService` / `WebSocketBusinessForwarder` / `WebSocketHandshakeAuthenticator` 的依赖倒置方式一致。`radish-system` 只依赖 `radish-websocket-api` 契约，只加载 `RemoteWebSocketMessageSender` / `RemoteWebSocketPresenceService`，进程内没有本地实现，也不存在 Bean 冲突。**删掉本地实现会让 WS 服务启动缺 `WebSocketMessageSender` Bean**（`WsPresenceService.kick`、`WsInternalController` 依赖它）。业务侧（Auth/用户/工作流/登出/关闭监听/心跳调度）已全部收口到门面，不再直接 import `WebSocketSessionManager` 或 `ForceOfflineService`；单体的 `LocalWebSocketPresenceService` 已删除，`kick` 的认证域清理由 `RemoteWebSocketPresenceService` 承担。
- **仅服务端下发的指令**：`FORCE_OFFLINE`、`WORKFLOW_NOTIFY` 不注册客户端处理器，客户端上行会被 `WebSocketHandler` 拒绝。
- **WebSocket 配置**：`WebSocketProperty` 提供 `websocket.allowed-origins`（允许来源）、`websocket.binary-order`（二进制帧路由指令，dev/prod 均为 `FILE_TRANSFER`）与 `websocket.business-orders`（允许上行的业务指令白名单）；内核不内置任何业务指令名，未配置时二进制帧忽略。
- **指令白名单**：连接服务先查本地 `WebSocketConcreteHolder`（内核指令），未命中再查 `websocket.business-orders` 白名单并转发到业务服务；其余未注册指令（含仅服务端下发的 `FORCE_OFFLINE` / `WORKFLOW_NOTIFY`）一律拒绝。
- **多设备与互踢**：`DeviceTypeEnum`（`web` / `app` / `mini-program`，缺省归为 `web`）。不同设备类型可同时在线，同类型互斥：新登录时 `AuthServiceImpl` 通过 `WebSocketPresenceService.kick` 踢掉同类型旧会话。`WebSocketSessionManager` 按 `userId:deviceType` 存会话。
- **心跳**：`WebSocketHeardHeatTimer` 每 15 秒通过 `SendPingAsync`（`@Async` 虚拟线程）给所有会话发 PING，同时在 Redis `PING_STATUS` 写入 40 秒占位标记；客户端回 `PONG` 后 `PongHandler` 清除标记，标记过期未清除说明客户端失联，下一次心跳会移除会话。`PongHandler` 还会检查 token 剩余 TTL `< 60s` 时在响应里带 `refreshFlag` 提示刷新 token。
- **微服务演进**：内核实现只在 `radish-websocket/app`，`WebSocketConfig` 随本模块加载、不再需要 `@ConditionalOnProperty` 开关，Nacos 里 `websocket.gateway.enabled` 一项已无意义；`radish-system.yml` 已删除整个 `websocket.*` 段，所有连接由 `radish-websocket` 独占。其它模块只依赖 `radish-websocket-api` 契约，classpath 上没有内核实现类。终局形态为「WS 服务独占长连接 + Redis 连接注册表 + Pub/Sub 上下行」。

### Service-to-Service Calls（声明式 HTTP 接口）

模块间调用统一走 **`@HttpExchange` 声明式契约 + `RestClient`**，不引 OpenFeign（BOM 虽有 `spring-cloud-openfeign-dependencies:5.0.0`，但会并行第二套 HTTP 栈与编解码配置），也不再手写 `LoadBalancerClient.choose()` + 拼 URL。

- **契约在公共库**：`com.soft.common.api.WsInternalApi`（system → `radish-websocket` 的 `/internal/ws/**`）与 `SystemUpstreamApi`（WS → `radish-system` 的 `/internal/ws/upstream`）。路径直接写成字符串字面量（不放常量类），`@RequestParam` 显式写名（不依赖 `-parameters`），文本负载 `charset=UTF-8`（避免 `StringHttpMessageConverter` 默认 ISO-8859-1 中文乱码）。
- **装配**：`com.soft.common.http.HttpServiceClientFactory` 用 `RestClient.builder().baseUrl("http://<serviceName>/internal/ws")` + `ServiceDiscoveryInterceptor`，经 `RestClientAdapter` / `HttpServiceProxyFactory` 生成**单例代理**；`com.soft.sys.core.conf.HttpServiceConfig` 注册 `WsInternalApi`，`com.soft.websocket.config.HttpServiceConfig` 注册 `SystemUpstreamApi`。拦截器逐请求调 `LoadBalancerClient.choose()` 把占位 host 换成 Nacos 实例，实例上下线即时生效，且不再每次 clone builder。超时在 `HttpServiceClientFactory` 内直接配置（连接 3s / 读取 10s），不放常量类。
- **为何不用 `lb://` 自动装配**：Spring Cloud 2025.1 中 `BlockingLoadBalancerInterceptor` 只是接口、依赖栈内没有默认实现注册，`DeferringLoadBalancerInterceptor` 拿不到 delegate；`LoadBalancerRestClientHttpServiceGroupConfigurer` 虽存在但依赖 `@ImportHttpServices` 组机制，运行时不确定。故复用项目已验证的 `LoadBalancerClient`（`spring-cloud-starter-loadbalancer` + Nacos 三个服务都有）。
- **容错**：`RemoteWsFallback` 统一包装——WS 服务不可用时下发类只记日志、查询类返回兜底值（`false` / `Set.of()`），不拖垮登录、编辑用户、工作流主链路；`WsBusinessForwarder` 单独 catch 后直接回提示语字符串。已知取舍：通知丢失与 `kick` 静默失败无告警，如需强一致要补熔断/重试。
- **后续业务模块接入**：① 在公共库加 `@HttpExchange` 契约接口；② 调用方 `@Configuration` 里用 `HttpServiceClientFactory.create(契约.class, loadBalancerClient, 服务名, basePath)` 注册 Bean；③ 业务代码只注入接口，不接触 URL / 序列化 / 服务发现；④ 新端点路径直接写在契约注解上，返回消息、超时等一律用字符串或直接数值；常量类只放字典值/枚举值/共享键名。
- `WebClientConfig` / `WebClientProperty`（`web-client.*`）**保留**，但只服务 `com.soft.common.utils.HttpUtil` 的外部第三方调用，与模块间调用互不相干。

### Gateway & WS Architecture（cloud 分支）

`radish-gateway` 基于 **Spring Cloud Gateway Server WebFlux**（`spring-cloud-dependencies:2025.1.0` / `spring-cloud-starter-gateway-server-webflux:5.0.0` / `spring-cloud-starter-loadbalancer`），把单体的**边界层**上移；`radish-websocket` 是独立的 Servlet 应用，**唯一建立并持有 WebSocket 长连接**。业务代码一律不进这两个模块。

选型说明：Gateway 5.x 把旧的 `spring-cloud-starter-gateway` 拆成 `server-webflux` 与 `server-webmvc` 两个坐标。**网关选 webflux（经典 SCG，WebFlux + Reactor + Netty）**，代价是 classpath 不能出现 spring-webmvc，而 `radish-websocket/app` 的 `@EnableWebSocket` / `WebSocketConfigurer` 是 Servlet 栈、Servlet Filter 鉴权链也不能用。因此把 WS 建连拆成独立服务，由网关的 `WebsocketRoutingFilter` 用 `ws://` 路由代理握手；WebFlux 版原生支持 WebSocket 代理，这正是它相对 WebMVC 版的优势。

```
客户端 ──HTTP──> RateLimitGlobalFilter ──> AuthorizationGlobalFilter ──> NettyRoutingFilter ──> 下游服务(http://… / lb://…)
     ──WS /ws──> WebsocketRoutingFilter(ws://localhost:8082) ──> radish-websocket /ws
                                                                   ├─> WsHandshakeAuthenticator (SPI)
                                                                   └─> WebSocketSessionManager(radish-websocket JVM)
```

- 路由由 `spring.cloud.gateway.server.webflux.routes` 配置驱动（Gateway 5.x 新前缀），谓词用 `Path=/...`；`spring.main.web-application-type: reactive` 显式固定响应式栈。`/ws` 路由的 `uri` 是 `ws://localhost:8082`，接入服务发现后换成 `lb:ws://<service>`。
- 鉴权/限流是 `GlobalFilter`，身份头通过 `exchange.mutate().request(...)` 注入下游请求；同步 Redis 调用统一放到 `Schedulers.boundedElastic()`，避免阻塞 Netty event loop。
- `/ws/**` 在网关鉴权白名单里（握手是 HTTP 升级请求），token 由 `radish-websocket` 的握手 SPI 校验，网关不重复认证。

| 归属 | 内容 |
|---|---|
| `radish-gateway`（WebFlux） | `AuthorizationGlobalFilter` / `RateLimitGlobalFilter`、`GatewayIdentityResolver` 响应式 SPI + `RedisGatewayIdentityResolver`、`GatewayErrorWebExceptionHandler`、`GatewayResponseWriter`、`RedisConfig`、两个属性类 |
| `radish-websocket/app`（Servlet） | `WsIdentityResolver` SPI + `RedisWsIdentityResolver`、`WsHandshakeAuthenticator`、`WsPresenceService`、`LocalWebSocketMessageSender`（`WebSocketMessageSender` 本地实现）、`WsBusinessForwarder`（业务指令上行转发）、`WsInternalController`、`WsShutdownListener`、`RedisConfig`、`AsyncConfig`（虚拟线程，供心跳） |
| 刻意不搬 | Spring Security 公共内核（`common-security`，两模块均不引）、`UserDetailsService` / `UserDTO`、`LogoutAfterSuccessHandler`、`LoginLogFilter`（登录日志属 system 服务）、业务 handler（留 system，经 `WsUpstreamHandler` + `WsUpstreamController` 处理上行指令） |

- **认证链路**：`Bearer <token>` → `radish:token:<token>` 这个 **Hash** 一次读出 `username` 与 `userId` 两个 field（字段名常量在 `TokenConstant`，读写统一走 `com.soft.common.utils.TokenIdentityUtil`）→ 得到 `GatewayIdentity` / `WsIdentity`；仅升级前已登录的旧 token（该键为 String、值为 username）缺少 `userId` 时，回退到 `radish:users::<username>` 缓存原始 JSON 取 `id`（只读 JSON，不反序列化 `UserDTO`）。`TokenIdentityUtil.save` 用 `SessionCallback` 把 `putAll` + `expire` 包进同一个 MULTI/EXEC 事务（不改 `RedisTemplate` 全局事务配置），并检出 EXEC 结果里静默携带的命令异常，原子写入两个字段且与 token 同 TTL；登录/刷新写入、登出/强制下线只删这一个 key。`read` 仅在确认 WRONGTYPE 时兼容旧的 String 结构，其它 Redis 异常照常抛出。用户明细缓存由 system 的 `UsersDetailServiceImpl#loadUserByUsername`（`@Cacheable`）写入，且被 `SysUsersServiceImpl` 编辑/锁定用户的 `@CacheEvict` 清除，**绝不能作为网关/WS 鉴权的唯一身份来源**：管理员编辑自己会删掉该 key，导致 `/user/getUsers` 等请求在网关被 401 且到不了业务服务重建缓存（旧实现的历史 bug）。替换对应 SPI 实现即可改成远程校验或签名 token。
- **缓存自愈**：`RedisConfig` 的 JSON 序列化开启 default typing，`@class` 写进缓存值；类名/包名变化或旧版本进程写入会让反序列化抛 `SerializationException`（登录 500、身份头校验 401）。`CacheErrorHandlerConfig`（实现 `CachingConfigurer#errorHandler()`）只对该类读失败做「清脏 key + 视为 cache miss 回源」，其它 Redis 异常照常抛出。
- **身份传递**：`AuthorizationGlobalFilter` 鉴权通过后把 `X-User-Id` / `X-User-Name` 写入下游请求头；**白名单请求一律剥离这两个头**，客户端伪造值永远到不了下游。
- **异常响应**：`GatewayErrorWebExceptionHandler`（order -2，覆盖 Boot 默认 handler）把异常统一转成 `R` 结构；cause 链含 `ConnectException` 时返回 503 +「下游服务暂不可用，请稍后再试」，避免前端只看到 Spring 默认错误体。
- **WebSocket 安全**：网关 `AuthorizationGlobalFilter` 在白名单判断前对 `/ws/**` 做前置 token 校验（query `Authorization`），无效 token 直接 401，不会再返回 101；WS 服务 `WsHandshakeAuthenticator` 保留作纵深防御。
- **边界**：网关只做认证，不做权限判定（`@PreAuthorize` / `cps` 由 `common-security` 在各业务服务内提供）；不引 spring-security。`radish-websocket` 的 `WsPresenceService.kick` 只下发 `FORCE_OFFLINE` 并关闭本地会话，token / `USER_DEVICES` / `FINGERPRINT` 由 system 服务清理。
- **已知待办**：① 后续按业务服务拆分路由表（当前所有 system 接口统一 `/system/**` → `lb://radish-system`）；② 静态会话表升级为 Redis 连接注册表 + Pub/Sub；③ 业务指令转发目前固定指向 `radish-system`，拆多业务服务后需按 order 路由到对应服务；④ 大文件分片上传（2GB）的流式透传与超时参数需压测确认。

### Secret Key Management

- `sys_secret_key` 表存储 RSA 密钥对，由 `SecretKeyService` / `SecretKeyServiceImpl` 提供 `getPublicKey` / `getPrivateKey` / `generateKey` / `ensureLoginKeyExists` / `getSecretKeyList`。
- 快照不内置密钥数据；`LoginSecretKeyInitializer`（`ApplicationRunner`）每次启动检查是否存在可用的登录密码 RSA 密钥（`type=0`、`status=1`、`secret_type='1'`、`del_flag=0`、公私钥非空），缺失时自动生成并停用同用途其它启用密钥、清空缓存。
- `KeyTypeEnum` 区分密钥用途（当前仅 `USER_PASSWORD_KEY`），已迁至 `com.soft.common.enums`；登录/用户模块按类型取出私钥解密前端 RSA 加密的密码。
- 列表接口（`SysSecretKeyVO`）对公钥/私钥做脱敏显示。

### Security Flow

- **Auth**：无状态 JWT/UUID token，由 `AuthorizationVerifyFilter` 校验。Token 以 `RedisKeyPrefix.AUTHORIZATION_USERNAME`（`radish:token:<token>` Hash，field `username` / `userId`）存 Redis，TTL 由 `radish.token.expire-time` 控制（dev 60000s / prod 600s）；`userId` 以字符串存储避免前端 Long 精度丢失。
- **Login**：`AuthService.authenticate()` 支持 password（RSA 解密后交给 `AuthenticationManager`）与 email-captcha 两种方式；登录成功记录设备 token（`USER_DEVICES` Hash：userId → deviceType → token）、客户端指纹（`FINGERPRINT`），同类型旧会话先强制下线。
- **Password**：前端 RSA 加密传输 → 服务端用 `SecretKeyService.getPrivateKey(KeyTypeEnum.USER_PASSWORD_KEY)` 解密 → BCrypt 存储/比对。
- **权限**：`@PreAuthorize("@cps.hasPermission('sys_redis_view')")` 等，`cps` Bean 由 `common-security` 的 `CustomPermissionService` 提供，权限数据经 `PermissionProvider` SPI 由 system 的 `SystemPermissionProvider` 注入。
- **白名单 URL**：`spring.security.permit.url`（`AuthorizationIgnoreProperty`），网关侧按入口路径写 `/system/auth/**`、`/system/secretKey/getPublicKey`、`/system/message/send*Captcha`、`/error`；`/ws/**` 不在白名单，由 `AuthorizationGlobalFilter` 前置校验 query token；后端 `radish-system.yml` 仍写剥离后的原路径 `/auth/**` 等（限流放行 `/system/file/uploadChunk` 只在网关侧）。
- **并发会话**：同设备类型新登录经 `WebSocketPresenceService.kick` 踢掉旧会话（system 侧 `RemoteWebSocketPresenceService` 调 WS 服务 `/internal/ws/kick` 并清理 Redis 认证域数据）；WS 服务关闭时 `WsShutdownListener` 在最高优先级优雅关闭全部 WebSocket 会话。
- **日志栈**：各可执行模块（`radish-monolithic` / `radish-gateway` / `radish-websocket/app` / `radish-system` / `radish-business`）各自有 `src/main/resources/logback-spring.xml`，并显式引入 `spring-boot-starter-logging`（父 POM 也统一提供，版本由 Boot BOM 管理；无需 logstash/janino 等额外依赖）。日志目录由各模块 Nacos dataId 的 `radish.log.location` 下发（`logs/radish-monolithic`、`logs/radish-gateway`、`logs/radish-ws`、`logs/radish-business`），logback 的 `defaultValue` 与之对应，避免多进程共写同一文件；`logging.config: classpath:logback-spring.xml` 也放在 Nacos。**gateway / ws 的 logback 不得引用 `com.soft.sys.*` 类**（如 `QuartzAppender`，仅单体有），否则 appender 初始化失败。

### Database

- **MySQL**（master，主库）+ **PostgreSQL**（slave，仅 dev 配置）经 `dynamic-datasource` 动态数据源切换；prod 仅 master。
- **Flyway** 迁移位于 `radish-monolithic/src/main/resources/db/migration/`，当前只有单个基线快照 `V1__init_database.sql`，以线上库导出、幂等可重复执行（`CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`）：31 张业务表 DDL（含 `sys_config`、`sys_region`，`sys_menu.type` 为 `char(1)`），15 张表共 325 行种子数据；行政区、监控、日志、文件、对话、工作流运行态、`sys_announcement`、`sys_secret_key` 仅导出 DDL。后续 schema 变更追加新版本号文件即可。
- 注意：**dev 与 prod 配置里 `spring.flyway.enabled: false`**，当前不会在启动时自动执行迁移，schema 需另行同步。
- MyBatis Plus：全局 `id-type: assign_id`、`map-underscore-to-camel-case`，自动填充时间/操作人；`delFlag` 字段保留但逻辑删除已停用。

### Configuration Patterns

以下配置键**全部由 Nacos 下发**（dev/prod 各一份，见 `nacos/`），代码中只留引导配置。

- `radish.*` — `RadishProperty`：`captcha`、`graphics`、`token.expire-time`、`lock.*`（分布式锁）、`log.enable/location`、`workflow.topic/email-enable`、`upload.*`（`max-total-file-size`、`chunk-ttl-hours`、`cleanup-interval-ms`、`cleanup-initial-delay-ms`、`cleanup-legacy`）。
- `websocket.*` — 允许来源、二进制帧路由指令与上行指令白名单（`radish-websocket/app` 的 `com.soft.websocket.config.WebSocketProperty`，`binary-order` = `FILE_TRANSFER`）。是否注册 `/ws` 由「哪个模块包含内核实现」决定，不再有开关；该配置归 `radish-websocket`，不在网关。
- `spring.cloud.gateway.server.webflux.routes` — Gateway 5.x WebFlux 路由表（`id` / `uri` / `predicates` / `filters`），由 Nacos 的 `radish-gateway.yml` 下发：1 条 `Path=/system/**` → `lb://radish-system` + `filters: - StripPrefix=1`，1 条 `/ws/**` → `lb:ws://radish-websocket`。前端 axios `baseURL` 保持 `/api`，`/system` 前缀写在 `src/api/*.ts` 各请求路径上（按模块声明，避免全局 baseURL 锁死后续新模块），Vite proxy 剥离 `/api`；网关按 `/system` 路由后由 `StripPrefix=1` 剥离该段，转发到后端原有 Controller 路径（`/auth/**`、`/user/**` 等，**后端不改**）。网关白名单/限流按入口路径 `/system/...` 配置，后端 `radish-system.yml` 只保留认证白名单原路径 `/auth/**` 等，限流已全部上移到网关。
- `spring.security.permit.url` — 鉴权白名单（`AuthorizationIgnoreProperty`，网关与业务服务同一前缀，但三处仍在消费：网关 `AuthorizationGlobalFilter`、公共内核 `SecurityAutoConfiguration` 的 `permitAll()` 与 `Knife4jConfig` 的文档鉴权标记，**不是遗留配置，不可删**；网关侧路径带 `/system` 前缀、业务服务侧为剥离后的原路径，system 白名单已移除单体遗留的 `/ws/**`）。后续每个引入 `common-security` 的业务模块都要在自己的 Nacos dataId 里配本项。
- `/ws/**` 握手鉴权：网关 `AuthorizationGlobalFilter` 在白名单判断前拦截 WS 路径，从 query 取 `Authorization` 复用 `GatewayIdentityResolver` 前置校验，失败直接 401（避免 `WebsocketRoutingFilter` 先回 101 再由 WS 服务断开）；网关白名单也已移除 `/ws/**`。`radish-websocket` 的 `WsHandshakeAuthenticator` 保留作纵深防御。
- `rate-limit.*` — 限流开关/窗口/白名单路径（仅网关 `radish-gateway.yml` 的 `RateLimitProperty`；system 侧限流已移除，避免与网关共用同一 Redis key 重复计数）。
- `minio.*` — 地址、密钥、默认桶、签名过期（`MinioProperty`）。
- `web-client.*` — WebClient 超时与连接池（`WebClientProperty`）。改造后 `WebClientConfig` 只服务 `HttpUtil` 的外部第三方 HTTP 调用（高德天气等），**不再承担模块间调用**；服务间调用走声明式契约，超时在 `HttpServiceClientFactory` 内直接配置。
- `spring.ai.*` — DeepSeek API key / base-url / model，及 `max-context-num`、`summary-enabled`、`summary-trigger-count`、`summary-batch-size`、`summary-max-chars`。
- `geo.gao-de.api-key`、`tmp.path`、`management.*`（Actuator/metrics 直方图桶配置）。
- `logging.config`（`classpath:logback-spring.xml`）与 `radish.log.location`：每个启动模块一份，由对应 dataId 下发，见「模块约束」的日志栈条目；`logging.level.*` 覆盖 logback `<root>` 级别。
- `.env` 文件位于项目根目录，由 `spring.config.import: optional:file:.env[.properties]` 加载（可选），为 Nacos 配置里的 `${...}` 占位符提供敏感值。
- `spring.cloud.nacos.discovery.*` — 服务注册引导参数，与 config 引导参数同写在 profile 文件；`group` 不设置（默认 `DEFAULT_GROUP`）、`service` 不设置（默认取应用名）、`port` 不设置（默认取 `server.port`）。服务列表在控制台「服务管理 → 服务列表」切到对应命名空间、`DEFAULT_GROUP` 分组查看。
- **Nacos 配置中心**：`nacos/dev/` 与 `nacos/prod/` 分别对应命名空间名称 `radish-dev`（ID `e6515e90-9528-47fc-94ae-5751463f8b5a`）/ `radish-prod`（待创建），group 统一 `RADISH_GROUP`，配置格式 YAML。每个环境 5 个 dataId：`radish-common.yml`（共享 Redis、`spring.threads.virtual.enabled=true`、通用 `springdoc.*` / `knife4j.*`、MyBatis-Plus 通用项 `mapper-locations`/`configuration`/`global-config.db-config.id-type`，三模块首个 import；仅引入 mybatis-plus starter 的模块生效）、`radish-gateway.yml`（端口/路由/白名单/限流/management/日志）、`radish-websocket.yml`（端口/tomcat/websocket 内核/management/日志）、`radish-system.yml`（端口/tomcat/调度/AI/邮箱/数据源/`mybatis-plus.type-aliases-package`（写死 `com.soft.sys.*`，仅 system 专属）/`springdoc.group-configs` 专属分组/web-client/minio/geo/文档/`radish.*`/`management.*`/日志等）、`radish-business.yml`（端口/`logging.config`/`radish.log.location`/`spring.security.permit.url` 白名单/`geo.gao-de.api-key` 等；prod 环境 dataId 后缀为 `.yaml`）。各模块 `application-{profile}.yml` 用 `optional:nacos:<dataId>?group=RADISH_GROUP&refreshEnabled=true` 导入（引导参数也写在同一文件，不用占位符），共享配置在前、本服务配置在后（越靠后优先级越高）；`application.yml` 只留引导配置（应用名 / profile / `.env` import / `web-application-type`），其余全部由上述 4 个 dataId 下发。网关下游 URI 用 `lb://radish-system`（`StripPrefix=1`）/ `lb:ws://radish-websocket` 走服务发现。
- Dev vs. Prod 差异（现由 Nacos namespace 隔离）：数据库（prod 无 slave）、Redis DB 索引（15 vs 14，由 `radish-common.yml` 统一，避免网关/ws 与 system 库号漂移）、Knife4j/SpringDoc 开关（prod 关闭）、临时路径、日志级别、WebSocket 允许来源（`*` vs `imba-radish.top`）、token 过期时间（60000s vs 600s）、限流阈值（50 vs 20）。

## Docker Deployment

```bash
# 先在 imba-radish 根目录构建 fat jar
mvn clean package
# Dockerfile 位于 imba-radish/，以 imba-radish 为构建上下文
docker build -t imba-radish .
```

- Dockerfile 基于 `eclipse-temurin:21-jre-jammy`，直接 COPY `radish-monolithic/src/main/resources/application.yml` 与 `application-prod.yml` 到 `/app/config/`，COPY fat jar 到 `/app/app.jar`；JVM 参数为 G1GC、堆 256m、Metaspace 256m 等；ENTRYPOINT 固定 `--spring.profiles.active=prod`；暴露 8081。
- `script/start.sh <jar 路径>` 管理优雅重启：按 jar 名查找进程、`kill -15` 等待最多 30 秒、超时 `kill -9`、后台启动并把 PID 写入 `app.pid`（固定 prod profile）。
