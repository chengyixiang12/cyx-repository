# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 仓库总览

仓库根目录并列存放两个子项目：

- `imba-radish/` — 后端：Java 21 / Spring Boot 4.0.7 / Maven 多模块微服务（当前 `cloud` 分支）
- `imba-radish-ui/` — 前端：Vue 3 + Vite + TypeScript + Element Plus

⚠️ 根目录 `README.md` 仍是单体时代的过时描述（`radish-monolithic`、端口 8081、warm-flow 工作流、`/warm-flow*` 代理等），**不要据此操作**：后端已拆分为四服务（网关 8080），工作流是自研引擎（无 warm-flow），前端 Vite 代理指向网关 `127.0.0.1:8080`。

## 常用命令

### 后端（在 `imba-radish/` 下执行）

```bash
mvn clean package                                   # 全量构建（父 POM 默认 skipTests=true）
mvn -pl radish-gateway -am clean package            # 单服务构建（-am 带上依赖模块）
mvn -pl radish-websocket/websocket -am clean package
mvn -pl radish-system/system -am clean package
mvn -pl radish-business/business -am clean package

# 运行四个可执行服务（默认 dev profile；先启动 Nacos 3.x 并发布对应 namespace 的 dataId）
java -jar radish-gateway/target/radish-gateway-1.0-SNAPSHOT.jar          # 网关 8080（WebFlux/Netty）
java -jar radish-websocket/websocket/target/websocket-1.0-SNAPSHOT.jar   # WS 服务 8082（Tomcat）
java -jar radish-system/system/target/system-1.0-SNAPSHOT.jar            # 端口由 Nacos 下发
java -jar radish-business/business/target/business-1.0-SNAPSHOT.jar      # 8083

# 跑单个测试（父 POM 默认 skipTests=true，需显式覆盖）
mvn test -Dtest=SelfEngineLogicTest -DfailIfNoTests=false -DskipTests=false

# 本地无 Nacos Server 时应急启动（业务配置全无，端口/数据源/路由需自行补参数）
java -jar radish-gateway/target/radish-gateway-1.0-SNAPSHOT.jar --spring.cloud.nacos.config.enabled=false
```

现有测试：`radish-system/system/src/test/java/com/test/AESTest.java`、`radish-workflow/src/test/java/com/soft/workflow/engine/SelfEngineLogicTest.java`（自研工作流引擎逻辑测试）；`radish-common/common-redis/src/test/java/com/soft/common/config/RedisAutoConfigurationTest.java`；`radish-common/common-core/src/test/java/com/soft/common/utils/CommonUtilTest.java`。

### 前端（在 `imba-radish-ui/` 下执行）

```bash
npm run dev        # Vite 开发服务器，端口 5147，监听 0.0.0.0
npm run build      # 生产构建
npm run typecheck  # vue-tsc --noEmit（提交前必跑）
npm run lint       # stylelint + eslint（提交前必跑）
npm run lint:style # stylelint "src/**/*.{vue,css}"
npm run lint:js    # eslint src
npm run lint:fix   # 自动修复 stylelint 与 eslint
npm run format     # prettier 格式化 src/**/*.{ts,vue,css}
```

### 环境前置

- Java 21、Maven 3.6.3+、Node.js
- Nacos Server **3.x**（8848 HTTP + 9848 gRPC；nacos-client 3.1.1 要求 3.x Server）。`namespace` 必须是**命名空间 ID 而不是名称**（dev 命名空间名称 `radish-dev`，ID `e6515e90-9528-47fc-94ae-5751463f8b5a`；`radish-prod` 创建时显式填 ID `radish-prod`）。Nacos 地址/账号/命名空间**写死**在各模块 `application-dev.yml` / `application-prod.yml`（dev 为 `192.168.226.130:8848` + `nacos/nacos`；prod 为 `127.0.0.1:8848` 占位，上线前必须改成实际值，生产凭据建议用 `SPRING_CLOUD_NACOS_CONFIG_USERNAME` / `SPRING_CLOUD_NACOS_CONFIG_PASSWORD` 环境变量覆盖）
- 外部依赖：MySQL（master）、PostgreSQL（dev slave；prod 仅 master）、Redis（dev DB 15 / prod DB 14，由共享配置 `radish-common.yml` 统一，**四个服务必须指向同一实例与 DB**）、MinIO、DeepSeek API、SMTP（QQ 邮箱）、高德地图 API
- 敏感值由**进程环境变量**为 Nacos 配置中的 `${...}` 占位符提供（各模块已不再 import `.env`，根目录 `.env` 仅作本地清单参考）。变量清单：
  `EMAIL_USERNAME`、`EMAIL_PASSWORD`、`DATASOURCE_URL/USERNAME/PASSWORD_MYSQL_MASTER`、`DATASOURCE_URL/USERNAME/PASSWORD_MYSQL_SLAVE`、`REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`、`MINIO_URL`、`MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY`、`MINIO_DEFAULT_BUCKET`、`DEEPSEEK_API_KEY`、`DEEPSEEK_BASE_URL`、`DEEPSEEK_MODEL`、`GAO_DE_API_KEY`

---

# 后端

## 模块与分层

顶层 6 个模块（`radish-common` 聚合下已按依赖谱系拆分，包名统一 `com.soft.common.*` 不变）：

| Module | Type | Port | Purpose |
|---|---|---|---|
| `radish-common`（目录 `radish-common`，坐标 `com.soft:radish-common`） | 聚合父 | — | 公共库聚合 POM：`common-core`、`common-web`、`common-http`、`common-redis`、`common-monitor`、`common-security`、`common-aspect`、`common-mybatis` |
| `common-core`（`radish-common/common-core`，坐标 `com.soft:common-core`） | 库 | — | 纯通用工具库：`R` 统一响应、异常、常量、枚举（含 `LogLevelEnum`）、注解、纯工具（AESUtil / RSAUtil / CommonUtil / FileNameUtil / TreeCascadeUtil）、`MenuTree`、`LogDTO`。除 optional 注解类与 `slf4j-api` 外几乎零第三方依赖，是所有 `common-*` 与 `*-api` 的依赖原点 |
| `common-web`（`radish-common/common-web`，坐标 `com.soft:common-web`） | 库 | — | Web 公共组件：`GlobalExceptionHandler`、`ResponseUtil`（唯一硬依赖 `fastjson2`）、`HttpUtil`、`WebClientConfig` / `WebClientProperty`、`JacksonConfig`（全局时间/空值/浮点序列化）、`MinioConfig` / `MinioProperty` / `MinioUtil`（`@ConditionalOnClass(MinioClient)` + `minio.url` 守卫）、`RadishLogProperty` / `RadishLockProperty`、`Knife4jConfig`（Knife4j/SpringDoc 接口文档公共配置，自动装配，需 springdoc + `AuthorizationIgnoreProperty`）、`AuthorizationIgnoreProperty`（`spring.security.permit.url`）；框架依赖全部 optional，扫描 `com.soft.common` 的 Servlet 应用自动装载 |
| `common-http`（`radish-common/common-http`，坐标 `com.soft:common-http`） | 库 | — | 服务间声明式 HTTP 调用装配：`HttpServiceClientFactory`、`ServiceDiscoveryInterceptor`（optional 依赖 spring-web / spring-cloud-commons） |
| `common-redis`（`radish-common/common-redis`，坐标 `com.soft:common-redis`） | 库 | — | Redis 公共组件：`RedisAutoConfiguration`（随本模块 jar 的 `META-INF/spring/AutoConfiguration.imports` 自动装配）、`TokenIdentityUtil`、`CacheErrorHandlerConfig`（缓存反序列化失败自愈） |
| `common-monitor`（`radish-common/common-monitor`，坐标 `com.soft:common-monitor`） | 库 | — | 监控采集/上报公共件：`MetricSampler`、`MetricSampleData`、`MetricReportProperties`、`MonitorReportApi`（`POST /actuator/collect` 声明式契约）、`InstanceIdUtil` |
| `common-security`（`radish-common/common-security`，坐标 `com.soft:common-security`） | 库 | — | Spring Security 公共内核：自动装配的无状态过滤器链、网关身份头认证、方法级权限、统一认证/授权异常响应、SPI 契约、`AsyncConfig`（`@Async` 虚拟线程 + SecurityContext 传递）。包名 `com.soft.security.*` |
| `common-aspect`（`radish-common/common-aspect`，坐标 `com.soft:common-aspect`） | 库 | — | 公共切面：`SysLogAspect`（`@SysLog` 审计日志，发布 `LogDTO` 事件）、`SysLockAspect`（`@SysLock` Redis 分布式锁）、`AccessControlAspect`（`@AccessControl` 接口访问控制），由 `AspectAutoConfiguration` 按需自动装配（AspectJ 存在才激活；锁/限流切面额外要求 `RedisTemplate` Bean） |
| `common-mybatis`（`radish-common/common-mybatis`，坐标 `com.soft:common-mybatis`） | 库 | — | MyBatis-Plus 公共组件：`BaseEntity`（统一实体基类）、`CommonMetaObjectHandler`（审计字段自动填充，按 `SecurityUser` 取操作人）、`CommonMybatisAutoConfiguration`（分页拦截器 `MybatisPlusInterceptor` + 自动填充 Handler + `MybatisPlusPropertiesCustomizer` 将 `classpath:/mapper/**/*.xml` 替换为 `classpath*:/mapper/**/*.xml` 实现跨 jar Mapper XML 加载） |
| `radish-gateway`（坐标 `com.soft:radish-gateway`） | 可执行 | 8080 | 微服务网关（Spring Cloud Gateway Server WebFlux）：路由转发、统一 token 鉴权、入口限流、WebSocket 握手代理、指标上报 |
| `radish-websocket`（聚合父；`websocket-api` 契约库 + `websocket` 可执行服务，坐标 `com.soft:websocket`） | 可执行 | 8082 | WebSocket 连接服务：唯一建立并持有长连接（Servlet/Tomcat），握手鉴权、心跳、会话表、上行指令转发、指标上报。包名 `com.soft.websocket.*`，主类 `com.soft.WebSocketApplication` |
| `radish-system`（聚合父；`system-api` 纯契约库 + `system` 可执行服务，坐标 `com.soft:system`） | 可执行 | Nacos 下发 | 系统业务核心服务，主类 `com.soft.SystemApplication` |
| `radish-business`（聚合父；`business-api` 纯契约库 + `business` 可执行服务，坐标 `com.soft:business`） | 可执行 | 8083 | 业务扩展服务（`com.soft.module.*`：高德天气 `ThirdInterface`、`TestController`、指标上报配置），主类 `com.soft.BusinessApplication` |
| `radish-workflow`（坐标 `com.soft:radish-workflow`） | 业务库 | — | 工作流模块（自研流程引擎、流程目录/定义、办理、通知、工作流 DSL 与枚举）。包名 `com.soft.workflow.*`，由 `radish-system/system` 依赖并在同进程装配（`SystemApplication` 扫描 `com.soft.workflow`）；与 system 用户/组织/邮件解耦：`com.soft.workflow.spi.WorkflowUserProvider` / `WorkflowEmailSender` 由 system 的 `com.soft.sys.workflow.provider.*` 实现 |

构建顺序：`radish-common`（父）→ `common-core` → `common-web` / `common-http` / `common-redis` / `common-monitor` → `common-security` → `common-aspect` → `websocket-api` / `system-api` → `radish-workflow` → `websocket`、`system`、`radish-gateway`、`business`。

### 模块约束（改动时务必遵守）

