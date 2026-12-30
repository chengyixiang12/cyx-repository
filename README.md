# Cyx Repository - imba-radish

基于 **Spring Boot 4.0.7 + Java 21（虚拟线程）+ Vue 3 / TypeScript** 的全栈后台管理系统。后端采用多模块 Maven 架构，集成权限控制、WebSocket 实时通信、AI 流式对话（含 Function Calling 与上下文摘要压缩）、**自研工作流引擎**、系统监控（指标采样 + LTTB 自适应降采样 + Redis 只读监控）、断点续传、Spring Event 事件驱动、滑块验证码、运行时品牌配置与暗色模式等能力。

## 🌐 项目地址

- GitHub: [https://github.com/chengyixiang12/cyx-repository/tree/for-update](https://github.com/chengyixiang12/cyx-repository/tree/for-update)

## 🛠️ 技术栈

### 后端技术栈

| 技术 | 版本 | 说明 |
| :--- | :--- | :--- |
| Java | 21 | 编程语言（开启虚拟线程 `spring.threads.virtual.enabled=true`） |
| Spring Boot | 4.0.7 | 应用框架（Jackson 3，WebMVC + WebFlux） |
| Maven 多模块 | - | `radish-common`（公共库）+ `radish-monolithic`（可执行单体，端口 8081） |
| Spring Security | 7.x | 安全框架（无状态 Token 认证） |
| MyBatis Plus | 3.5.16 | ORM 框架（`id-type: assign_id`） |
| dynamic-datasource | 4.3.1 | 动态数据源（MySQL 主库；PostgreSQL 从库仅 dev 预留） |
| MySQL Driver | 9.3.0 | 主库驱动 |
| PostgreSQL Driver | 42.7.10 | 从库驱动 |
| Redis | 7.x | 缓存（Spring Cache）、Token 存储、限流滑动窗口、验证码、心跳状态、分布式锁 |
| Spring Event | 内置 | 事件驱动（邮件 / 审计日志 / 工作流通知），**已移除 RabbitMQ** |
| MinIO | 8.6.0 | 对象存储（文件与头像桶） |
| Flyway | 11.x（Boot 管理） | 数据库版本迁移；当前仅保留 `V1__init_database.sql` 基线快照，dev/prod 默认关闭自动执行 |
| Spring AI | 2.0.0 | DeepSeek 流式对话、Function Calling、上下文压缩 |
| **自研工作流引擎** | - | `com.soft.sys.workflow.self`，无外部流程引擎依赖；DSL 与契约位于 `radish-common` 的 `com.soft.common.workflow` |
| Quartz | Boot 管理 | 定时任务（内存 JobStore，线程数 5） |
| Spring Batch | Boot 管理 | 批处理基础依赖 |
| Spring Modulith | 1.4.9 | 模块化扩展（高德天气第三方 API 封装） |
| Spring Mail | Boot 管理 | 邮箱验证码与通知（SMTP） |
| Knife4j / SpringDoc | 4.6.0 | 接口文档（仅开发环境启用） |
| EasyExcel / POI | 4.0.3 / 5.4.1 | Excel 导入导出 |
| Hutool / Fastjson2 / OkHttp | 5.8.43 / 2.0.53 / 4.12.0 | 通用工具 / JSON / HTTP |
| Tika / UserAgentUtils / Jansi | 3.2.3 / 1.21 / 2.4.0 | 文件类型识别 / UA 解析 / 控制台彩色日志 |

### 前端技术栈

| 技术 | 版本 | 说明 |
| :--- | :--- | :--- |
| Vue | 3.x | 前端框架（Composition API + `<script setup lang="ts">`） |
| TypeScript | 5.6.x | 类型安全 |
| Vite | 5.4.x | 构建工具（开发端口 5147，监听 `0.0.0.0`） |
| Element Plus | 2.9.x | UI 组件库（中文语言包、全局 small 尺寸、图标全量注册） |
| Vue Router | 4.4.x | 动态路由（后端菜单驱动） |
| ECharts | 6.0.x | 图表库（趋势图使用 LTTB 降采样数据） |
| Axios | 1.7.x | HTTP 客户端（`src/utils/http.ts` 统一封装） |
| markdown-it / vue3-markdown-it | 14.x / 1.x | AI 回答 Markdown 渲染（`github-markdown-css`） |
| node-forge / crypto-js / @fingerprintjs/fingerprintjs | 1.3.1 / 4.2.0 / 4.6.2 | RSA-OAEP 加密 / 通用加密 / 设备指纹 |
| spark-md5 / streamsaver / dayjs / shortid / uuid | - | Web Worker 全量 MD5 / 流式下载 / 日期 / 短 ID / UUID |
| ESLint / Stylelint / Prettier | 10 / 18 / 3 | 代码规范与格式化 |

> 前端不引入 Pinia/Vuex，跨组件共享状态使用模块级单例 composable：`useTheme`、`useAvatar`、`useUploadTasks`。

## ✨ 功能特性

### 系统管理
- **用户管理**：用户列表、新增、编辑、删除、角色分配、个人中心
- **角色管理**：角色列表、菜单权限与功能权限配置
- **权限管理**：权限定义、资源控制（`@PreAuthorize("@cps.hasPermission('...')")`）
- **部门管理**：部门树结构管理
- **菜单管理**：动态菜单与**模块顶栏菜单**配置（后端驱动前端路由与多标签页）
- **密钥管理**：RSA 密钥对管理（登录密码解密，列表脱敏展示，按用途区分密钥类型）；快照不内置密钥，启动时若无可用登录密钥则自动生成 RSA 密钥
- **公告管理**：公告增删改、草稿/发布/撤回，登录页展示登录公告
- **行政区管理**：行政区划树维护、导入、查询
- **运行时品牌与系统设置**：`sys_config` 表驱动的运行时配置，支持系统名称、Logo 标识字、品牌标语、页脚版权、登录欢迎语等免重新构建即时生效；公开配置经 `/systemConfig/public` 下发
- **注册 / 忘记密码**：多步骤注册、邮箱验证码找回密码

### 数据管理
- **字典管理**：字典类型、字典数据分开维护
- **文件管理**：文件夹树、文件移动/重命名、上传、下载、预览、删除（MinIO）
- **断点续传**：基于 `ChunkStorage` 的用户级分片目录（`${tmp.path}/upload-chunks/{userId}/{md5}`），`.part` 原子落盘、进度校验、合并；Web Worker 计算全量 MD5 支持秒传；`ChunkCleanupJob` 每小时回收超时孤儿分片（默认 TTL 24h）
- **在线磁盘**：个人文件存储空间（MinIO，统一在文件管理中维护）

### 首页工作台
- **个人数据概览**：仅返回当前登录人数据（`SecurityUtil.getUserInfo()` 强制过滤，管理员也不跨用户）
- **最近登录记录**：当前用户最近 5 次登录
- **最近 AI 对话**：当前用户最近 5 条对话，可快速回溯

### 系统监控
- **实时指标**：CPU、堆/非堆内存、线程、磁盘、运行时间；`MetricCollector` 每 30 秒采样资源与应用指标（QPS、P95、错误率、GC 停顿、连接池等待）写入 `sys_metric_sample`，`MetricSnapshotHolder` 提供内存快照供总览接口直读
- **指标聚合**：`MetricRollupJob` 每 5 分钟重算 5 分钟桶、每小时重算 1 小时桶；保留策略为原始样本 3 天、5 分钟聚合 30 天、1 小时聚合 1 年
- **组件健康**：`HealthProbe` 每 60 秒探测 db / redis / diskSpace / ssl，状态与变更日志分别持久化（未注册项标 `DISABLED`）
- **趋势图表**：LTTB 自适应降采样（时间范围 15m / 1h / 6h / 1d / 7d / 30d，20~200 点）
- **Redis 缓存监控**：全程只读、`SCAN` 游标遍历（禁用 `KEYS`）、扫描与预览上限、敏感值脱敏，前缀分组与中文含义由 `RedisKeyPrefix` 枚举统一维护
- **操作日志**：AOP 自动记录操作行为（`@SysLog`，支持日志详情）；登录日志由 `LoginLogFilter` 脱敏记录
- **定时任务**：Quartz 任务管理与执行记录（任务 / 记录分开维护）

### 消息通信
- **实时聊天**：WebSocket 即时通讯（注册模式命令分发）
- **消息推送**：系统通知、强制下线、Token 刷新通知、**工作流待办通知（`WORKFLOW_NOTIFY`）**
- **文件传输**：WebSocket 在线文件传输（开始 / 传输 / 续传 / 结束）
- **多设备与互踢**：`DeviceTypeEnum`（`web` / `app` / `mini-program`），不同设备类型可同时在线，同类型新登录踢掉旧会话
- **心跳保活**：服务端每 15 秒经虚拟线程发送 PING，客户端回 PONG 清除 Redis 占位标记（40 秒超时判定失联）；前端自动重连（首次立即、后续 30s，最多 5 次）+ 断线消息队列（上限 100 条）

### AI 功能
- **AI 对话**：DeepSeek 模型，基于 WebSocket 的**流式输出**（60ms 按 token 攒批推送，减少帧频率，异常 `retry(10)`）
- **上下文记忆**：按会话保留最近 N 轮原文（默认 7 轮，1 轮 = 用户 1 条 + AI 1 条，可配置 `spring.ai.max-context-num`）
- **上下文压缩**：被挤出保留窗口的旧消息累积到阈值后异步压缩成摘要，写回 `sys_dialogue.context_summary`，下次请求随 system prompt 以不可信背景内容方式送入模型，历史消息不删除；同会话用 `ReentrantLock` 串行化压缩
- **Function Calling**：`ThirdInterface` 注册高德天气查询、民政部行政区划编码查询工具，模型按需调用
- **对话管理**：会话与消息明细分表存储，支持回答历史回溯与 Markdown 渲染
- **可靠性**：流式响应失败重试，异常仅下发错误提示、不落库

### 工作流（自研引擎）
- **流程目录与版本化定义**：`wf_process` 为业务流程目录唯一来源，`wf_flow_definition` 按版本存储整份 DSL JSON（草稿 / 已发布 / 失效），`wf_engine_runtime` 保存运行时游标与变量；`wf_instance` / `wf_task` / `wf_record` 为业务事实来源
- **节点语义**：`start` / `approval` / `condition` / `countersign`（会签，按 `approveRatio` 推进）/ `orSign`（或签，任一人通过即推进并作废其余待办）/ `parallel`（入度 > 1 为汇聚点，按 `__joinArrivals` 凑齐入边）/ `end`
- **办理人解析**：`AssigneeResolver` 支持 `user:{id}`、`role:{code}`、`deptLeader`、`initiator`；发布时校验任务节点均已配置办理人
- **条件与监听器**：条件边由安全极简表达式求值器 `FlowExpressionEvaluator` 计算（仅「变量 比较符 字面量」+ `&&`/`||`，不使用脚本引擎）；`FlowEventListenerInvoker` 支持 `node_enter` / `node_leave` / `edge_taken` 三类 Bean 方法回调
- **可视化设计器**：前端自研 SVG 拖拽画布（BPMN 图形风格，零第三方图库），支持节点/连线属性、办理人、监听器编辑、保存为新版本草稿、导入导出 JSON
- **流程办理**：待办 / 已办 / 我发起的，支持审批、转办、驳回（回退到指定或最近已走任务节点）、流程跟踪；WebSocket 实时推送待办通知

### 安全特性
- 无状态 Token 认证（Redis 存储，可配置过期时间，dev 60000s / prod 600s）
- **滑块验证码**：密码登录必过，缺口坐标只存 Redis 不下发前端，校验与登录均一次性消费；背景图支持自定义目录（`radish.graphics.slider-image-dir`），无图时代码生成；邮箱验证码登录走邮箱验证码
- RSA 非对称加密传输（密钥对由 `sys_secret_key` 表管理）+ BCrypt 密码存储
- 邮箱验证码注册 / 找回密码，验证码过期控制
- 接口访问频率限制（`RateLimitFilter` + Redis 滑动窗口）、`@AccessControl` 接口访问控制
- 并发登录控制（同设备类型 WebSocket 强制旧会话下线，应用关闭时优雅关闭所有会话）
- 细粒度权限控制（`CustomPermissionService` + `@PreAuthorize`）、分布式锁（`@SysLock`）、AOP 操作审计（`@SysLog`）
- 客户端真实 IP 解析（Tomcat `RemoteIpValve` 读取 `X-Forwarded-For`，Vite 代理 `xfwd: true`）
- 前端设备指纹（FingerprintJS）+ 浏览器本地会话（sessionStorage，仅「记住用户名」写 localStorage）

### 界面体验
- **亮/暗主题**：`useTheme` 单例 + `theme.css` 设计令牌（`--radish-*`），跟随系统偏好并持久化；认证页强制亮色；`main.ts` 挂载前初始化防首屏闪烁
- **布局**：可折叠侧边栏 + 模块顶栏菜单 + 多标签页（`ModuleTabs`）+ 全局上传任务面板
- **统一骨架**：`ListPage` 列表页骨架 + `TableSkeleton` / `ListSkeleton` / `MessageSkeleton` 加载态

## 📁 项目结构

```
cyx-repository/
├── imba-radish/                          # 后端：多模块 Maven 工程
│   ├── pom.xml                           # 父 POM（依赖版本 BOM + pluginManagement）
│   ├── radish-common/                    # 公共库模块（不打包可执行）
│   │   └── src/main/java/com/soft/common/
│   │       ├── annotation/               # @SysLog / @SysLock / @AccessControl / @LogIgnore
│   │       ├── constants/                # Base / Redis 相关 / Token / WebSocket / Dict / Regex / Ip / Announcement / SystemConfig
│   │       ├── enums/                    # ResultEnum / LogModuleEnum / KeyTypeEnum / RedisKeyPrefix / 工作流状态枚举
│   │       ├── exception/                # GlobalException
│   │       ├── handle/                   # GlobalExceptionHandler（EnvLoaderHandler 已停用，改用 Spring config import）
│   │       ├── model/ctf/                # MenuTree
│   │       ├── resultapi/                # 统一响应 R<T>
│   │       ├── utils/                    # AESUtil / RSAUtil / HttpUtil / CommonUtil / ResponseUtil / TreeCascadeUtil
│   │       └── workflow/                 # 共享工作流契约、DSL 模型与监听器接口
│   ├── radish-monolithic/                # 可执行单体模块（当前承载全部业务，端口 8081）
│   │   ├── src/main/java/com/soft/
│   │   │   ├── ImbaRadishApplication.java
│   │   │   ├── sys/
│   │   │   │   ├── controller/           # REST 控制器（24 个）
│   │   │   │   ├── service/impl/         # 业务逻辑层（26 个实现，含 Security UserDetails）
│   │   │   │   ├── mapper/ entity/       # MyBatis Plus 映射器（29 个）与实体（31 个）
│   │   │   │   ├── event/                # Spring Event：Email / SysLog / Workflow 发布器与监听器
│   │   │   │   ├── workflow/             # 自研引擎（self/）、监听器 invoker、WorkflowEngine 接口
│   │   │   │   ├── monitor/              # MetricCollector / HealthProbe / Rollup / Aggregate
│   │   │   │   ├── websocket/            # WebSocket 子系统（注册模式，含 handler/session/registry）
│   │   │   │   ├── core/                 # conf / filter / aspect / handle / listener / permission / captcha
│   │   │   │   ├── quartz/ async/ schedule/ file/   # 定时 / 异步 / 调度 / 分片存储
│   │   │   │   ├── properties/           # 配置属性绑定（radish.* / websocket.* / rate-limit.*）
│   │   │   │   └── utils/                # SecurityUtil / MinioUtil
│   │   │   └── module/                   # Spring Modulith 模块（高德天气 ThirdInterface + TestController）
│   │   └── src/main/resources/
│   │       ├── mapper/sys/               # MyBatis XML 映射（24 个）
│   │       ├── db/migration/             # 仅 V1__init_database.sql（基线快照 + 种子数据）
│   │       ├── captcha-images/           # 滑块验证码背景图素材
│   │       ├── flow/default.json         # 默认流程 DSL 模板
│   │       ├── logback-spring.xml
│   │       └── application*.yml          # 配置文件
│   ├── CLAUDE.md                         # 后端 AI 辅助开发指南
│   ├── Dockerfile                        # 容器化构建
│   ├── script/start.sh                   # 优雅启停脚本
│   ├── .env                              # 敏感配置（已 gitignore）
│   └── target/                           # 构建产物（jar 位于各模块下）
│
├── imba-radish-ui/                       # 前端 Vue 项目
│   ├── src/
│   │   ├── api/ types/                   # 按业务模块拆分的 API 与 TypeScript 类型（26 个 API 模块）
│   │   ├── views/
│   │   │   ├── Dashboard.vue             # 首页工作台
│   │   │   ├── login/ register/          # 登录（滑块/邮箱验证码）/ 忘记密码 / 多步注册
│   │   │   ├── chat/                     # AI 对话 + 回答历史
│   │   │   ├── system/                   # 用户/角色/菜单/部门/权限/字典/文件/日志/监控/Redis/任务/密钥/公告/行政区/系统设置/个人中心
│   │   │   │   └── workflow/             # 流程定义、自研设计器、待办/已办/我发起的
│   │   │   └── error/                    # 404
│   │   ├── layouts/ components/          # 主布局 / 模块菜单 / 多标签页 / 上传面板 / 滑块验证码 / 列表骨架
│   │   ├── composables/                  # useTheme / useAvatar / useUploadTasks
│   │   ├── router/                       # 静态路由 + 后端菜单驱动动态路由
│   │   ├── utils/ workers/               # http / websocket(Manager) / rsa / filemd5 / download / MD5 Worker
│   │   ├── config/                       # app.ts（运行时品牌）/ systemConfig.ts / global-config.ts
│   │   └── assets/styles/theme.css       # 主题令牌（亮暗色统一样式变量）
│   ├── vite.config.ts                    # 代理配置（/api、/ws、/download）
│   ├── CLAUDE.md                         # 前端 AI 辅助开发指南
│   ├── README.md                         # 前端说明
│   └── package.json                      # npm 依赖与脚本
│
├── LICENSE                               # MIT 许可证
└── README.md                             # 项目说明文档
```

> **架构演进**：后端已从单体演进为多模块结构，`radish-common` 提供公共基础件与工作流契约，`radish-monolithic` 承载全部业务并可独立运行；后续可按业务边界继续从单体拆分。工作流引擎已完全自研，不再依赖 Warm-Flow / Flowable；通知改为 Spring Event，不再依赖 RabbitMQ。

## 🚀 快速开始

### 环境要求
- JDK 21+
- Maven 3.6.3+（Spring Boot 4 最低要求；多模块构建建议 3.9.x）
- Node.js 20+
- MySQL 8.0+
- Redis 7.x
- PostgreSQL 16+（可选，仅 dev 预留从库配置）
- MinIO 8.0+（可选，文件存储）
- SMTP 邮箱（可选，验证码 / 通知邮件）
- 高德地图 API Key（可选，天气 Function Calling）

### 后端启动

1. **配置环境变量**

   `.env` 位于**启动进程的工作目录**（默认 `imba-radish/` 根目录，已 gitignore）。当前通过 `application.yml` 的 `spring.config.import: optional:file:.env[.properties]` 加载，`.env` 为**可选**；原 `EnvLoaderHandler` 已注释停用，不再因文件缺失而终止启动。

   ```env
   # 数据源（主库 MySQL；从库仅 dev 配置且当前注释）
   DATASOURCE_URL_MYSQL_MASTER=jdbc:mysql://localhost:3306/radish?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai
   DATASOURCE_USERNAME_MYSQL_MASTER=root
   DATASOURCE_PASSWORD_MYSQL_MASTER=your_password
   DATASOURCE_URL_MYSQL_SLAVE=jdbc:postgresql://localhost:5432/radish
   DATASOURCE_USERNAME_MYSQL_SLAVE=postgres
   DATASOURCE_PASSWORD_MYSQL_SLAVE=your_password

   # Redis
   REDIS_HOST=localhost
   REDIS_PORT=6379
   REDIS_PASSWORD=

   # MinIO
   MINIO_URL=http://localhost:9000
   MINIO_ACCESS_KEY=your_key
   MINIO_SECRET_KEY=your_secret
   MINIO_DEFAULT_BUCKET=radish
   MINIO_AVATAR_BUCKET=radish-avatar

   # DeepSeek AI
   DEEPSEEK_API_KEY=your_key
   DEEPSEEK_BASE_URL=https://api.deepseek.com
   DEEPSEEK_MODEL=deepseek-chat

   # 邮件（验证码 / 通知）
   EMAIL_USERNAME=your@qq.com
   EMAIL_PASSWORD=your_smtp_token

   # 高德地图（天气 Function Calling）
   GAO_DE_API_KEY=your_key
   ```

2. **构建与运行**（在 `imba-radish/` 根目录执行）

   ```bash
   # 全量构建（父 POM 的 surefire 配置默认跳过测试）
   mvn clean package

   # 只构建单体模块及其依赖
   mvn -pl radish-monolithic -am clean package

   # 开发模式启动（dev profile 默认）
   mvn -pl radish-monolithic spring-boot:run

   # 生产模式运行 fat jar
   java -jar radish-monolithic/target/radish-monolithic-1.0-SNAPSHOT.jar --spring.profiles.active=prod
   ```

   后端默认绑定端口 **8081**。

   > 若需运行单测：父 POM 的 `maven-surefire-plugin` 写死 `<skipTests>true</skipTests>`，命令行 `-DskipTests=false` 不生效，需先临时移除该配置，再执行 `mvn test -Dtest=SelfEngineLogicTest -DfailIfNoTests=false`。现有测试：`AESTest`、`SelfEngineLogicTest`、`CommonUtilTest`。

### 前端启动

```bash
cd imba-radish-ui
npm install
npm run dev        # 开发服务器，端口 5147
npm run build      # 生产构建
npm run preview    # 预览生产构建
npm run typecheck  # vue-tsc 类型检查
npm run lint       # Stylelint + ESLint 检查
npm run lint:fix   # 自动修复 stylelint / eslint 问题
npm run format     # Prettier 格式化
```

前端 `.env` 中的 `VITE_APP_NAME=萝卜系统` 为构建期品牌名默认值；运行时可通过「系统设置」页覆盖，无需重新构建。

### 访问地址
- 前端页面: `http://localhost:5147`
- 后端 API: `http://localhost:8081`
- Knife4j 接口文档: `http://localhost:8081/doc.html`（仅开发环境启用）

前端开发代理（见 `vite.config.ts`，均开启 `xfwd: true` 透传真实客户端 IP）：`/api` → `http://127.0.0.1:8081`（移除前缀）、`/ws` → `ws://127.0.0.1:8081`、`/download` → MinIO 地址（移除前缀）。

## 🔧 配置说明

### 配置分层

| 配置来源 | 说明 | 优先级 |
| :--- | :--- | :--- |
| `.env` | 敏感配置（数据库密码、API Key 等）| 最高（`spring.config.import: optional:file:.env[.properties]`） |
| `application.yml` | 应用框架配置（端口、AI、MyBatis、MinIO、高德、限流等）| 中 |
| `application-dev.yml` | 开发环境覆盖 | 开发时使用 |
| `application-prod.yml` | 生产环境覆盖 | 生产时使用 |

### 关键配置项

| 前缀 | 说明 |
| :--- | :--- |
| `spring.ai.*` | DeepSeek 模型、api-key、上下文轮数（`max-context-num`）与摘要压缩（`summary-enabled` / `summary-trigger-count` / `summary-batch-size` / `summary-max-chars`） |
| `spring.threads.virtual.*` | 虚拟线程开关；`spring.task.scheduling.pool.size: 4` |
| `spring.config.import` | 可选加载工作目录下的 `.env` |
| `radish.captcha.*` | 邮件验证码主题与过期时间（300s） |
| `radish.graphics.*` | 图形/滑块验证码过期时间（60s）、滑块背景图目录（`classpath:captcha-images`） |
| `radish.token.expire-time` | Token 过期时间（dev 60000s / prod 600s） |
| `radish.lock.*` | 分布式锁过期、重试次数与间隔 |
| `radish.workflow.*` | 工作流通知邮件主题与开关 |
| `radish.upload.*` | 单文件上限（2GB）、分片 TTL（24h）、清理间隔与遗留分片清理 |
| `radish.log.*` | 操作日志开关与存放位置 |
| `websocket.allowed-origins` | WebSocket 允许的来源域名（dev `*` / prod `imba-radish.top`） |
| `rate-limit.*` | 接口速率限制（Redis 滑动窗口，dev 50/s、prod 20/s，`/file/uploadChunk` 豁免） |
| `minio.*` | 对象存储连接、默认桶与签名过期 |
| `geo.gao-de.api-key` | 高德天气 API Key |
| `web-client.*` | WebClient 超时与连接池 |
| `spring.security.permit.url` | 鉴权白名单 URL |
| `management.metrics.*` | Actuator 端点暴露与 `http.server.requests` 直方图桶（用于 P95 计算） |
| `tmp.path` | 临时上传与分片目录 |

### 环境差异

| 配置项 | 开发环境 | 生产环境 |
| :--- | :--- | :--- |
| 数据库从库 | 配置存在（当前注释） | 不启用 |
| Redis DB | 15 | 14 |
| Knife4j / SpringDoc | 启用 | 禁用 |
| WebSocket 来源 | `*` | `imba-radish.top` |
| Token 过期时间 | 60000s | 600s |
| 限流阈值 | 50 次/秒 | 20 次/秒 |
| 临时路径 | `E:/project/java/cyx/tmp` | `/tmp` |
| Mapper SQL 日志 | DEBUG | DEBUG（root 为 INFO） |

## 🗄️ 数据库与迁移

- **数据源**：MySQL 主库（master）+ `dynamic-datasource`；PostgreSQL 从库仅在 dev 配置中预留且当前注释，prod 仅 master。
- **Flyway**：迁移目录 `radish-monolithic/src/main/resources/db/migration/` 当前仅保留单一基线快照 `V1__init_database.sql`，以线上库为准导出，可重复执行（`CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`）：
  - **DDL**：31 张业务表（25 张 `sys_*` + 6 张 `wf_*`），含 `sys_config`（系统配置）、`sys_region`（行政区划）与 `sys_menu.type`（`char(1)`，与前端 `menu_type` 字典一致）；不含 Flyway 内部表 `flyway_schema_history`。
  - **种子数据**：15 张表共 304 行——`sys_config`、`sys_dict_type`、`sys_dict_data`、`sys_dept`、`sys_role`、`sys_menu`、`sys_permission`、`sys_user`、`sys_user_role`、`sys_role_menu`、`sys_role_permission`、`sys_folder`、`sys_schedule_job`、`wf_process`、`wf_flow_definition`。
  - **仅 DDL 不导出数据**：`sys_region`（3647 行）、4 张监控表（`sys_metric_sample` / `sys_metric_rollup` / `sys_component_status` / `sys_component_health_log`）、`sys_log` / `sys_schedule_record`、`sys_file`、`sys_dialogue` / `sys_dialogue_details`、工作流运行态 4 张表、`sys_announcement`、`sys_secret_key`。
- **登录密钥自动初始化**：`sys_secret_key` 不再内置真实私钥，避免密钥进入仓库。`LoginSecretKeyInitializer` 在每次启动时按登录取密钥的同等条件（启用、登录密码用途、RSA 类型、公私钥非空）检查，缺失时由 `SecretKeyService.ensureLoginKeyExists()` 自动生成一枚 RSA 密钥，并停用同用途旧启用密钥、清空缓存；`SystemConfigInitializer` 同样负责启动补齐 `sys_config` 的品牌基础数据。
- **逻辑删除已停用**：`BaseEntity.delFlag` 仅保留兼容历史数据，插入恒为 0，不参与查询条件。
- **⚠️ 部署注意事项**：
  1. `application-dev.yml` 与 `application-prod.yml` 中均为 `spring.flyway.enabled: false`，启动时**不会自动执行迁移**，schema 需另行手工同步（脚本幂等，可直接执行）。
  2. `sys_user` 种子数据包含 2 个内置账号（`admin`、`radish`）的 BCrypt 密码哈希与邮箱（哈希不可逆，邮箱不视为敏感信息）；`sys_config` 种子为品牌默认值，运行时可在「系统设置」页覆盖。

## 🐳 Docker 部署

```bash
cd imba-radish
mvn clean package                                  # 先构建 fat JAR
docker build -t imba-radish .
```

`Dockerfile` 基于 `eclipse-temurin:21-jre-jammy`，安装验证码字体渲染依赖（`libfreetype6`、`fontconfig`），将 `application.yml` / `application-prod.yml` 外化到 `/app/config/`，复制 `radish-monolithic/target/radish-monolithic-1.0-SNAPSHOT.jar` 为 `/app/app.jar`，JVM 参数采用 G1GC、堆 256m、Metaspace 256m，暴露 8081 端口，默认以 `prod` profile 启动。另有 `script/start.sh <jar 路径>` 提供优雅启停管理（`kill -15` 等待最多 30 秒，超时 `kill -9`，PID 写入 `app.pid`）。

## 🔌 WebSocket 架构

采用**注册模式**实现命令分发，新增命令无需修改路由代码：

```
WebSocketInterceptor (握手鉴权 / 来源校验 / deviceType)
  → WebSocketHandler (按 WebSocketOrderEnum 路由)
    → WebSocketConcreteRegistry (@PostConstruct 自动扫描)
      → WebSocketConcreteHolder (命令 → 处理器映射)
        → WebSocketConcreteHandler<T> (具体业务处理)
```

**指令集**（`WebSocketOrderEnum`）：`FORCE_OFFLINE`、`PUSH_MESSAGE`、`PING`、`PONG`、`FILE_TRANSFER_START`、`FILE_TRANSFER`、`FILE_TRANSFER_CONTINUE`、`FILE_TRANSFER_OVER`、`FILES_TRANSFER`、`AI`、`WORKFLOW_NOTIFY`、`REFRESH_TOKEN`。

- `FORCE_OFFLINE` 与 `WORKFLOW_NOTIFY` 仅服务端下发，客户端上行会被 `WebSocketHandler` 拒绝。
- **扩展方式**：实现 `WebSocketConcreteHandler<T>` → 注册 `WebSocketOrderEnum` → 自动发现。

### 会话与心跳
- `WebSocketSessionManager` 按 `userId:deviceType` 缓存会话；`DeviceTypeEnum` 区分 `web` / `app` / `mini-program`，不同设备类型并存、同类型互斥（`ForceOfflineService.kick`）
- `WebSocketHeardHeatTimer` 每 15 秒经 `SendPingAsync`（`@Async` + 虚拟线程）向所有会话发 PING，并在 Redis `PING_STATUS` 写入 40 秒占位标记；客户端回 PONG 清除标记，超时未回复则移除会话。`PongHandler` 在 token 剩余 TTL < 60s 时返回 `refreshFlag` 提示刷新
- 前端 `WebsocketManager` 支持自动重连（首次立即、后续 30s，最多 5 次，重连 1 次后仍以 1006 关闭则判定 token 失效并触发强制登出）与断线消息队列（上限 100 条）
- 应用关闭时 `ApplicationShutdownListener` 以最高优先级优雅关闭全部 WebSocket 会话

## 📡 事件驱动（Spring Event）

已移除 RabbitMQ，系统通知统一由 Spring `ApplicationEvent` 驱动：

- `EmailPublisher` 发布 `EmailDTO` → `MessageEventListener.sendCaptcha`（`@Async @EventListener`）通过 `JavaMailSender` 发送验证码邮件
- `SysLogPublisher` 发布 `LogDTO` → `MessageEventListener.saveSysLog` 异步落库（`SysLogAspect`、`LoginLogFilter` 等均通过它写日志）
- `WorkflowEventPublisher` 发布 `WorkflowEventDTO` → `WorkflowEventListener` 向接收人所有在线设备推送 `WORKFLOW_NOTIFY` WebSocket 消息，并按 `radish.workflow.email-enable` 决定是否发邮件

## 🤖 AI 对话链路

```
前端 Chat.vue (WebSocket 发送 question + dialogueId)
  → ChatHandler
      ├─ 问题入库 (SysDialogueDetails, tag=USER)
      ├─ DialogueContextService.buildSystemPrompt(): 拼接基础指令 + 历史摘要（<previous_summary> 标签包裹）
      ├─ DialogueContextService.buildMessages(): 按 dialogueId 取最近 N 轮原文（UserMessage / AssistantMessage）
      ├─ ChatClient.prompt().tools(ThirdInterface).stream()
      │     └─ doOnNext: 攒批 60ms → 分片下发 (order=AI)
      ├─ doOnComplete: 冲刷尾部 + 完整回答入库 (tag=AI)
      │     └─ compressIfNeeded(): 异步压缩被挤出窗口的旧消息，回写摘要与覆盖点
      └─ doOnError: 下发错误提示，不落库
  → 前端 markdown-it 渲染回答，AnswerHistory 回溯历史
```

- **工具调用**：`ThirdInterface`（高德天气、行政区划编码）通过 `.tools()` 注册，模型按需调用
- **上下文窗口**：`spring.ai.max-context-num` 控制保留的历史轮数（1 轮 = 用户 1 条 + AI 1 条）；SQL 先取最近 N×2 条再恢复正序，并带 `id` 二级排序避免同时间乱序
- **节流下发**：按 token 攒批（60ms）推送，完整内容仍落库，兼顾实时性与帧开销

## 🔄 自研工作流引擎

```
wf_process (业务目录/启停)
  → /workflow/process/designerSave 保存 DSL 到 wf_flow_definition (按版本)
  → /workflow/process/publish 发布（同编码旧版本置失效）
  → WorkflowController /workflow/start|approve|transfer|reject|...
      → SelfWorkflowEngine + FlowEventListenerInvoker
          → wf_engine_runtime (游标/变量) + wf_instance / wf_task / wf_record
          → WorkflowEventPublisher → WORKFLOW_NOTIFY 通知办理人
```

- **共享契约**：`radish-common` 的 `com.soft.common.workflow`（`ProcessEngineGateway`、`model` 中的 `FlowDefinition` / `FlowNode` / `FlowEdge` / `FlowListenerDef`、`listener` 中的 `FlowEventContext` / `FlowEventType` / `FlowListener`）
- **引擎实现**：`com.soft.sys.workflow.self`（`SelfWorkflowEngine`、`SelfProcessEngineGateway`、`AssigneeResolver`、`OrgResolver`、`FlowExpressionEvaluator`），默认模板 `resources/flow/default.json`
- **多人办理**：`countersign` 会签按 `approveRatio` 推进；`orSign` 或签任一人通过即推进并作废同节点其余待办；同批派发任务共享 `arrive_time` 作为轮次分组标识；驳回均为人驳回即退回
- **监听器**：三种事件 `node_enter` / `node_leave` / `edge_taken`，配置在 DSL 的节点/连线上，支持在任务事务内同步调用 Spring Bean 方法，`ignoreError` 默认 `true`，发布时校验 Bean/方法/事件可用性
- **设计器**：`imba-radish-ui/src/views/system/workflow/Designer.vue` 自研 SVG 拖拽画布（BPMN 图形风格），监听器编辑位于 `components/FlowListenerEditor.vue`

## 📊 监控与趋势降采样

监控分为两层：

1. **指标采集与持久化**：`MetricCollector` 每 30 秒对 Micrometer 累积值（`http.server.requests`、`jvm.gc.pause`）做相邻两拍差分，得到窗口 QPS / 错误率 / GC 停顿 / P95（依赖直方图桶），连同 CPU、堆/非堆、线程、连接池、磁盘写入 `SysMetricSample` 并刷新 `MetricSnapshotHolder` 内存快照；`MetricRollupJob` 按 5 分钟与 1 小时窗口聚合并清理过期数据；`MonitorAggregateService` 先删桶再插入保证幂等。
2. **趋势降采样**：CPU / 内存趋势数据经 **LTTB (Largest-Triangle-Three-Buckets)** 算法降采样后返回前端（时间范围越大点数越多，对数动态计算，下限 20 / 上限 200）。

| 时间范围 | 降采样点数 | 数据来源 |
| :--- | :--- | :--- |
| 15 分钟 / 1 小时 | 20 | 原始样本（≤120 分钟） |
| 6 小时 | ~83 | 5 分钟聚合 |
| 1 天 | ~131 | 5 分钟聚合（≤2 天） |
| 7 天 | ~200 | 1 小时聚合 |
| 30 天 | ≤200 | 1 小时聚合 |

- 降采样在 Service 层透明完成，Controller 直接调用 `listXxxTrend(startTime, endTime)`
- 对外接口：`/actuator/overview`（读内存快照）、`/actuator/trend`（`range`）、`/actuator/components`（当前状态 + 最近 20 条变更）；指标 key 见 `MonitorServiceImpl.METRICS`
- Redis 监控（`SysRedisController` `/redis/*`）：只读、`SCAN` 分页、前缀分组、敏感值脱敏

## 🔐 登录与安全链路

```
密码登录：滑块验证码校验（一次性标记） → RSA-OAEP 加密密码 → /auth/login
  → RSA 私钥解密 → BCrypt 比对 → 生成 Token 存 Redis
  → 记录设备 token / 客户端指纹 → 同设备类型旧会话强制下线
  → 建立 WebSocket（携带 token 与 deviceType）
```

- 邮箱验证码登录 / 注册 / 忘记密码走独立验证码前缀（防止跨流程复用）
- 过滤器链顺序敏感：`LoginLogFilter → RateLimitFilter → AuthorizationVerifyFilter → 业务`
- 认证/授权异常由 `com.soft.sys.core.handle.SecurityExceptionHandler` 处理；`com.soft.common.handle.GlobalExceptionHandler` 不引用 Spring Security 异常类型

## 📝 开发规范

### 通用代码规范
1. **常量统一放入常量类**（`com.soft.common.constants.*` / `SystemConfigConstant` 等），避免在业务代码中散落魔法值；Redis key 前缀统一登记到 `RedisKeyPrefix` 枚举。
2. **后端接口返回的数据中，如果 `msg` 有值，前端就不需要二次提示**：前端 `src/utils/http.ts` 拦截器在 `msg` 非空时统一弹 toast，页面/组件不得再重复提示。
3. **后端接口接收前端 long 类型数据时用 `Long` 接收，返回给前端用 `String`**，防止前端 JavaScript 数字精度丢失（如 ID 字段）。

### 后端规范
- 遵循 Spring Boot 标准分层与多模块约束：
  - 库模块（`radish-common`）**绝不**声明 `spring-boot-maven-plugin`，不带 `application.yml` / `logback-spring.xml`
  - `radish-common` 的框架依赖一律 `<optional>true</optional>`（servlet-api 另加 `provided`）
  - 启动类置于 `com.soft` 包，用 `scanBasePackages` 收窄扫描范围（避免 `HttpUtil` 的 `WebClient` 依赖污染无 webflux 模块）
  - `GlobalExceptionHandler`（`com.soft.common.handle`）**不得**引用 Spring Security 异常类型；认证/授权异常拆分到 `com.soft.sys.core.handle.SecurityExceptionHandler`
- 使用 MyBatis Plus 进行数据库操作，Flyway 管理迁移（schema 变更以新版本号追加）
- 使用 Lombok 简化代码，统一异常处理和响应格式 `R<T>`（`{timestamp, code, msg, data, extra}`）

### 前端规范
- 使用 Vue 3 Composition API + TypeScript + Element Plus
- 样式统一走 `src/assets/styles/theme.css` 主题令牌（`--radish-*`），避免硬编码颜色值
- 列表页统一使用 `ListPage` 骨架，表格写 `height="100%"` 由 flex 撑满，禁止 `calc(100vh - Npx)` 类魔法数字
- 统一 API 调用方式（`src/utils/http.ts`），`api.d.ts` 中维护唯一通用响应/分页类型
- 提交前运行 `npm run typecheck` 与 `npm run lint`

## 🤝 贡献指南

欢迎提交 Issue 和 Pull Request！

### 提交规范
- **Commit 信息**：使用英文动词开头，如 `feat: add new feature`
- **PR 标题**：清晰描述修改内容
- **代码风格**：遵循项目现有风格与上述开发规范

### 开发流程
1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/foo`)
3. 提交修改 (`git commit -am 'feat: add some foo'`)
4. 推送到分支 (`git push origin feature/foo`)
5. 创建 Pull Request

## 📄 许可证

本项目采用 MIT 许可证，详见 [LICENSE](LICENSE) 文件。

## 📞 联系方式

如有问题或建议，欢迎通过以下方式联系：

- GitHub Issues: [提交 Issue](https://github.com/chengyixiang12/cyx-repository/issues)

---

**Powered by Spring Boot 4 + Java 21 Virtual Threads + Vue 3** 🚀