- **常量使用边界**：只有字典值、枚举值、共享键名（请求头 / session attributes / 配置键 / Redis Hash field 等）放常量类或枚举类；URL、服务名、接口路径、超时数值、返回给前端的消息文案一律直接写字符串/字面量，**不进常量类**。
- **库模块**（`common-core`、`common-web`、`common-http`、`common-redis`、`common-monitor`、`common-security`、`common-aspect`、`common-mybatis`、`websocket-api`、`system-api`、`business-api`、`radish-workflow`）**绝不**声明 `spring-boot-maven-plugin`，不带任何 `application.yml` / `logback-spring.xml`（避免污染使用方 classpath）。`common-*` 的 `<parent>` 为 `radish-common`；`websocket-api` / `websocket` 的 `<parent>` 为 `radish-websocket`；`system-api` / `system` 的 `<parent>` 为 `radish-system`；`business-api` / `business` 的 `<parent>` 为 `radish-business`。
- **依赖 optional 规则**：**所有库模块**的框架依赖一律 `<optional>true</optional>`（servlet-api 另加 `provided`），由使用方通过 Spring Boot starter 提供：
  - `common-core`：仅 optional `swagger-annotations-jakarta`（`R` 的 `@Schema`）、`jakarta.validation-api`（注解 / `CommonUtil`）、`jakarta.servlet-api`（provided，`CommonUtil#getIp`）
  - `common-web`：`common-core` + 唯一硬依赖 `fastjson2`（`ResponseUtil`）；其余（spring-context / spring-boot / spring-boot-autoconfigure / spring-boot-jackson / spring-tx / spring-webmvc / spring-webflux / reactor-netty-http / hutool-core / hutool-cache / minio / knife4j-openapi3-jakarta-spring-boot-starter / servlet-api / validation-api / jackson-databind）全部 optional
  - `common-http`：optional spring-web / spring-cloud-commons
  - `common-redis`：optional spring-context / spring-boot-autoconfigure / spring-boot-data-redis / spring-boot-health / spring-data-redis / jackson-databind（Jackson 3）
  - `common-monitor`：optional micrometer-core / spring-boot / spring-core / spring-web
  - `common-security`：硬依赖 `spring-boot-starter-security`（核心能力，使用方无需重复声明）；servlet-api 为 provided + optional。**唯一把 spring-security 传给使用方的库**；网关与 WS 服务**不引**本模块
  - `common-aspect`：`common-core` + `common-web` + `common-security` + 硬依赖 `UserAgentUtils`；optional spring-boot-autoconfigure / aspectjweaver / spring-data-redis / spring-web，servlet-api 为 provided + optional
  - `common-mybatis`：`common-core` + `common-security`（`SecurityUser` / `SecurityUtil`）；optional mybatis-plus-spring-boot4-starter / mybatis-plus-jsqlparser / spring-boot-autoconfigure / spring-context
  - `radish-workflow`（业务库）：`system-api`（`PageVO` / `PageDTO`）+ `websocket-api` + `common-core` + `common-security` + `common-mybatis`（`BaseEntity`）+ 硬依赖 `fastjson2` / `commons-lang3`；optional mybatis-plus-spring-boot4-starter / spring-web / spring-context / spring-tx / spring-boot / spring-boot-autoconfigure / jakarta.validation-api / swagger-annotations-jakarta（由 system 运行时提供）
  - 根 `imba-radish/pom.xml` 只为所有模块统一提供 `lombok`（**optional**，不传递给使用方）、`slf4j-api` 与 `spring-boot-starter-test`（test）；日志后端由四个可执行模块各自的 `spring-boot-starter-logging` 提供（库模块不再传递 logback）
- **依赖方向单向**：`websocket-api` / `system-api` / `business-api` 只依赖 `common-core`；`common-security` 依赖 `common-core` + `common-web`；`common-aspect` 依赖 `common-core` + `common-web` + `common-security`；`common-mybatis` 依赖 `common-core` + `common-security`；`common-web` / `common-http` / `common-redis` / `common-monitor` 只依赖 `common-core` 或不依赖内部模块；**绝不**依赖 `com.soft.sys.*` / `com.soft.module.*`。业务模块依赖契约库并实现其 SPI，由 Spring 容器运行期回调（依赖倒置）。
  - `gateway` → `common-core` + `common-http` + `common-redis` + `common-monitor`（不引 `common-web`，不扫 `com.soft.common`）
  - `websocket` → `websocket-api` + `common-core` + `common-http` + `common-redis` + `common-monitor`
  - `system` → `system-api` + `radish-workflow` + `websocket-api` + 全部五个 `common-*` + `common-security` + `common-aspect` + `common-mybatis`（已有 spring-boot-starter-aspectj）
  - `business` → `business-api` + `common-core` + `common-web` + `common-http` + `common-monitor` + `common-security` + `common-aspect` + `spring-boot-starter-aspectj` + `knife4j-openapi3-jakarta-spring-boot-starter`（无 Redis starter，**不引 `common-redis`**，`@SysLock`/`@AccessControl` 切面自动跳过；Knife4j 文档已启用）
- **组件装配**：`common-web` 的 `@Component` / `@Configuration` 靠包扫描生效（`com.soft.common` 包跨多个 jar，扫描 `com.soft.common` 时全部生效）；**自动装配例外**（通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 装配）：`common-redis` 的 `RedisAutoConfiguration`（`com.soft.common.config`）、`common-security` 的 `SecurityAutoConfiguration` 与 `AsyncConfig`（`com.soft.security.config`）、`common-aspect` 的 `AspectAutoConfiguration`（`com.soft.common.aspect`）、`common-mybatis` 的 `CommonMybatisAutoConfiguration`（`com.soft.common.mybatis`）、`common-web` 的 `Knife4jConfig`（`com.soft.common.config`，`@ConditionalOnClass(GlobalOpenApiCustomizer)` + `@ConditionalOnBean(AuthorizationIgnoreProperty)`，引入 knife4j starter 的服务自动生效）——网关与 WS 不扫 `com.soft.common`，仍能拿到统一序列化的 `RedisTemplate` 与 `RedisCacheManager`（仅 classpath 有 redis starter 时生效，Bean 均 `@ConditionalOnMissingBean`）；业务模块加 `common-security` 依赖即获得安全内核，主类无需把 `com.soft.security` 加进 `scanBasePackages`。`common-web` 中依赖外部 SDK 的组件带条件守卫：`JacksonConfig` 需 `spring-boot-jackson`，`MinioConfig` / `MinioUtil` 需 classpath 有 MinIO SDK 且配置 `minio.url`（business 扫描 `com.soft.common` 时自动跳过），`Knife4jConfig` 需 springdoc（引入 knife4j starter）且存在 `AuthorizationIgnoreProperty` Bean。
  - `SystemApplication` 扫 `com.soft.sys` + `com.soft.workflow` + `com.soft.module` + `com.soft.common`（**不扫 `com.soft.websocket`**），并声明 `@MapperScan({"com.soft.module.mapper", "com.soft.sys.mapper", "com.soft.workflow.mapper"})`；Mapper XML（system 的 `mapper/sys/*.xml` 与 radish-workflow 的 `mapper/workflow/*.xml`）由 `common-mybatis` 的 `CommonMybatisAutoConfiguration` 统一以 `classpath*:/mapper/**/*.xml` 跨 jar 加载（覆盖 Nacos 的 `classpath:/mapper/**/*.xml`），工作流 XML 内使用全限定类型名，不依赖 Nacos 的 type-aliases-package
  - `GatewayApplication` 扫 `com.soft.gateway`；`WebSocketApplication` 扫 `com.soft.websocket`
  - `BusinessApplication` 扫 `com.soft.module` + `com.soft.common`（后者用于 `common-web` 的 `HttpUtil` / `WebClientConfig` / `GlobalExceptionHandler`）
- `com.soft.common.handle.GlobalExceptionHandler` **不得引用任何 Spring Security 异常类型**；认证/授权异常在 `common-security` 的 `com.soft.security.handle.SecurityExceptionHandler`（由自动配置注册）。
- `com.soft.common.utils.HttpUtil` 是 `@Component` 且构造器注入 `WebClient`：网关与 ws 服务都不扫 `com.soft.common`，避免产生多余 Bean；`R` / 常量 / 枚举按类直接引用即可。`ResponseUtil` 依赖 Servlet 的 `HttpServletResponse`，**WebFlux 网关不可用**，改用 `GatewayResponseWriter`。
- **网关技术栈约束**：`radish-gateway` 基于 **Spring Cloud Gateway Server WebFlux**（`spring-cloud-starter-gateway-server-webflux:5.0.0`，WebFlux + Reactor + Netty），**classpath 不得出现 spring-webmvc、不引 spring-boot-starter-security、不依赖 websocket-api**：Servlet 栈的 `@EnableWebSocket` 内核无法在 Netty 上运行。WebSocket 长连接独立拆到 `radish-websocket/websocket`（Servlet/Tomcat），网关只用 `ws://`（`lb:ws://radish-websocket`）路由代理握手。网关只做认证，权限判定留在业务服务。依赖方向：`radish-gateway → common`；`websocket → websocket-api → common`（两者互不依赖）。
- **配置中心（cloud 分支）**：四个可执行模块均引入 `spring-cloud-starter-alibaba-nacos-config`，业务配置全部发布在 Nacos（namespace 隔离环境，group `RADISH_GROUP`，每个环境 5 个 dataId：`radish-common`、`radish-gateway`、`radish-system`、`radish-business`、`radish-websocket`）。仓库 `imba-radish/nacos/` 只保留 `radish-business` 的配置副本（`nacos/dev/radish-business.yml`、`nacos/prod/radish-business.yaml`）。2025.1.x 起**不再支持 `bootstrap.yml`**，只能 `spring.config.import`。Nacos 引导参数（`server-addr` / `namespace` / `username` / `password` / `group` / `enabled`）**写死在各模块 `application-dev.yml` / `application-prod.yml`，不用占位符**，且 `spring.config.import` 的 nacos 条目必须与它们放在同一 profile 文件；`application.yml` 只留引导配置：`spring.application.name`、`spring.profiles.active`（`${SPRING_PROFILES_ACTIVE:dev}`）、`spring.main.web-application-type`（容器栈硬约束）、**本地直配的 `management.metrics.distribution.percentiles-histogram.http.server.requests: true`**（P95 依赖该直方图桶，放本地避免配置中心漂移导致趋势恒为 0）与 system 的 `radish.monitor.report.enabled: false`（system 本地采集落库、不走公共上报客户端）；其余 `server.*`、`spring.ai.*`、`spring.mail.*`、`mybatis-plus.*`、`springdoc.*`、`knife4j.*`、`web-client.*`、`minio.*`、`geo.*`、路由/限流/日志/`management.*` 全部放在 Nacos。⚠️ import 保留 `optional:` 前缀是为了让应急开关可用（去掉后 `--spring.cloud.nacos.config.enabled=false` 会报 `Unable to load config data` 而失效），代价是 Nacos 可达但 dataId 缺失时会静默跳过、配置退回默认值，上线前必须确认 namespace 下 5 个 dataId 齐全。profile 文件**只放引导参数，禁止放业务配置**（profile-specific 优先级高于 import 导入的配置中心内容，写业务配置会覆盖 Nacos）。应急可用 `--spring.cloud.nacos.config.enabled=false` 覆盖写死值跳过配置中心。
- **服务注册与发现（cloud 分支）**：四个可执行模块均引入 `spring-cloud-starter-alibaba-nacos-discovery`（2025.1.0.0，nacos-client 3.1.1），服务名取 `spring.application.name`（`radish-gateway` / `radish-system` / `radish-websocket` / `radish-business`）。`spring.cloud.nacos.discovery.*` 引导参数（`enabled` / `server-addr` / `username` / `password` / `namespace`，dev 另写死 `ip: 192.168.10.19`）与 config 引导参数一起写死在 `application-{profile}.yml`。**注册分组保持默认 `DEFAULT_GROUP`**（配置中心的 `RADISH_GROUP` 是另一套概念，设成 `RADISH_GROUP` 会导致控制台默认分组看不到服务）。临时实例，心跳 5s / 超时 15s；网关路由用 `lb://radish-system` / `lb:ws://radish-websocket`；服务间声明式调用由 `ServiceDiscoveryInterceptor` 逐请求解析实例。

## 架构要点

**技术栈**：Spring Boot 4.0.7 / Java 21（虚拟线程）/ MyBatis Plus 3.5.16 / dynamic-datasource 4.3.1 / Spring Security / WebSocket / Redis / MinIO / Flyway / Spring AI 2.0.0 (DeepSeek) / Quartz / EasyExcel + POI / Knife4j / Hutool + Fastjson2 + OkHttp。

**事件驱动（`com.soft.sys.event`）**：通知用 Spring `ApplicationEvent`，**不使用 RabbitMQ**：
- `EmailPublisher` → `MessageEventListener.sendCaptcha`（`@Async @EventListener`）发信（主题优先取事件 subject，否则 `radish.captcha.topic`）
- `SysLogPublisher` → `MessageEventListener.saveSysLog` 异步落库（`LoginLogFilter` 通过它写日志；`SysLogAspect` 在 `common-aspect` 中直接发布 `LogDTO` 事件，同一监听器消费）
- `WorkflowEventPublisher` → `WorkflowEventListener`（`com.soft.workflow.event`）向接收人所有在线设备推送 `WORKFLOW_NOTIFY` WS 消息，并按 `WorkflowProperty`（`radish.workflow.email-enable`）决定是否发邮件（用户邮箱经 `WorkflowUserProvider`、邮件经 `WorkflowEmailSender` SPI 获取/发送）

**AI 对话（WebSocket `AI` 指令）**：
- `ChatHandler` 用 Spring AI `ChatClient`（DeepSeek）流式回答；问答落 `sys_dialogue_details`，流式 token 按 60ms 攒批推送，`retry(10)`，完成冲刷并落库
- Function Calling：原 `tools(thirdInterface)` 已随业务模块拆分移除，`AIHandler` 不再注册外部工具（高德天气 `@Tool` 类在 `radish-business`）
- 上下文管理（`DialogueContextServiceImpl`）：保留最近 `spring.ai.max-context-num`（默认 7）轮原文；更早历史被挤出窗口后异步压缩，摘要写 `sys_dialogue.context_summary`，下次请求注入 system prompt 并以不可信背景内容包裹；同会话 `ReentrantLock` 串行化压缩

**Workflow engine（自研，无外部流程引擎依赖、无 `flow_*` 表）**：`wf_process` 是业务流程目录与流程元数据唯一来源（下拉读 `/workflow/process/getOptions`）：
- 全部代码在 `radish-workflow` 模块（包 `com.soft.workflow.*`，system 依赖并扫描 `com.soft.workflow`）：DSL 与契约在 `com.soft.workflow.dsl`（`ProcessEngineGateway`、`dsl.model`：`FlowDefinition` / `FlowNode` / `FlowEdge` / `FlowListenerDef`、`dsl.listener`：`FlowEventContext` / `FlowEventType` / `FlowListener`）；枚举在 `com.soft.workflow.enums`（`WorkflowInstanceStatusEnum` / `WorkflowRecordActionEnum` / `WorkflowTaskActionEnum` / `WorkflowTaskStatusEnum`）；引擎在 `com.soft.workflow.engine`（`WorkflowEngine`、`engine.self`：`SelfWorkflowEngine` / `SelfProcessEngineGateway` / `AssigneeResolver` / `OrgResolver` / `FlowExpressionEvaluator`、`engine.listener.FlowEventListenerInvoker`）；控制器/服务/实体/Mapper/事件/模型分别在 `com.soft.workflow.{controller,service,entity,mapper,event,model}`；用户/组织/邮件通过 `com.soft.workflow.spi.WorkflowUserProvider` / `WorkflowEmailSender` 由 system 的 `com.soft.sys.workflow.provider.SystemWorkflowUserProvider` / `SystemWorkflowEmailSender` 实现；工作流实体继承 `common-mybatis` 的 `com.soft.common.mybatis.BaseEntity`（与 system 实体统一）
- 定义存 `wf_flow_definition`（每版本一条整份 DSL JSON；`publish_status` 0 草稿 / 1 已发布 / 9 失效；发布新版本把同编码旧版本置 9），运行时游标 + 变量存 `wf_engine_runtime`，默认模板 `radish-workflow/src/main/resources/flow/default.json`
- 节点类型 start / approval / condition / countersign / orSign / parallel / end。`parallel` 入度 > 1 是汇聚点：到达记录累计在运行时变量 `__joinArrivals`，凑齐所有入边才继续下游，否则 `Resolution.waiting()`
- 多人办理：`approval` 强制单人（发布校验禁止 role:/多用户）；`countersign` 会签按 `approveRatio` 达比例推进；`orSign` 任一人通过即推进并作废同节点其余待办（驳回均为人驳回即退回）。同批派发任务共享 `arrive_time` 作为轮次分组标识
- 条件边由安全极简表达式求值器 `FlowExpressionEvaluator` 计算（仅「变量 比较符 字面量」+ `&&`/`||`，**绝不用脚本引擎**）；空表达式视为 true
- 办理人由节点 `config.assignee` 解析（`AssigneeResolver`）：`user:{id}`、`role:{code}`、`deptLeader`（发起人部门负责人）、`initiator`（发起人本人）；发起方不指定审批人，发布时强制校验任务节点均已配置办理人
- 驳回回退到 `targetNodeKey`（未指定则退回已走路径中最近的任务节点），截断已走路径、清空并行到达登记并作废兄弟分支待办；无可回退节点才终止实例。转办只换办理人不推进节点
- 可发起条件：`wf_process.status = 1` 且存在已发布且生效的定义。`process_key` = `flow_code`，存在实例后不可变。业务表 `wf_instance` / `wf_task` / `wf_record` 仍是事实来源

**Workflow listeners**：`com.soft.workflow.engine.listener` 是「流程到达节点 X / 条件命中边 Y 时调用某个 Bean 方法」的扩展点（业务模块实现监听器需依赖 `radish-workflow` 的 `com.soft.workflow.dsl.listener.FlowListener`）：
- `FlowEventListenerInvoker` 按 Bean 名从 Spring 容器取 Bean，调用 `onEvent(FlowEventContext)`（实现 `FlowListener` 时）或指定方法（优先 `method(FlowEventContext)`，其次无参 `method()`）
- 三种事件：`node_enter` / `node_leave` / `edge_taken`；配置在 DSL 的 `FlowNode.listeners` / `FlowEdge.listeners`；`event` 省略时按挂载位置取固定默认值（节点 `node_enter`，连线 `edge_taken`）
- 监听器在任务事务内同步执行；`ignoreError` 默认 `true`（记 ERROR 日志继续），置 `false` 才随事务回滚；`publish` 校验引用的 Bean/方法/事件是否可用；已注册 `FlowListener` Bean 经 `GET /workflow/process/listenerOptions` 暴露给设计器

**监控模块（多服务统一汇聚）**：
- **公共件（`common-monitor`，包 `com.soft.common.monitor`）**：`MetricSampler` 每拍从本地 Micrometer 采样——对累积值（`http.server.requests`、`jvm.gc.pause`）做相邻两拍差分得 QPS / 5xx 占比 / GC 停顿，利用直方图桶差分计算 P95（依赖 `percentiles-histogram.http.server.requests: true`，四个模块本地 `application.yml` 写死）；生成 `MetricSampleData`（含 `serviceName` / `instanceId`）。`InstanceIdUtil` 生成 `ip:port`。`MonitorReportApi` 是 `POST /actuator/collect` 的 `@HttpExchange` 声明式契约（`HttpServiceClientFactory` + `LoadBalancerClient` 生成代理，按服务名 `radish-system` 走 Nacos）。`MetricReportProperties` 绑定 `radish.monitor.report.*`：`enabled`（默认 true）、`interval-ms`（30000）、`initial-delay-ms`（10000）、`system-service-name`（`radish-system`）、`token`（上报令牌，空则不校验）。常量在 `com.soft.common.constants.MonitorConstant`（`SYSTEM_SERVICE_NAME` / `COLLECT_PATH` / `REPORT_TOKEN_HEADER` = `X-Monitor-Report-Token` / `SAMPLING_INTERVAL_MS` / `DEFAULT_INSTANCE_ID` / `OBSERVATION_SETUP_BEAN_NAME`）。`MonitorObservationAutoConfiguration` 经 `AutoConfiguration.imports` 在 Boot 4 Servlet 应用中补偿装配 `ObservationRegistry` 的 `DefaultMeterObservationHandler` 及 predicate/filter/convention，修复 `ObservationRegistryPostProcessor` 未执行导致 `http.server.requests` 恒 0 的问题；已挂接计量 handler 时自动跳过，幂等不重复计时
- **上报方（gateway / websocket / business）**：各模块各有 `MetricReportConfig`（装配 `MonitorReportApi` 代理，`@ConditionalOnProperty(radish.monitor.report.enabled, matchIfMissing=true)`）与 `MetricReportJob`（`@Scheduled(fixedDelayString=${radish.monitor.report.interval-ms:30000}, initialDelayString=${radish.monitor.report.initial-delay-ms:10000})`，携带 `X-Monitor-Report-Token` 上报到 `radish-system` `/actuator/collect`，失败只记日志）。`GatewayApplication` / `BusinessApplication` 为此有 `@EnableScheduling`（`WebSocketApplication` 原有）；`business` pom 有 `spring-cloud-starter-loadbalancer`
- **汇聚方（system）**：`MetricCollector` 每 30 秒用 `MetricSampler` 采集自身指标，经 `MetricReportService.save(...)` 写 `sys_metric_sample` 并刷新 `MetricSnapshotHolder` 内存快照；`MetricReportService.ingest(...)` 接收远程上报（`/actuator/collect`），`save(...)` 为本地与远程共用静态方法（重复采样主键冲突静默忽略）。system 在 `application.yml` 设 `radish.monitor.report.enabled: false`
- **快照与查询**：`MetricSnapshotHolder` 按 `serviceName@instanceId` 存最新快照；`current(serviceName, instanceId)`：service 为空默认 `radish-system`，instance 为空取该服务最新一拍；提供 `services()` / `instances(serviceName)`。`MonitorServiceImpl.getTrend(range, metrics, serviceName, instanceId)` 按服务查询；`instanceId` 为空时 SQL 层按服务聚合多实例；`getServices()` 合并快照服务列表、`selectDistinctServices()` 与 `radish-system`
- **内部端点**：`SysActuatorController` 新增 `POST /actuator/collect`（body `MetricSampleData`）：`radish.monitor.report.token` 配置了就校验 `X-Monitor-Report-Token`，不匹配 403；未配置令牌时只接受服务间直连上报，带网关身份头（`X-User-Id` / `X-User-Name`）一律 403；成功返回 200 空体（不用 `R.fail(200)` 以便声明式 RestClient 感知鉴权失败）。该端点不写入网关白名单、不对外暴露
- **查询接口**：`/actuator/overview?service=&instance=`（读内存快照）、`/actuator/trend?range=&metrics=&service=&instance=`（`range`：15m/1h/6h/1d/7d/30d；≤120 分钟读原始样本，≤2 天读 5m 聚合，更长读 1h 聚合）、`/actuator/services`、`/actuator/instances?service=`、`/actuator/components`。指标 key 见 `MonitorServiceImpl.METRICS`（cpu_usage、process_cpu_usage、heap_usage、heap_used、nonheap_used、threads_live、gc_pause_ms、qps、p95_ms、error_rate、pool_pending、disk_free）
- **数据模型与迁移**：`sys_metric_sample` 与 `sys_metric_rollup` 均有 `service_name` / `instance_id` 维度（V2 迁移 `radish-system/system/src/main/resources/db/migration/V2__monitor_service_dimension.sql`；样本唯一键 `(service_name, instance_id, collect_time)`；聚合主键 `(granularity, service_name, instance_id, bucket_time)`）。`MetricRollupJob` 每 5 分钟重算最近 6 个 5 分钟桶、每小时重算最近 6 个 1 小时桶（1 小时桶由 5 分钟桶汇总）、每小时分批清理过期；`MonitorAggregateService` 采用「先删桶再插入」保证幂等。保留策略：原始样本 3 天、5 分钟聚合 30 天、1 小时聚合 1 年
- `HealthProbe` 每 60 秒探测 db / redis / diskSpace / ssl，状态只在变化时追加 `sys_component_health_log`；未注册检查项标 `DISABLED` 而非 `UNKNOWN`
- **Redis 缓存监控**（`SysRedisController` `/redis/*` + `RedisMonitorServiceImpl`）：全程只读，`SCAN` 游标遍历（禁用 `KEYS`），有扫描上限、预览上限、敏感值脱敏；前缀分组/中文含义/敏感标记统一由 `com.soft.common.enums.RedisKeyPrefix` 承载

**文件管理**：分片上传 `ChunkStorage` 管理 `${tmp.path}/upload-chunks/{userId}/{md5}`，`.part` 原子落盘后移动为最终分片，支持断点续传进度校验，合并为 `merged.tmp`；`ChunkCleanupJob` 按 `radish.upload.*` 每小时清理超 TTL（24h）孤儿分片。上传/下载/秒传/预览走 MinIO，`FileDeleteAsync` 后台清理 MinIO 对象。`SysFolder` 树形文件夹（`parent_id` 为 NULL 为根，内置系统文件夹 `BaseConstant.SYSTEM_FOLDER_ID`），权限码 `sys_folder_add` / `sys_folder_edit` / `sys_folder_del` 等。

**首页工作台**：`DashboardController` / `DashboardServiceImpl` 只返回当前登录人数据（`SecurityUtil.getUserInfo()` 强制过滤，管理员也不跨用户）：最近 5 次登录记录、最近 5 条 AI 对话。

### 业务数据包一览（`radish-system/system`、`system-api` 等）

| Package | Purpose |
|---|---|
| `com.soft.SystemApplication` | 入口：`@EnableCaching` + `@EnableScheduling`，扫描 `com.soft.sys` + `com.soft.module` + `com.soft.common` |
| `com.soft.sys.controller` | REST 控制器（22 个）：用户、角色、菜单、权限、部门、字典、日志、文件、公告、对话、定时任务、密钥、仪表盘、监控（`SysActuatorController`）、Redis 监控（`SysRedisController`）、认证（`AuthController`）、验证码/邮件（`MessageController`）、区域配置（`SysRegionController`）、系统配置（`SysConfigController`）、WS 上行（`WsUpstreamController` `/internal/ws/upstream`）。流程目录（`WfProcessController` `/workflow/process`）与流程办理（`WorkflowController` `/workflow`）在 `radish-workflow` 的 `com.soft.workflow.controller` |
| `com.soft.sys.service` / `impl` | 业务 Service（`*ServiceImpl` 继承 MyBatis Plus `ServiceImpl<M, E>`）；工作流 Service/Impl 在 `radish-workflow` 的 `com.soft.workflow.service` |
| `com.soft.sys.mapper` | MyBatis Plus Mapper，对应 XML 在 `src/main/resources/mapper/sys/`；工作流 Mapper 在 `radish-workflow` 的 `com.soft.workflow.mapper`，XML 在 `mapper/workflow/`（均由 `common-mybatis` 统一以 `classpath*:/mapper/**/*.xml` 加载） |
| `com.soft.sys.entity` | 业务实体（统一继承 `common-mybatis` 的 `com.soft.common.mybatis.BaseEntity`：`id`、`createBy/Time`、`updateBy/Time`、`delFlag`；自动填充；**逻辑删除已停用**，`delFlag` 仅兼容历史数据、插入恒为 0、不参与查询；主键全局 `id-type: assign_id`）；`Wf*` 实体在 `radish-workflow` 的 `com.soft.workflow.entity`，同样继承该 `BaseEntity` |
| `com.soft.common.constants` | 常量类：`AnnouncementConstant`、`BaseConstant`、`DictConstant`、`GatewayIdentityConstant`、`IpConstant`、`MonitorConstant`、`QuartzConstant`、`RegexConstant`、`SystemConfigConstant`、`TokenConstant`、`WebSocketConstant`（只放共享键名/字典值；`RedisConstant` 已升级为 `RedisKeyPrefix` 枚举；`RabbitmqConstant` 已移除） |
| `com.soft.common.enums` | 共享枚举：`ResultEnum`、`LogModuleEnum`、`LogTypeEnum`、`LogLevelEnum`、`KeyTypeEnum`、`QuartzIntervalEnum`、`DeviceTypeEnum`、`RedisKeyPrefix`。WebSocket 指令枚举在 `websocket-api` 的 `com.soft.websocket.enums`；工作流枚举在 `radish-workflow` 的 `com.soft.workflow.enums` |
| `com.soft.sys.model.{dto,vo,request}` | 契约模型大部分在 `system-api`（纯数据契约；`ExportDeptExcelDTO`、`UserDTO` 在 `system`）；`LogDTO` 在 `common-core` 的 `com.soft.common.model.dto`；工作流请求/VO/DTO 已迁至 `radish-workflow` 的 `com.soft.workflow.model.{request,vo,dto}`（`PageDTO` / `PageVO` 仍留在 `system-api` 供工作流复用） |
| `com.soft.common.model.ctf` | `MenuTree` 树接口（`common-core`）；`com.soft.common.model.dto.LogDTO` 操作日志事件载荷（`common-core`） |
| `com.soft.common.config` | **跨多个模块**：`common-redis` 的 `RedisAutoConfiguration`（自动装配：统一 `RedisTemplate<String,Object>` JSON 序列化（Jackson 3 `GenericJacksonJsonRedisSerializer` + default typing）、手动注册命令式 `redisHealthIndicator`（规避 Boot 4 reactive/命令式同名 Bean 让位导致监控页 Redis 永远「未启用」）、`RedisCacheManager`（统一默认缓存配置，无单独 TTL）；`@ConditionalOnClass(RedisConnectionFactory)`，Bean 均可覆盖）与 `CacheErrorHandlerConfig`（缓存反序列化失败自愈）；`common-web` 的 `WebClientConfig` / `WebClientProperty`（`web-client.*`）、`JacksonConfig`（Jackson 全局时间格式 / 忽略 null / BigDecimal 浮点）、`MinioConfig` / `MinioProperty`（`minio.*`，条件装配）、`RadishLogProperty`（`radish.log.*`）、`RadishLockProperty`（`radish.lock.*`）、`AuthorizationIgnoreProperty`（`spring.security.permit.url`）、`Knife4jConfig`（OpenAPI 文档信息 + 非白名单接口自动注入 Authorization 参数，自动装配）；`common-security` 的 `AsyncConfig`（自动装配，`@Async` 虚拟线程执行器 + SecurityContext 传递） |
| `com.soft.sys.core.conf` | `@Configuration`：`HttpServiceConfig`（注册 `WsInternalApi` 声明式代理，服务名 `radish-websocket`、basePath `/internal/ws`）、`QuartzConfig`、`ThreadPoolConfig`、`TransactionConfig`（`AsyncConfig` / `CacheErrorHandlerConfig` / `JacksonConfig` / `MinioConfig` / `MybatisPlusConfig` / `Knife4jConfig` 已迁至公共模块） |
| `com.soft.sys.core.filter` | 仅 `LoginLogFilter`（只拦截 `POST /auth/login`，对 password/验证码等字段脱敏后记录登录日志），不加 `@Component`，由 `LoginLogFilterCustomizer` 经公共 SPI 注册。过滤器链顺序：**LoginLogFilter → GatewayIdentityAuthenticationFilter → 业务** |
| `com.soft.common.mybatis`（`common-mybatis`） | `BaseEntity`（公共实体基类）；`CommonMetaObjectHandler`（审计字段自动填充：createBy/createTime/updateBy/updateTime/delFlag，操作人取 `SecurityUtil.getUserInfo().getId()`，类型适配防第三方实体类型不匹配）；`CommonMybatisAutoConfiguration`（自动装配 `MybatisPlusInterceptor` 分页插件、`MetaObjectHandler`、`MybatisPlusPropertiesCustomizer` 跨 jar Mapper XML 位置，仅 classpath 有 mybatis-plus starter 时生效） |
| `com.soft.common.aspect`（`common-aspect`） | AOP 切面：`SysLogAspect`（`@SysLog` 审计日志，发布 `LogDTO` 事件）、`SysLockAspect`（`@SysLock` 分布式锁，依赖 `RedisTemplate`）、`AccessControlAspect`（`@AccessControl` 接口访问控制，依赖 `RedisTemplate`）；`AspectAutoConfiguration` 通过 `AutoConfiguration.imports` 自动装配（消费方有 AspectJ 才激活，Redis 相关切面额外 `@ConditionalOnBean(RedisTemplate)`） |
| `com.soft.sys.core.handle` | `LogoutAfterSuccessHandler`（实现 `SecurityLogoutHandler` SPI，清理 token / 设备 / 指纹 / WS 会话）、`ScheduleJobLoadHandler`（启动时从 `sys_schedule_job` 加载已启用任务并注册 Quartz）。`GlobalExceptionHandler` 在 `common-web`（`com.soft.common.handle`） |
| `com.soft.sys.core.security` | system 对公共内核 SPI 的实现：`SystemPermissionProvider`（权限数据取 `sys_permission`）、`LoginLogFilterCustomizer` |
| `com.soft.common.annotation` | `AccessControl`、`LogIgnore`、`SysLock`、`SysLog` |
| `com.soft.sys.core.listener` | `SystemConfigInitializer`（启动补齐品牌配置数据）、`LoginSecretKeyInitializer`（启动兜底生成登录 RSA 密钥） |
| `com.soft.security.*`（`common-security`） | Spring Security 公共内核（见下文） |
| `com.soft.gateway`（`radish-gateway`） | 主类 `com.soft.GatewayApplication`（`@EnableScheduling`）。`auth/`（`GatewayIdentity`、`GatewayIdentityResolver` 响应式 SPI、`RedisGatewayIdentityResolver`）、`constant/GatewayConstant`、`config/`（`GatewayErrorWebExceptionHandler`、`MetricReportConfig` / `MetricReportJob`）、`filter/`（`RateLimitGlobalFilter` → `AuthorizationGlobalFilter`，均为 `GlobalFilter`）、`properties/`（`AuthorizationIgnoreProperty` 前缀 `security.permit`、`RateLimitProperty`）、`util/GatewayResponseWriter` |
| `com.soft.websocket`（`websocket-api` + `websocket`） | 契约与内核共用包名；api 库含 `api/`（SPI 接口、`WsContext`、`WsUpstreamHandler` / `WsUpstreamContext`、`WsUpstreamDispatcher`）、`enums/`（`WebSocketOrderEnum` / `WebSocketModule` / `WebSocketOrderScope`：指令唯一事实源与归属模块）、`internal/WsInternalApi`（`/internal/ws/**` 内部契约，9 个端点）与 `WsUpstreamApi`（业务服务统一上行契约 `POST /internal/ws/upstream`）、`receive/`、`send/`；`websocket` 子模块含 `config/`（`WebSocketConfig`、`WebSocketProperty`、`WebSocketOrderValidator`（启动校验枚举与配置一致性）、`RadishTokenProperty`（`radish.token.expire-time`）、`AsyncConfig`、`MetricReportConfig` / `MetricReportJob`）、`auth/`（`WsIdentity`、`WsIdentityResolver` SPI、`RedisWsIdentityResolver`）、`controller/WsInternalController`（`/internal/ws/**`，仅服务间调用）、`forward/WsBusinessForwarder`（按枚举归属模块解析目标服务名，经 `WsUpstreamApi` 通用契约转发，代理按服务名缓存）、`listener/WsShutdownListener`、`decorator/`、`handler/`（路由器 + PING/PONG/REFRESH_TOKEN）、`interceptor/`、`registry/`、`session/`、`task/`，以及根包下 `WsHandshakeAuthenticator`、`WsPresenceService`、`LocalWebSocketMessageSender` 三个 SPI 实现。主类 `com.soft.WebSocketApplication` |
| `com.soft.sys.websocket.remote`（system） | 远程门面：`RemoteWebSocketMessageSender`、`RemoteWebSocketPresenceService`（含踢下线时 token / USER_DEVICES / FINGERPRINT 认证域清理）均注入 `WsInternalApi` 声明式契约，`RemoteWsFallback` 统一容错（下发类只记日志、查询类返回兜底值），`WsUpstreamController` 接收 WS 转发上行指令并委托 `WsUpstreamDispatcher` 分发给 `WsUpstreamHandler` |
| `com.soft.sys.websocket.handler`（system） | 业务上行 handler：`AIHandler`（实现 `WsUpstreamHandler<T>`；token 刷新已下沉为 websocket 本地 `RefreshTokenHandler`） |
| `com.soft.common.http`（`common-http`） | `HttpServiceClientFactory`（`RestClient` + `RestClientAdapter` + `HttpServiceProxyFactory` 生成单例声明式代理）与 `ServiceDiscoveryInterceptor`（逐请求用 `LoadBalancerClient` 替换服务名占位 host）。内部端点超时在工厂内配置（连接 3s / 读取 10s） |
| `com.soft.common.monitor`（`common-monitor`） | 见监控模块 |
| `com.soft.common.utils` | `common-core`：`AESUtil`、`RSAUtil`、`CommonUtil`、`FileNameUtil`、`TreeCascadeUtil`（AES/RSA 为静态工具）；`common-web`：`ResponseUtil`、`HttpUtil`、`MinioUtil`（MinioClient，条件装配）；`common-redis`：`TokenIdentityUtil`（token 身份 JSON 统一读写，供 system / 网关 / WS 共用）；`com.soft.security.util`：`SecurityUtil` |
| `com.soft.sys.event` | Spring Event：`EmailPublisher`、`SysLogPublisher`、`MessageEventListener`（`WorkflowEventPublisher` / `WorkflowEventListener` 已迁至 `radish-workflow` 的 `com.soft.workflow.event`） |
| `com.soft.sys.quartz` | `annotation/@QuartzJob`（含 `@Component` 元注解，code→类白名单）；`registry/QuartzJobRegistry`；`core/QuartzJobConfigurer`；`job/`（`NmapScanScheduler`、`UpdatePrimaryKey`，带 `@DisallowConcurrentExecution`）；`listener/LoggingJobListener`；`log/QuartzAppender`。Quartz 内存 JobStore，线程数 5，`sys_schedule_job.job_class` 存 `@QuartzJob.code`，唯一键 `(job_group, job_class)` |
| `com.soft.sys.async` | `FileDeleteAsync`（后台 MinIO 对象清理） |
| `com.soft.sys.schedule` | `ChunkCleanupJob`（按 `radish.upload.*` 周期回收超时分片目录） |
| `com.soft.sys.monitor` | `MetricCollector`、`MetricReportService`、`MetricSnapshotHolder`、`MetricRollupJob`、`HealthProbe`、`MonitorAggregateService` |
| `com.soft.sys.file` | `ChunkStorage` |
| `com.soft.workflow.*`（`radish-workflow`） | 工作流全部代码：`dsl/`（`ProcessEngineGateway`、`dsl.model` DSL 模型、`dsl.listener` 监听器契约）、`enums/`（`Workflow*Enum`）、`model/{request,vo,dto}/`、`engine/`（`WorkflowEngine`、`engine.self` 自研引擎、`engine.listener.FlowEventListenerInvoker`）、`controller/`（`WfProcessController` `/workflow/process`、`WorkflowController` `/workflow`）、`service/` + `service/impl/`、`entity/`（`Wf*`，继承 `com.soft.common.mybatis.BaseEntity`）、`mapper/`（`Wf*Mapper`，XML 在 `mapper/workflow/`，由 `common-mybatis` 统一加载）、`event/`（`WorkflowEventPublisher` / `WorkflowEventListener`）、`spi/`（`WorkflowUserProvider` / `WorkflowUserInfo` / `WorkflowEmailSender`）、`properties/WorkflowProperty`（`radish.workflow.*`）。system 中的 `com.soft.sys.workflow.provider.*` 为 SPI 实现 |
| `com.soft.sys.properties` | `RadishProperty`（`radish.*`：captcha/graphics/token/upload；`lock` 与 `log` 在 `common-web`（`RadishLockProperty` / `RadishLogProperty`），`workflow.topic/email-enable` 在 `radish-workflow` 的 `WorkflowProperty`（`com.soft.workflow.properties`））。`WebClientProperty` / `MinioProperty` / `RadishLogProperty` / `RadishLockProperty` 在 `common-web`（`com.soft.common.config`），`MetricReportProperties` 在 `common-monitor`，`AuthorizationIgnoreProperty`（`spring.security.permit.url`）在 `common-web`（`com.soft.common.config`），`WebSocketProperty` 在 `websocket`（`com.soft.websocket.properties`），`RadishTokenProperty` 在 `websocket` 的 `com.soft.websocket.config`，`RateLimitProperty` 仅网关 |
| `com.soft.module`（`radish-business/business`） | 扩展模块（原 Modulith 注解已移除，按包名与人工约定隔离）：高德天气 `ThirdInterface`（`@Tool`）、`TestController`、指标上报装配 `com.soft.module.config.MetricReportConfig` / `MetricReportJob` |
| `com.soft.common.resultapi.R<T>`（`common-core`） | 统一 REST 响应 `{timestamp, code, msg, data, extra}`，工厂方法 `R.ok(data)`、`R.fail(msg)` |
| `com.soft.common.exception`（`common-core`） | `GlobalException` |

### Spring Security 公共内核（common-security）

`common-security`（`com.soft.security.*`）是「契约库 + 依赖倒置」模块：**业务模块 POM 加 `com.soft:common-security` 依赖即生效**，`SecurityAutoConfiguration` 通过 `AutoConfiguration.imports` 自动装配，无需改主类扫描包、无需重复声明 `spring-boot-starter-security`、无需再写 `SecurityConfig`。

开箱即得：`@EnableWebSecurity` + `@EnableMethodSecurity`、无状态 `SecurityFilterChain`（`STATELESS` + `RequestAttributeSecurityContextRepository`）、网关注入身份头认证、`cps` 权限判定 Bean、`PasswordEncoder` / `AuthenticationManager`、认证/授权异常统一 `R` 响应。**安全边界**：认证唯一入口是网关（校验 token、剥离伪造身份头并注入可信 `X-User-Id` / `X-User-Name`），业务服务过滤器链 `anyRequest().permitAll()`，不做 URL 层二次判定，授权由方法级 `@PreAuthorize` 承担；业务服务端口不得绕过网关直连（内网隔离是硬边界）。`spring.security.permit.url`（前缀 `spring.security.permit`，属性类 `AuthorizationIgnoreProperty` 已迁至 `common-web`）仅由 `common-web` 的 `Knife4jConfig` 用于标记接口文档 Authorization 参数，不参与放行；网关侧白名单是独立前缀 `security.permit.url`（无 `spring.`）。网关（WebFlux）与 WS 服务刻意不引本模块。

| 子包 | 内容 |
|---|---|
| `api/` | SPI：`SecurityUser`、`GatewaySecurityUser`、`PermissionProvider`、`SecurityLogoutHandler`、`SecurityFilterChainCustomizer` |
| `config/` | `SecurityAutoConfiguration`、`AsyncConfig` |
| `constant/` | `SecurityConstant` |
| `filter/` | `GatewayIdentityAuthenticationFilter`（信任 `X-User-Id` / `X-User-Name`，装配安全上下文） |
| `handle/` | `AuthenticationHandler`、`CustomAccessDeniedHandler`、`DefaultLogoutSuccessHandler`、`SecurityExceptionHandler` |
| `permission/` | `CustomPermissionService`（`cps`）、`DefaultPermissionProvider`（未配置权限数据时放行） |
| `util/` | `SecurityUtil`（泛型 `getUserInfo()` / `getRoleCodes()` / `isAdmin()`） |

`api/` 下另有 `PrincipalResolver`（按不可变 `userId` + `username` 装配主体）、`PrincipalData`（服务无关的登录主体，字段对齐原 `UserDTO`：id / username / nickname / deptId / phone / email / roleCodes / 账号状态标志 / password；同时实现 `SecurityUser` 与 `CredentialsContainer`，缓存序列化时排除 password 与派生 authorities，不含 `@class`；请求上下文直接以 `PrincipalData` 作为主体）、`CachedSecurityUser`（旧包装类，已无引用）。

后续业务模块接入：① POM 加 `common-security`；② **必须提供 `PrincipalResolver` Bean**（入参为不可变 `userId` + `username`），可复用 `com.soft.security.redis.RedisPrincipalResolver`（`common-security` 内的通用只读实现，读共享主体缓存，缺失即 401），`GatewayIdentityAuthenticationFilter` 已移除 `UserDetailsService#loadUserByUsername` 回退与空角色轻量主体放行，未注册解析器直接 401；③ 权限码判定提供 `PermissionProvider` Bean（否则 `DefaultPermissionProvider` 放行）；④ 需要清理 token/设备/会话时提供 `SecurityLogoutHandler` Bean；⑤ 追加业务 Filter 时提供 `SecurityFilterChainCustomizer` Bean。`UserDetailsService` 仅用于登录认证与登录成功后预热主体缓存，不再参与请求鉴权。`SecurityExceptionHandler` 不能搬进 `common` 的 `GlobalExceptionHandler`（网关未引 spring-security 会 `NoClassDefFoundError`）。

**共享 Redis 主体解析（唯一实现）**：`com.soft.security.redis.RedisPrincipalResolver`（`common-security`，optional `spring-data-redis` + `fastjson2`）按 `RedisKeyPrefix.USER_PRINCIPAL`（`radish:user-principal:<username>`，username 有唯一索引）读取 `PrincipalData` 中性 JSON，仍强制校验缓存 id 与网关注入的 `X-User-Id` 一致、username 一致及 4 个启用标志后，直接把 `PrincipalData` 作为主体返回；缓存缺失、解析失败或 Redis 异常一律拒绝（401），不回源用户库、不调用 `UserDetailsService`。system 由 `SecuritySystemConfig` 注册，business 由 `SecurityBusinessConfig` 按 `security.principal.source=redis` 注册，共用同一实现。

**system 的主体缓存维护**：`UsersDetailServiceImpl#loadUserByUsername` 实时查库返回 `PrincipalData`（含 password，供 DaoAuthenticationProvider 校验），不在方法内缓存；登录成功后 `AuthServiceImpl` 显式调用 `UserPrincipalCache.put` 预热。`UserPrincipalCache` 只维护一个缓存 `radish:user-principal:<username>`，**有效期与 token 一致**（登录时传入 `radish.token.expire-time`；原固定 30 分钟 TTL 常量已移除），写入前通过 `PrincipalData#toCacheCopy()` 剔除密码（Redis 中不含 password 散列）；已取消 `radish:user-principal-name:` 反向索引，所有用户变更（编辑/锁定/禁启/重置密码/改名含新旧用户名/删除）直接按 username 失效，`SysRoleServiceImpl.deleteRoleBatch` 仍按前缀 `evictAll`。

**business 的安全接入**：POM 加 `spring-boot-starter-data-redis` / `fastjson2` / `system-api`，配置 `security.principal.source=redis` 与 `security.permission.source=remote`（`SecurityBusinessConfig` 按开关装配），注册公共 `RedisPrincipalResolver` 只读同一份主体缓存（缺失即拒绝，不回源 DB），`RemotePermissionProvider` 经 `PermissionInternalApi`（`system-api` 契约，`/internal/permission/**`）实时复用 system 权限码，system 不可用时 fail-closed。

### WebSocket 架构（契约库 + 内核实现 + 依赖倒置）

`websocket-api` 只放契约，内核实现只在 `radish-websocket/websocket`，业务逻辑在业务模块通过 SPI 由 Spring 容器回调注册。

```
[使用方: radish-system 等业务服务（实现 WsUpstreamHandler 处理业务上行指令）]
  implements WsUpstreamHandler<T>（@Component 自动发现，order 必须来自 WebSocketOrderEnum 且为业务指令）
  WsUpstreamDispatcher（校验 handler 唯一性，按 order 分发）
  依赖 WebSocketMessageSender / WebSocketPresenceService 门面
        │ 编译期依赖（单向，只依赖 websocket-api 契约）
        ▼
[radish-websocket/websocket 内核]
  WebSocketConfig → WebSocketHandshakeInterceptor → SPI
  WebSocketHandler（路由器，按 WebSocketOrderEnum 的 scope + 归属模块路由）
    ├─ KERNEL  → WebSocketConcreteHolder（本地 WebSocketConcreteHandler<?> Bean）
    └─ BUSINESS→ 白名单校验 → WsBusinessForwarder → 按模块解析服务名 → WsUpstreamApi
```

- **指令枚举（唯一事实源）**：`com.soft.websocket.enums.WebSocketOrderEnum`（在 `websocket-api`）每条指令声明 `code` / `scope`（KERNEL 本地处理 / BUSINESS 转发业务服务）/ `module`（`WebSocketModule`：SYSTEM → 默认 `radish-system`、BUSINESS → 默认 `radish-business`）/ `clientUpstream`（是否允许客户端上行）。当前：`PING`/`PONG`/`FORCE_OFFLINE`/`REFRESH_TOKEN` 为 KERNEL（`REFRESH_TOKEN` 由连接服务本地 `RefreshTokenHandler` 处理）；`AI`（允许上行）、`WORKFLOW_NOTIFY`（仅服务端下发）为 system 的业务指令。旧 `system-api` 枚举与 `WebSocketOrders` 常量已删除
- **上行路由规则**：`WebSocketHandler` 先按枚举判定——① 未定义指令直接拒绝；② KERNEL 走本地 `WebSocketConcreteHolder`；③ `clientUpstream=false` 的指令（`FORCE_OFFLINE`、`WORKFLOW_NOTIFY`）客户端上行一律拒绝；④ BUSINESS 且在白名单 `websocket.business-orders` 内则经 `WsBusinessForwarder` 转发到归属服务 `/internal/ws/upstream`；⑤ 其余回 `无效的指令`
- **token 无感刷新（本地内核处理器）**：`RefreshTokenHandler`（`websocket` 模块，`WebSocketConcreteHandler<String>`）校验 `FINGERPRINT` → 生成新 token 写 `radish:token:<token>` JSON（`TokenIdentityUtil.save`）与 `USER_DEVICES` → 删除旧 token → 直接更新当前会话的 `WebSocketConstant.AUTHORIZATION` attribute 并回 `RefreshTokenResponse`；TTL 取 `radish.token.expire-time`（`RadishTokenProperty` 绑定 `radish.token`，webSocket 侧默认 600s，**需在 Nacos `radish-common.yml` 或 `radish-websocket.yml` 配置与 system 相同的值**）。原先的跨服务 `/internal/ws/updateToken` 端点与 `WsInternalApi.updateToken` 已删除
- **通用转发器**：`WsBusinessForwarder` 按 `WebSocketOrderEnum.module` 解析服务名（`websocket.module-services` 覆盖优先，否则取 `WebSocketModule.getDefaultServiceName()`），用 `HttpServiceClientFactory` 按服务名缓存 `WsUpstreamApi` 代理（单例 `RestClient` + 逐请求服务发现）。连接服务不再依赖任何业务服务的 api 契约，也不再有 `HttpServiceConfig`
- **服务端分发**：业务服务的 `WsUpstreamController` 只解析 `order` 并委托 `WsUpstreamDispatcher`（`websocket-api`）；`WsUpstreamDispatcher` 构造时校验每个 handler 的 order 在枚举中定义且为 BUSINESS、重复注册直接启动失败，分发时异常只记日志
- **启动校验**：`WebSocketOrderValidator` 在 websocket 启动时比对枚举与 `websocket.business-orders` / `websocket.module-services`，白名单含未定义/内核/仅服务端下发指令、或允许上行的业务指令未加白名单、模块 key 非法时输出告警日志（不阻断启动）
- **SPI 契约**：`WebSocketConcreteHandler<T>`（`handle(WsContext, message)` + `getOrder()`）、`WebSocketHandshakeAuthenticator`（`authenticate(ServerHttpRequest, attributes)`）。`WsContext` 屏蔽底层 `WebSocketSession`（`userId` / `deviceType` / `attributes` / `send`；`session()` 仅作过渡期使用）；用户 ID 由握手鉴权以 `WebSocketConstant.WS_USER_ID` 写入 attributes
- **开启 `/ws` 的服务必须提供的 Bean**：`WebSocketHandshakeAuthenticator`（写入 `WS_USER_ID`、`DEVICE_TYPE`、`WEBSOCKET_USER`、`AUTHORIZATION`）、`WebSocketPresenceService`、`WebSocketMessageSender`、`RedisTemplate<String, Object>`。缺少任一会导致启动失败；目前仅 `radish-websocket` 开启端点，分别由 `WsHandshakeAuthenticator`、`WsPresenceService`、`LocalWebSocketMessageSender` 提供，`RedisTemplate` 由 `common-redis` 的 `RedisAutoConfiguration` 自动装配提供。`radish-system` 由 `RemoteWebSocketPresenceService` / `RemoteWebSocketMessageSender`（经 `WsInternalApi` 调用 `/internal/ws/**`）提供门面实现，但不注册 `/ws`
- 新增内核指令：在 `WebSocketOrderEnum` 登记（KERNEL）后，实现 `WebSocketConcreteHandler<T>` 并声明为 Spring Bean，`WebSocketConcreteRegistry` 自动发现
- 新增业务指令（任一新业务模块）：① 在 `WebSocketOrderEnum` 登记 order、归属模块（必要时在 `WebSocketModule` 新增模块项及默认服务名）；② 业务模块 POM 依赖 `websocket-api`，实现 `WsUpstreamHandler<T>` 并声明 Bean，暴露 `POST /internal/ws/upstream` 并委托 `WsUpstreamDispatcher`；③ Nacos `radish-websocket.yml` 的 `websocket.business-orders` 加入该指令（可选在 `websocket.module-services` 覆盖服务名）；业务侧用 `WsUpstreamContext.send` 定向回写。websocket 模块无需改代码
- **门面**：`WebSocketMessageSender`（`send` / `sendToDevice` / `sendToUser`）与 `WebSocketPresenceService`（在线状态、关闭会话、`kick`、`sessionKeys`）。「本地 / 远程」实现分属不同进程、不是新旧两版：`LocalWebSocketMessageSender` 在 `websocket` 模块；system 只依赖 `websocket-api` 契约
- **WebSocket 配置**：`WebSocketProperty` 提供 `websocket.allowed-origins`、`websocket.binary-order`（dev/prod 均 `FILE_TRANSFER`）、`websocket.business-orders`（允许上行的业务指令白名单）与 `websocket.module-services`（模块 → 服务名覆盖，key 为 `WebSocketModule` 枚举名）；未配置时二进制帧忽略。`RadishTokenProperty` 绑定 `radish.token.expire-time`（token 刷新用，建议放 Nacos `radish-common.yml` 与 system 共用）；`REFRESH_TOKEN` 已改为本地内核指令，应从 `websocket.business-orders` 中移除（保留会有启动告警）
- **多设备与互踢**：`DeviceTypeEnum`（`web` / `app` / `mini-program`，缺省 `web`）；不同类型可同时在线，同类型互斥：新登录时 `AuthServiceImpl` 通过 `WebSocketPresenceService.kick` 踢掉同类型旧会话。`WebSocketSessionManager` 按 `userId:deviceType` 存会话
- **心跳**：`WebSocketHeardHeatTimer` 每 15 秒通过 `SendPingAsync`（`@Async` 虚拟线程）给所有会话发 PING，同时在 Redis `PING_STATUS` 写入 40 秒占位标记；客户端回 `PONG` 后 `PongHandler` 清除标记，过期未清除说明客户端失联，下次心跳移除会话。`PongHandler` 还检查 token 剩余 TTL `< 60s` 时在响应里带 `refreshFlag` 提示刷新 token（前端随后上行 `REFRESH_TOKEN`，由 websocket 本地 `RefreshTokenHandler` 处理）

### 服务间调用（声明式 HTTP 接口）

模块间调用统一走 **`@HttpExchange` 声明式契约 + `RestClient`**，不引 OpenFeign，也不再手写 `LoadBalancerClient.choose()` + 拼 URL。

- **契约归服务提供方**：`com.soft.websocket.internal.WsInternalApi`（在 `websocket-api`，system → `radish-websocket` 的 `/internal/ws/**`，9 个端点：`sendToUser` / `sendToDevice` / `kick` / `online` / `onlineAny` / `closeDevice` / `closeSessions` / `closeAll` / `sessionKeys`；原 `updateToken` 随 token 刷新下沉已移除）；`com.soft.websocket.internal.WsUpstreamApi`（在 `websocket-api`，框架级通用上行约定，WS → 任意归属业务服务的 `/internal/ws/upstream`，`forward(userId, deviceType, payload)`；取代原 `system-api` 的 `SystemUpstreamApi`）；监控上报契约 `com.soft.common.monitor.MonitorReportApi`（在 `common-monitor`，gateway/websocket/business → `radish-system` 的 `/actuator/collect`，放公共库是为避免公共组件反向依赖 system-api）。路径直接写字符串字面量或共享键名常量，`@RequestParam` 显式写名，文本负载 `charset=UTF-8`（避免 `StringHttpMessageConverter` 默认 ISO-8859-1 中文乱码）
- **装配**：`com.soft.common.http.HttpServiceClientFactory`（`common-http`）用 `RestClient.builder().baseUrl("http://<serviceName><basePath>")` + `ServiceDiscoveryInterceptor`，经 `RestClientAdapter` / `HttpServiceProxyFactory` 生成**单例代理**；`system` 的 `HttpServiceConfig` 注册 `WsInternalApi`（服务名 `radish-websocket`、basePath `/internal/ws`）；`websocket` 的 `WsBusinessForwarder` 按 `WebSocketOrderEnum` 归属模块解析服务名后按需创建并缓存 `WsUpstreamApi` 代理（basePath `/internal/ws`，无需 `HttpServiceConfig`）；`MetricReportConfig`（gateway / websocket / business 各一份）注册 `MonitorReportApi`（服务名 `radish-system`、basePath 空串）。拦截器逐请求调 `LoadBalancerClient.choose()` 把占位 host 换成 Nacos 实例。超时在工厂内直接配置（连接 3s / 读取 10s）。调用方 pom 需自行引入 `spring-cloud-starter-loadbalancer`
- **为何不用 `lb://` 自动装配**：Spring Cloud 2025.1 中 `BlockingLoadBalancerInterceptor` 只是接口、依赖栈内没有默认实现注册，`DeferringLoadBalancerInterceptor` 拿不到 delegate；故复用 `LoadBalancerClient`
- **容错**：`RemoteWsFallback` 统一包装——WS 服务不可用时下发类只记日志、查询类返回兜底值（`false` / `Set.of()`），不拖垮登录、编辑用户、工作流主链路；`WsBusinessForwarder` 单独 catch 后直接回提示语字符串；`MetricReportJob` 上报失败只记 ERROR 日志、不中断调度
- **后续业务模块接入**：① 在服务提供方的 `api` 库（或 `common-*`）加 `@HttpExchange` 契约接口；② 调用方 `@Configuration` 里用 `HttpServiceClientFactory.create(契约.class, loadBalancerClient, 服务名, basePath)` 注册 Bean；③ 业务代码只注入接口，不接触 URL / 序列化 / 服务发现
- `WebClientConfig` / `WebClientProperty`（`common-web`，`web-client.*`）**保留**，只服务 `HttpUtil` 的外部第三方调用，与模块间调用互不相干

### 网关与 WS 服务（cloud 分支）

`radish-gateway` 基于 Spring Cloud Gateway Server WebFlux（`spring-cloud-dependencies:2025.1.0` / `spring-cloud-starter-gateway-server-webflux:5.0.0` / `spring-cloud-starter-loadbalancer`），把单体边界层上移；`radish-websocket` 是独立 Servlet 应用，**唯一建立并持有 WebSocket 长连接**。业务代码一律不进这两个模块。

```
客户端 ──HTTP──> RateLimitGlobalFilter ──> AuthorizationGlobalFilter ──> NettyRoutingFilter ──> 下游服务(http://… / lb://…)
     ──WS /ws──> WebsocketRoutingFilter(lb:ws://radish-websocket) ──> radish-websocket /ws
                                                                   ├─> WsHandshakeAuthenticator (SPI)
                                                                   └─> WebSocketSessionManager(radish-websocket JVM)
```

- 路由由 `spring.cloud.gateway.server.webflux.routes` 配置驱动（Gateway 5.x 新前缀），谓词 `Path=/...`；`spring.main.web-application-type: reactive` 显式固定响应式栈。下游走服务发现：`lb://radish-system`（`StripPrefix=1`）与 `/ws/**` → `lb:ws://radish-websocket`
- 鉴权/限流是 `GlobalFilter`，身份头通过 `exchange.mutate().request(...)` 注入下游请求；同步 Redis 调用统一放到 `Schedulers.boundedElastic()`，避免阻塞 Netty event loop。`RedisTemplate<String, Object>` 由 `common-redis` 自动装配提供
- `/ws/**` 不在网关白名单内：`AuthorizationGlobalFilter` 在白名单判断前拦截 WS 路径，从 query 取 `Authorization` 复用 `GatewayIdentityResolver` 前置校验，失败直接 401（避免 `WebsocketRoutingFilter` 先回 101 再由 WS 服务断开）；`WsHandshakeAuthenticator` 保留作纵深防御
- **认证链路**：`Bearer <token>` → `radish:token:<token>` 这个 **JSON 字符串**一次读出 `username` 与 `userId`（字段名常量在 `TokenConstant`，读写统一走 `TokenIdentityUtil` 的 `StringRedisTemplate`）→ 得到 `GatewayIdentity` / `WsIdentity`。`TokenIdentityUtil.save` 用 `SET ... EX` 一条命令原子写入身份 JSON 并与 token 同 TTL；登录/刷新写入、登出/强制下线只删这一个 key。网关与 WS 不读用户/主体缓存；业务侧由 `RedisPrincipalResolver` 读 `radish:user-principal:<username>` 并核对 `X-User-Id` 后装配安全上下文（直接使用 `PrincipalData`），该缓存与 token 身份键隔离（用户/角色变更会主动失效、缺失即 401，需重新登录预热；改名后旧 token 携带的旧 username 查不到缓存也会 401）；主体缓存 TTL 与 token 一致，且 token 无感刷新（`RefreshTokenHandler`）时同步续期主体缓存（key 缺失视为已失效，拒绝续期）、客户端指纹 `FINGERPRINT` 与 `USER_DEVICES`（`FINGERPRINT` 若缺失/不匹配刷新直接失败）
- **缓存自愈**：`RedisAutoConfiguration` 的 JSON 序列化开启 default typing，`@class` 写进缓存值；类名/包名变化或旧版本进程写入会让反序列化抛 `SerializationException`。`CacheErrorHandlerConfig`（`common-redis`，`CachingConfigurer#errorHandler()`）只对该类读失败做「清脏 key + 视为 cache miss 回源」，其它 Redis 异常照常抛出
- **身份传递**：`AuthorizationGlobalFilter` 鉴权通过后把 `X-User-Id` / `X-User-Name` 写入下游请求头；**白名单请求一律剥离这两个头**，客户端伪造值永远到不了下游
- **异常响应**：`GatewayErrorWebExceptionHandler`（order -2，覆盖 Boot 默认 handler）把异常统一转成 `R`；cause 链含 `ConnectException` 时返回 503 +「下游服务暂不可用，请稍后再试」
- **边界**：网关只做认证，不做权限判定（`@PreAuthorize` / `cps` 由 `common-security` 在各业务服务内提供）；不引 spring-security。`radish-websocket` 的 `WsPresenceService.kick` 只下发 `FORCE_OFFLINE` 并关闭本地会话，token / `USER_DEVICES` / `FINGERPRINT` 由 system 服务清理
- **已知待办**：① 按业务服务拆分路由表（当前所有 system 接口统一 `/system/**` → `lb://radish-system`）；② 静态会话表升级为 Redis 连接注册表 + Pub/Sub；③ 业务指令转发固定指向 `radish-system`，拆多业务服务后需按 order 路由；④ 大文件分片上传（2GB）流式透传与超时参数需压测确认

### Secret Key Management

- `sys_secret_key` 表存储 RSA 密钥对，`SecretKeyService` 提供 `getPublicKey` / `getPrivateKey` / `generateKey` / `ensureLoginKeyExists` / `getSecretKeyList`
- `LoginSecretKeyInitializer`（`ApplicationRunner`）每次启动检查是否存在可用登录密码 RSA 密钥（`type=0`、`status=1`、`secret_type='1'`、`del_flag=0`、公私钥非空），缺失时自动生成并停用同用途其它启用密钥、清空缓存
- `KeyTypeEnum` 区分密钥用途（当前仅 `USER_PASSWORD_KEY`）；登录/用户模块按类型取私钥解密前端 RSA 加密的密码
- 列表接口（`SysSecretKeyVO`）对公私钥脱敏显示

### Security Flow

- **Auth**：无状态 UUID token，统一由网关 `AuthorizationGlobalFilter` 校验（`RedisGatewayIdentityResolver`）。Token 以 `RedisKeyPrefix.AUTHORIZATION_USERNAME`（`radish:token:<token>` JSON 字符串，含 `username` / `userId`）存 Redis，TTL 由 `radish.token.expire-time` 控制（dev 60000s / prod 600s）；`userId` 以字符串存储避免前端 Long 精度丢失
- **Login**：`AuthService.authenticate()` 支持 password（RSA 解密后交给 `AuthenticationManager`）与 email-captcha；登录成功记录设备 token（`USER_DEVICES` Hash：userId → deviceType → token）、客户端指纹（`FINGERPRINT`），同类型旧会话先强制下线
- **Password**：前端 RSA 加密传输 → 服务端用 `SecretKeyService.getPrivateKey(KeyTypeEnum.USER_PASSWORD_KEY)` 解密 → BCrypt 存储/比对
- **权限**：`@PreAuthorize("@cps.hasPermission('sys_redis_view')")` 等，`cps` Bean 由 `common-security` 的 `CustomPermissionService` 提供，权限数据经 `PermissionProvider` SPI 由 system 的 `SystemPermissionProvider` 注入
- **白名单 URL**：网关侧 `security.permit.url`（`radish-gateway` 的 `AuthorizationIgnoreProperty`，前缀无 `spring.`）按入口路径写 `/system/auth/**`、`/system/secretKey/getPublicKey`、`/system/message/send*Captcha`、`/error`；`/ws/**` 不在白名单，由 `AuthorizationGlobalFilter` 前置校验 query token；限流放行 `/system/file/uploadChunk` 也只在网关侧。业务服务侧 `spring.security.permit.url`（`common-web` 的 `AuthorizationIgnoreProperty`）不参与 URL 放行，仅 `Knife4jConfig` 标记接口文档 Authorization 参数
- **并发会话**：同设备类型新登录经 `WebSocketPresenceService.kick` 踢掉旧会话（system 侧 `RemoteWebSocketPresenceService` 调 WS 服务 `/internal/ws/kick` 并清理 Redis 认证域数据）；WS 服务关闭时 `WsShutdownListener` 在最高优先级优雅关闭全部 WebSocket 会话
- **日志栈**：四个可执行模块各有 `src/main/resources/logback-spring.xml` 并显式引入 `spring-boot-starter-logging`；日志目录由各模块 Nacos dataId 的 `radish.log.location` 下发（`logs/radish-gateway`、`logs/radish-ws`、`logs/radish-business`，system logback 默认值仍写 `logs/radish-monolithic` 历史值），避免多进程共写同一文件；`logging.config: classpath:logback-spring.xml` 也放在 Nacos。**gateway / ws 的 logback 不得引用 `com.soft.sys.*` 类**（如 `QuartzAppender`）

### Database

- **MySQL**（master）+ **PostgreSQL**（slave，仅 dev）经 `dynamic-datasource` 切换；prod 仅 master
- **Flyway** 迁移在 `radish-system/system/src/main/resources/db/migration/`：`V1__init_database.sql` 为基线快照（幂等可重复执行：`CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`）：31 张业务表 DDL（含 `sys_config`、`sys_region`，`sys_menu.type` 为 `char(1)`），15 张表共 325 行种子数据。`V2__monitor_service_dimension.sql` 给 `sys_metric_sample` / `sys_metric_rollup` 增加 `service_name` / `instance_id` 维度并重建唯一键/主键与索引。后续 schema 变更追加新版本号文件
- ⚠️ dev 与 prod 配置里 `spring.flyway.enabled: false`，当前不会在启动时自动执行迁移，schema 需另行同步（含 V2）
- MyBatis Plus：全局 `id-type: assign_id`、`map-underscore-to-camel-case`，自动填充时间/操作人；`delFlag` 保留但逻辑删除已停用

### 配置模式（Nacos 下发）

- `radish.*` — `RadishProperty`（system）：`captcha`、`graphics`、`token.expire-time`、`upload.*`（`max-total-file-size`、`chunk-ttl-hours`、`cleanup-interval-ms`、`cleanup-initial-delay-ms`、`cleanup-legacy`）；`radish.workflow.*` 由 `radish-workflow` 的 `WorkflowProperty` 绑定（`topic`、`email-enable`）；`radish.log.*` 由 `common-web` 的 `RadishLogProperty` 绑定（`enable` 默认 true、`location`），`radish.lock.*` 由 `common-web` 的 `RadishLockProperty` 绑定（`expire` 默认 10、`max-retry` 默认 5、`retry-interval-time` 默认 2000）。其中 `radish.token.expire-time` 也被 websocket 的 `RadishTokenProperty` 读取（token 刷新），建议放 Nacos `radish-common.yml` 供 system 与 websocket 共用同一值（未配置时 webSocket 侧默认 600s）
- `radish.monitor.report.*` — 监控上报（`enabled` 默认 true，system 本地设 false；`interval-ms` 30000；`initial-delay-ms` 10000；`system-service-name` `radish-system`；`token` 对应 `X-Monitor-Report-Token`，建议在 Nacos 的 `radish-common.yml` 四服务共享同一值）
- `websocket.*` — 允许来源、二进制帧路由指令与上行指令白名单（归 `radish-websocket`，不在网关）
- `spring.cloud.gateway.server.webflux.routes` — 路由表由 Nacos `radish-gateway.yml` 下发：`Path=/system/**` → `lb://radish-system` + `StripPrefix=1`；`/ws/**` → `lb:ws://radish-websocket`。前端 axios `baseURL` 为 `/api`，`/system` 前缀写在 `src/api/*.ts` 各请求路径上，Vite proxy 剥离 `/api`；网关路由后 `StripPrefix=1` 剥离 `/system`，转发到后端原 Controller 路径（**后端不改**）。网关白名单/限流按入口路径 `/system/...` 配置；`/actuator/collect` 不写入网关白名单，仅服务间直连调用
- `spring.security.permit.url`（业务侧，`common-web` 的 `AuthorizationIgnoreProperty`）— 不用于 URL 放行，仅 `Knife4jConfig` 消费，**不可删**
- `rate-limit.*` — 仅网关（`radish-gateway.yml` 的 `RateLimitProperty`）
- `minio.*`、`web-client.*`、`spring.ai.*`、`geo.gao-de.api-key`、`tmp.path`、`management.*`、`logging.config` + `radish.log.location`、`spring.cloud.nacos.discovery.*` 等
- **Nacos dataId 划分**：每个环境 5 个：`radish-common.yml`（共享 Redis、`spring.threads.virtual.enabled=true`、通用 `springdoc.*` / `knife4j.*`、MyBatis-Plus 通用项、`radish.monitor.report.token`、`radish.token.expire-time`（system 登录与 websocket token 刷新共用）；所有模块首个 import）、`radish-gateway.yml`、`radish-websocket.yml`（prod 的 `application-prod.yml` 仍按历史名 `radish-ws.yaml` 导入）、`radish-system.yml`、`radish-business.yml`（prod 后缀 `.yaml`；仓库仅存这一份副本）。各模块 `application-{profile}.yml` 用 `optional:nacos:<dataId>?group=RADISH_GROUP&refreshEnabled=true` 导入（共享配置在前、本服务配置在后）。Dev vs. Prod 差异由 namespace 隔离：数据库、Redis DB（15 vs 14）、Knife4j/SpringDoc 开关、临时路径、日志级别、WebSocket 允许来源（`*` vs `imba-radish.top`）、token 过期时间（60000s vs 600s）、限流阈值（50 vs 20）

### Docker 部署

`imba-radish/Dockerfile` 仍是单体时代遗留：它 COPY 的 `radish-monolithic/...` 文件与 jar 已不存在，**直接 `docker build` 会失败**；原 `script/start.sh` 也不在仓库中。拆分后的四服务镜像需另行编写。可部署产物：`radish-gateway/target/radish-gateway-1.0-SNAPSHOT.jar`、`radish-websocket/websocket/target/websocket-1.0-SNAPSHOT.jar`、`radish-system/system/target/system-1.0-SNAPSHOT.jar`、`radish-business/business/target/business-1.0-SNAPSHOT.jar`；prod 启动传 `--spring.profiles.active=prod`，并先改好 `application-prod.yml` 里占位的 Nacos 地址。

---

# 前端（imba-radish-ui）

## 技术栈

- **框架**: Vue 3 (Composition API + `<script setup lang="ts">`)
- **UI**: Element Plus (中文语言包, 全局 small 尺寸, 图标全量注册)
- **构建**: Vite 5 + TypeScript 5.6 (别名 `@` 指向 `src`)
- **路由**: Vue Router 4 (后端菜单驱动的动态路由)
- **状态**: 无 Pinia/Vuex，跨组件共享状态用模块级单例 composable (`useTheme` / `useAvatar` / `useUploadTasks`)
- **HTTP**: Axios (封装于 `src/utils/http.ts`)
- **WebSocket**: 自定义 `WebsocketManager` (自动重连, 消息队列, PING/PONG 心跳)
- **样式**: SCSS + Element Plus + CSS 变量 (设计令牌在 `src/assets/styles/theme.css`)
- **图表**: ECharts 6 (趋势图使用 LTTB 降采样数据, `showSymbol: false` 鼠标悬停才显示数据点)
- **Markdown**: markdown-it / vue3-markdown-it + github-markdown-css (AI 对话渲染)
- **其他库**: node-forge (RSA), crypto-js, SparkMD5 (文件指纹, Web Worker 中计算), dayjs, shortid, streamsaver, @fingerprintjs/fingerprintjs
- **代码规范**: ESLint 10 + typescript-eslint + eslint-plugin-vue + Prettier + Stylelint

## 目录结构（`src/`）

```
api/          # API 请求层，按业务模块拆分；路径统一带 /system 前缀（网关按 /system/** 路由）
types/        # TS 类型；api.d.ts 定义 ApiResponse / PaginatedData / PageRequest；method.ts 定义 ApiError / RequestConfig
composables/  # 单例 composable：useTheme / useAvatar / useUploadTasks
utils/        # http.ts（Axios 封装）/ websocket.ts / websocketManager.ts / rsa.ts / filemd5.ts / remember.ts / message.ts / notify.ts / download.ts / clearCache.ts / uuid.ts
workers/      # md5.worker.ts（SparkMD5 全量 MD5，chunkSize 5MB）
components/   # FileUpload.vue / UploadTaskPanel.vue / layout/ListPage.vue / skeleton/*
views/        # Dashboard.vue / login/ / register/ / chat/ (Chat.vue, AnswerHistory.vue) / error/404.vue
  system/     # User/Role/Menu/Dept/Permission/DictType/DictData/Quartz/QuartzRecord/File/Log/LogDetail/
              # Actuator/RedisMonitor/SecretKey/PersonalCenter/Announcement/Region/Settings
              # component/（表单弹窗）; workflow/（ProcessDefinition/Designer/Todo/Done/MyStart/components）
layouts/      # MainLayout.vue（侧边栏 + 顶栏 + 多标签页 + 上传面板 + WebSocket 调度）/ component/ModuleTabs.vue
router/       # routers.ts（静态基础路由 + 动态路由生成/重置 + 导航守卫）
common/       # global-config.ts（deviceType 常量 'web'）
assets/       # 图片、favicon、全局样式 (global.css / theme.css)
```

## 关键设计

### 1. 动态路由（`src/router/routers.ts`）

- 静态路由: `/`（MainLayout，重定向 `/dashboard`）、`/dashboard`、`/profile`（PersonalCenter）、`/login`、`/register`、`/forgotPassword`；全局 404 通配路由独立注册且不参与动态移除
- 动态路由通过 `/menu/getMenuRoute` 获取菜单树，`generateRoutes()` 递归转换为路由配置，添加到 `MainLayout` 下
- 视图组件通过 `import.meta.glob('../views/**/*.vue')` 动态导入，按 `src/views/` 下相对路径映射（如 `src/views/system/User.vue` → 菜单 `component` 为 `system/User`）
- 导出 `ensureRoutesReady(expectedToken?)`（守卫与登录流程共用，登录跳转前需 `await`，避免「地址栏已变但视图仍停留登录页」竞态）与 `resetDynamicRoutes()`（退出登录、切换账号、认证失效 10003/10005/10006 时调用；token 变化时自动重建路由表；空菜单视为加载失败）
- 导航守卫白名单: `/login` `/register` `/forgotPassword` `/404`；已登录访问 `/login` 且动态路由已加载时重定向首页；菜单加载失败清 token 并携带 `error=route_load_failed` 跳转登录页

### 2. API 请求层（`src/utils/http.ts`）

Axios 实例 `baseURL: '/api'`（Vite 代理到 `http://127.0.0.1:8080` 网关并去掉 `/api` 前缀）：

- **认证**: 从 `sessionStorage` 取 `Authorization`，以 `Bearer` 格式注入请求头
- **响应解析**: `ApiResponse<T>` 中 `code === 10000` 为成功；`msg` 非空时自动弹 toast
- **错误处理**: 认证错误码 `10003`（未登录）/ `10005`（Token 过期）/ `10006`（无权限）→ `resetDynamicRoutes()` + `clearCache()`，非认证页跳转 `/login`
- **请求配置**（`types/method.ts`）: `flag` 转请求头 `X-Flag`；`silent: true` 不弹全局提示、不打印错误日志（认证失效仍处理）；支持 `signal`、`onUploadProgress`、`responseType`
- **Blob 下载**: `getBlob` / `postBlob`（从 `Content-Disposition` 解析文件名）；blob 请求失败时后端返回的 JSON 错误体也会先解析再走错误码处理
- 导出方法: `get` / `post` / `put` / `del` / `getBlob` / `postBlob`，返回 `ApiResponse<T>`；通用类型 `ApiResponse<T>`、`PaginatedData<T>`（`records` / `total`）、`PageRequest`（`pageNum` / `pageSize`）

### 3. WebSocket 通信（`src/utils/websocketManager.ts` + `websocket.ts`）

`getWebSocketInstance()` 返回全局单例 `WebsocketManager`，用于 AI 对话、系统通知、工作流通知、强制下线：

- 连接地址: `/ws?Authorization=<token>&deviceType=web`（`deviceType` 来自 `common/global-config.ts`；Vite 代理到 `ws://127.0.0.1:8080` 网关）
- 自动重连: 首次立即重连，后续间隔 30s，最多 5 次；重连 1 次后仍以 1006 关闭则判定 token 失效，停止重连并触发 `onForceLogout`
- 消息队列: 非 CLOSED 状态下未连接时消息暂存，恢复后发送（上限 100 条）
- 状态枚举 `ConnectionStatus`: `closed` / `connecting` / `open` / `reconnecting`
- 消息协议 `{ order: string, msg: string, status: boolean, [key: string]: any }`：`PONG` → 心跳响应（含 `refreshFlag` 时发送 `REFRESH_TOKEN`，携带 sessionStorage 中的 `fingerprint`）；`PING` → 服务器心跳，回复 PONG；`FORCE_OFFLINE` → 强制下线；`AI` → AI 对话流式响应（`Chat.vue` 配合 markdown 渲染）；`REFRESH_TOKEN` → Token 刷新通知；`WORKFLOW_NOTIFY` → 工作流待办/审批通知（`MainLayout.vue` 处理）
- 回调注入字段: `onMessage`, `onForceLogout`, `aiAnwser`, `refreshToken`, `onWorkflowNotify`, `onOpen`, `onClose`, `onError`, `onStatusChange`

### 4. 登录流程（`src/views/login/Login.vue`）

1. 支持密码登录 / 邮箱验证码登录；密码登录需图形验证码（`/login` 获取 blob + uuid，点击刷新）
2. 获取 RSA 公钥（`/auth/getPublicKey`），`RSAUtil.encrypt(password, publicKey)`（默认 RSA-OAEP padding，Base64 输出）加密密码
3. `@fingerprintjs/fingerprintjs` 生成 `visitorId` 作为 `fingerprint` 存入 `sessionStorage`
4. 调用 `/auth/login` 获取 token，将 `Authorization`、`userInfo`（JSON）存入 `sessionStorage`
5. 「记住用户名」通过 `utils/remember.ts` 存到 localStorage（只存用户名，禁止存密码）
6. 登录前调用 `resetDynamicRoutes()`，成功后 `await ensureRoutesReady(token)` 再导航，随后建立 WebSocket 连接
7. 忘记密码入口 `/forgotPassword`（邮箱验证码 + 重置密码）

### 5. 主题 / 暗色模式（`src/composables/useTheme.ts`）

- 模块级单例，状态 `theme: 'light' | 'dark'`，持久化到 localStorage key `radish-theme`；未设置时跟随系统 `prefers-color-scheme`
- DOM 落地: `<html>` 切换 `.dark` 类、`data-theme` 属性与 `style.colorScheme`；`main.ts` 挂载前调用 `initTheme()` 防止首屏闪烁
- Element Plus 暗色变量与全站设计令牌（`src/assets/styles/theme.css`，`--radish-*`）配合；`theme.css` 是视觉令牌唯一来源，需在 Element Plus 样式之后引入
- 认证页（`/login` `/register` `/forgotPassword`）强制亮色：`router.afterEach` 调用 `syncRouteTheme()`，离开后恢复用户偏好；`MainLayout` 顶栏提供切换按钮

### 6. 文件上传（`src/composables/useUploadTasks.ts`）

全局模块级单例队列，`FileUpload.vue` 只唤起选择器，`UploadTaskPanel.vue` 常驻 `MainLayout` 顶栏与拖拽区：

- 流程: 全量 MD5（Worker，占进度 20%）→ 秒传检查（`getFileByMd5Api`）→ 小文件直传（`<= 5MB`，`uploadFileApi`）或分片上传（断点续传查询 `getUploadProgressApi` → `uploadChunkApi` → 合并 `mergeChunkApi`（占进度 80%））
- 并发与重试: 同时 3 个文件、单文件 4 个分片并发；分片失败指数退避重试 3 次；`AbortController` 取消并调用 `cancelChunkApi` 清理服务端分片（服务端 TTL 兜底）
- 限制: 单文件最大 2GB（与后端 `radish.upload.max-total-file-size`、nginx 配置一致），单次最多 100 个，空文件拒绝；相同 `name|size|lastModified` 去重
- 任务状态: `queued` / `hashing` / `checking` / `uploading` / `merging` / `done` / `failed` / `cancelled`
- 所有任务结束且有成功上传时递增 `successVersion`，文件列表页据此刷新；登出/强制下线时调用 `resetUploadTasks()` 清空队列

### 7. 列表页与页面骨架（`src/components/layout/ListPage.vue`）

- 系统管理类列表页统一使用 `ListPage`：头部（`title` / `#prefix` / `#actions`）+ 搜索区（`#search`）+ 表格区（默认插槽）+ 分页（`#footer`），可选左侧面板 `#aside`
- 约定: 表格统一写 `height="100%"`，由 `ListPage` 用 flex 撑满剩余空间，禁止写 `calc(100vh - 325px)` 之类魔法数字
- 加载态使用 `skeleton/` 下的 `TableSkeleton` / `ListSkeleton` / `MessageSkeleton`（`ListPage` 已内置 `TableSkeleton`）

### 8. 工作流模块

后端是自研流程引擎（无 warm-flow）：
- 待办/已办/我发起的（`Todo.vue` / `Done.vue` / `MyStart.vue`）: 调用 `api/workflow.ts`（`/workflow/getTodos` 等），支持审批、转办、驳回、流程跟踪（`TraceDrawer.vue`）
- 流程定义（`ProcessDefinition.vue`）: 调用 `api/process.ts`（`/workflow/process/*`），支持新增/编辑/启停/发布/取消发布/复制/导入导出 JSON；`wf_process` 为业务侧事实源
- 设计器（`Designer.vue`）: **自研** SVG 拖拽画布（BPMN 图形风格：事件圆 / 任务圆角矩形 / 网关菱形，零第三方图库），左侧流程目录 + 节点面板 + 画布 + 属性面板，支持配置办理人、监听器（`FlowListenerEditor.vue`）、保存为新版本草稿（`/workflow/process/designerSave`）；监听器编辑在 `components/FlowListenerEditor.vue`，办理人级联下拉用 `GET /workflow/process/roleUsers`；不要另造设计器——扩展这个自研设计器
- WebSocket `WORKFLOW_NOTIFY` 在 `MainLayout.vue` 中处理，用于实时通知

### 9. 系统监控与 Redis 监控

- `Actuator.vue`: 指标卡片 + 资源使用率 + ECharts 趋势图（Tab 切换时懒加载/销毁实例）+ 时间范围选择，后端返回 20~200 个 LTTB 降采样点；支持服务与实例维度切换（`api/actuator.ts` 增加 `service` / `instance` 参数，`types/actuator.ts` 的 `MetricOverviewVO` 增加 `serviceName` / `instanceId`）
- `RedisMonitor.vue`: 只读，展示 key 总数、内存占用、命中率等，按业务前缀分组、SCAN 分页查询 key、查看单个 key 详情（敏感值脱敏）（`api/redis.ts`: `/redis/overview` `/redis/groups` `/redis/keys` `/redis/value`）

### 10. UI 布局与约定

- 顶栏: 系统名 + 主题切换 + 上传入口（进行中任务红点）+ 消息图标 + 首页按钮 + 用户头像/下拉菜单
- 侧边栏: 可折叠菜单（ElMenu）；主体: 多标签页（`ModuleTabs`）+ 路由视图
- 全局使用 Element Plus small 尺寸（`app.use(ElementPlus, { size: 'small' })`）；全局图标已在 `main.ts` 全量注册
- 视觉令牌唯一来源 `theme.css`；界面打磨/动效/排版请使用对应 skill

## Vite 代理配置（`vite.config.ts`）

| 前缀 | 目标 | 说明 |
| --- | --- | --- |
| `/api` | `http://127.0.0.1:8080` | 去掉 `/api` 前缀，转发到网关 |
| `/ws` | `ws://127.0.0.1:8080` | WebSocket，经网关代理到 `radish-websocket` |
| `/download` | `http://192.168.226.130:9000` | 去掉 `/download` 前缀（MinIO） |

均开启 `xfwd: true` 透传真实客户端 IP。

## 前后端约定

- **认证方式**: 无状态 UUID Token（Redis 存储），存于 `sessionStorage`（非 localStorage）；`Bearer` 头携带
- **认证错误码**: 10003（未登录）、10005（Token 过期）、10006（无权限）
- **响应结构**: `{ timestamp, code, msg, data, extra? }`，`code === 10000` 成功；分页 `PaginatedData` 对应后端 `PageVO`（`records` / `total`）
- **密码加密**: 登录密码用 RSA 公钥加密（前端 `RSAUtil`，默认 RSA-OAEP）
- **密钥管理**: 后端支持 RSA/AES 密钥对生成，前端 `SecretKey.vue` 展示与生成
- **指纹识别**: `@fingerprintjs/fingerprintjs` 生成 `visitorId`，存于 sessionStorage 的 `fingerprint`
- **后端路径前缀**: `src/api/*.ts` 请求路径带 `/system` 前缀，经网关 `StripPrefix=1` 剥离后转发到后端 Controller 原路径
