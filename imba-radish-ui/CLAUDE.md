# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
npm run dev        # 启动开发服务器 (Vite, 端口 5147, 监听 0.0.0.0)
npm run build      # 生产构建
npm run preview    # 预览生产构建
npm run typecheck  # vue-tsc --noEmit 类型检查
npm run lint       # 依次执行 stylelint + eslint
npm run lint:style # stylelint "src/**/*.{vue,css}"
npm run lint:js    # eslint src
npm run lint:fix   # 自动修复 stylelint 与 eslint 问题
npm run format     # prettier 格式化 src/**/*.{ts,vue,css}
```

## 技术栈

- **框架**: Vue 3 (Composition API + `<script setup lang="ts">`)
- **UI**: Element Plus (中文语言包, 全局 small 尺寸, 图标全量注册)
- **构建**: Vite 5 + TypeScript 5.6 (别名 `@` 指向 `src`)
- **路由**: Vue Router 4 (后端菜单驱动的动态路由)
- **状态**: 无 Pinia/Vuex，跨组件共享状态使用模块级单例 composable (`useTheme` / `useAvatar` / `useUploadTasks`)
- **HTTP**: Axios (封装于 `src/utils/http.ts`)
- **WebSocket**: 自定义 `WebsocketManager` (自动重连, 消息队列, PING/PONG 心跳)
- **样式**: SCSS + Element Plus + CSS 变量 (设计令牌在 `src/assets/styles/theme.css`)
- **图表**: ECharts 6 (趋势图使用 LTTB 降采样数据, `showSymbol: false` 鼠标悬停才显示数据点)
- **Markdown**: markdown-it / vue3-markdown-it + github-markdown-css (AI 对话渲染)
- **其他库**: node-forge (RSA), crypto-js, SparkMD5 (文件指纹, 在 Web Worker 中计算), dayjs, shortid, streamsaver, @fingerprintjs/fingerprintjs
- **代码规范**: ESLint 10 + typescript-eslint + eslint-plugin-vue + Prettier + Stylelint

## 项目架构

### 目录结构

```
src/
├── api/          # API 请求层，按业务模块拆分
│   ├── auth.ts / login.ts / register.ts      # 登录、注册、验证码、忘记密码、公钥
│   ├── user.ts / role.ts / menu.ts / dept.ts / permission.ts
│   ├── dictType.ts / dictData.ts
│   ├── file.ts                                # 文件/文件夹/分片上传/秒传/下载
│   ├── chat.ts / dialogueHistory.ts / message.ts
│   ├── quartz.ts / quartzRecord.ts / log.ts
│   ├── actuator.ts / redis.ts / secretKey.ts / dashboard.ts
│   └── workflow.ts / process.ts               # 工作流任务与流程定义/设计器
├── types/        # TypeScript 类型定义
│   ├── api.d.ts       # ApiResponse / PaginatedData / PageRequest (全局唯一定义处)
│   ├── method.ts      # ApiError / RequestConfig (flag、silent 等扩展配置)
│   └── 其余按业务模块命名 (login/user/role/menu/.../workflow/process 等)
├── composables/  # 全局单例 composable
│   ├── useTheme.ts         # 亮/暗主题切换与路由主题同步
│   ├── useAvatar.ts        # 全局头像 blob URL，换头像后全站生效
│   └── useUploadTasks.ts   # 全局文件上传队列（并发、重试、续传、秒传、取消）
├── utils/        # 工具函数
│   ├── http.ts             # Axios 封装 (拦截器, JWT, flag/silent, blob下载, 错误码)
│   ├── websocket.ts        # WebSocket 单例工厂 getWebSocketInstance()
│   ├── websocketManager.ts # WebSocket 管理器 (重连, 消息队列, 状态管理)
│   ├── rsa.ts              # RSA 加密工具类 RSAUtil (node-forge，静态方法)
│   ├── filemd5.ts          # 文件全量 MD5 (调用 Worker，chunkSize = 5MB)
│   ├── remember.ts         # 记住用户名 (localStorage，只存用户名不存密码)
│   ├── message.ts          # ElMessage 封装 showMessage
│   ├── notify.ts           # ElNotification 封装
│   ├── download.ts         # 文件下载工具
│   ├── clearCache.ts       # 清除 sessionStorage
│   └── uuid.ts             # UUID 生成
├── workers/
│   └── md5.worker.ts       # Web Worker 中计算文件全量 MD5 (SparkMD5)
├── components/
│   ├── FileUpload.vue        # 上传入口按钮 (唤起全局选择器，成功后 emit upload-success)
│   ├── UploadTaskPanel.vue   # 全局上传任务面板 (常驻 MainLayout，支持拖拽/取消/重试)
│   ├── layout/ListPage.vue   # 列表页统一骨架 (头部 + 搜索区 + 表格区 + 分页)
│   └── skeleton/             # ListSkeleton / TableSkeleton / MessageSkeleton
├── views/
│   ├── Dashboard.vue             # 首页 (欢迎卡、最近登录、最近对话等)
│   ├── login/                    # Login.vue (密码/邮箱验证码登录、图形验证码) / ForgotPassword.vue
│   ├── register/                 # Register.vue + steps/ (StepPassword/StepVerify/StepUserInfo/StepSuccess)
│   ├── chat/                     # Chat.vue (WebSocket 流式 AI 对话)、AnswerHistory.vue
│   ├── error/                    # 404.vue
│   └── system/
│       ├── User.vue / Role.vue / Menu.vue / Dept.vue / Permission.vue
│       ├── DictType.vue / DictData.vue
│       ├── Quartz.vue / QuartzRecord.vue
│       ├── File.vue              # 文件管理 (文件夹树 + 分片上传)
│       ├── Log.vue / LogDetail.vue
│       ├── Actuator.vue          # 系统监控 (指标 + ECharts 趋势图 + 健康状态)
│       ├── RedisMonitor.vue      # Redis 缓存监控 (只读，敏感值脱敏)
│       ├── SecretKey.vue         # 密钥管理 (RSA/AES 密钥生成与查看)
│       ├── PersonalCenter.vue    # 个人中心
│       ├── component/            # 各模块表单弹窗 (UserFormDialog 等)
│       └── workflow/             # 工作流模块
│           ├── ProcessDefinition.vue  # 流程定义管理 (增删改、启停、发布/取消发布、复制、导入导出)
│           ├── Designer.vue           # 可视化流程设计器 (拖拽节点、流程图、监听器配置)
│           ├── Todo.vue / Done.vue / MyStart.vue  # 待办 / 已办 / 我发起的
│           └── components/            # NodeGlyph.vue / TraceDrawer.vue / FlowListenerEditor.vue
├── layouts/
│   ├── MainLayout.vue            # 主布局 (侧边栏 + 顶栏 + 多标签页 + 上传面板 + WebSocket 调度)
│   └── component/ModuleTabs.vue  # 多标签页组件
├── router/routers.ts     # 静态基础路由 + 动态路由生成/重置 + 导航守卫
├── common/global-config.ts  # deviceType 常量 ('web')，用于 WebSocket 连接参数
└── assets/               # 图片、favicon、全局样式 (global.css / theme.css)
```

### 关键设计

#### 1. 动态路由 (`src/router/routers.ts`)

路由系统由后端菜单驱动，核心约束：

- 静态路由: `/` (MainLayout，重定向 `/dashboard`)、`/dashboard`、`/profile` (PersonalCenter)、`/login`、`/register`、`/forgotPassword`；全局 404 通配路由独立注册且不参与动态移除。
- 动态路由通过 `/menu/getMenuRoute` 获取菜单树，`generateRoutes()` 递归转换为路由配置，添加到 `MainLayout` 下。
- 视图组件通过 `import.meta.glob('../views/**/*.vue')` 动态导入，按 `src/views/` 下相对路径映射：
  - `src/views/system/User.vue` → 菜单 `component` 字段为 `system/User`
- 导出 `ensureRoutesReady(expectedToken?)`：守卫与登录流程共用的显式加载入口，登录跳转前需 `await`，避免「地址栏已变但视图仍停留登录页」的竞态。
- 导出 `resetDynamicRoutes()`：退出登录、切换账号、认证失效（拦截器 10003/10005/10006）时调用；token 变化时自动重建路由表。空菜单视为加载失败，不做静默成功处理。
- 导航守卫白名单: `/login` `/register` `/forgotPassword` `/404`；已登录访问 `/login` 且动态路由已加载时重定向首页；菜单加载失败清 token 并携带 `error=route_load_failed` 跳转登录页。

#### 2. API 请求层 (`src/utils/http.ts`)

Axios 实例 `baseURL: '/api'`（Vite 代理到 `http://127.0.0.1:8081` 并去掉 `/api` 前缀），统一处理：

- **认证**: 从 `sessionStorage` 取 `Authorization`，以 `Bearer` 格式注入请求头。
- **响应解析**: `ApiResponse<T>` 中 `code === 10000` 为成功；`msg` 非空时拦截器自动弹 toast（使用 `showMessage`）。
- **错误处理**: 认证错误码 `10003` (未登录) / `10005` (Token 过期) / `10006` (无权限) → `resetDynamicRoutes()` + `clearCache()`，非认证页时跳转 `/login`。
- **请求配置** (见 `types/method.ts`): `flag` 转为请求头 `X-Flag`；`silent` 为 true 时不弹全局提示、不打印错误日志（认证失效仍会处理）；支持 `signal`、`onUploadProgress`、`responseType`。
- **Blob 下载**: `getBlob` / `postBlob`（从 `Content-Disposition` 解析文件名）；blob 请求失败时后端返回的 JSON 错误体也会被解析后再走错误码处理。
- 导出方法: `get` / `post` / `put` / `del` / `getBlob` / `postBlob`，返回 `ApiResponse<T>`。
- 通用类型 (`types/api.d.ts`): `ApiResponse<T>`、`PaginatedData<T>` (`records` / `total`)、`PageRequest` (`pageNum` / `pageSize`)。

#### 3. WebSocket 通信 (`src/utils/websocketManager.ts` + `websocket.ts`)

`getWebSocketInstance()` 返回全局单例 `WebsocketManager`，用于 AI 对话、系统通知、工作流通知、强制下线。

- 连接地址: `/ws?Authorization=<token>&deviceType=web`（`deviceType` 来自 `common/global-config.ts`；Vite 代理到 `ws://127.0.0.1:8081`）
- 自动重连: 首次立即重连，后续间隔 30s，最多 5 次；重连 1 次后仍以 1006 关闭则判定 token 失效，停止重连并触发 `onForceLogout`
- 消息队列: 非 CLOSED 状态下未连接时消息暂存，恢复后发送（上限 100 条）
- 状态枚举 `ConnectionStatus`: `closed` / `connecting` / `open` / `reconnecting`
- 消息协议 `{ order: string, msg: string, status: boolean, [key: string]: any }`
  - `PONG` → 心跳响应，含 `refreshFlag` 时发送 `REFRESH_TOKEN`（携带 sessionStorage 中的 `fingerprint`）
  - `PING` → 服务器心跳，回复 PONG
  - `FORCE_OFFLINE` → 强制下线
  - `AI` → AI 对话流式响应（`Chat.vue` 使用，配合 markdown 渲染）
  - `REFRESH_TOKEN` → Token 刷新通知
  - `WORKFLOW_NOTIFY` → 工作流待办/审批通知（`MainLayout.vue` 处理）
- 回调注入字段: `onMessage`, `onForceLogout`, `aiAnwser`, `refreshToken`, `onWorkflowNotify`, `onOpen`, `onClose`, `onError`, `onStatusChange`

#### 4. 登录流程 (`src/views/login/Login.vue`)

1. 支持密码登录 / 邮箱验证码登录；密码登录需图形验证码（`/login` 获取 blob + uuid，点击刷新）
2. 获取 RSA 公钥 (`/auth/getPublicKey`)，使用 `RSAUtil.encrypt(password, publicKey)`（默认 RSA-OAEP padding，Base64 输出）加密密码
3. 使用 `@fingerprintjs/fingerprintjs` 生成 `visitorId` 作为 `fingerprint`，存入 `sessionStorage`
4. 调用 `/auth/login` 获取 token，将 `Authorization`、`userInfo`（JSON）存入 `sessionStorage`
5. 「记住用户名」通过 `utils/remember.ts` 存到 localStorage（只存用户名，禁止存密码）
6. 登录前调用 `resetDynamicRoutes()`，登录成功后 `await ensureRoutesReady(token)` 再导航，随后建立 WebSocket 连接
7. 忘记密码入口 `/forgotPassword` (邮箱验证码 + 重置密码)

#### 5. 主题 / 暗色模式 (`src/composables/useTheme.ts`)

- `useTheme()` 为模块级单例，状态 `theme: 'light' | 'dark'`，持久化到 `localStorage` key `radish-theme`；未设置时跟随系统 `prefers-color-scheme`
- DOM 落地: `<html>` 切换 `.dark` 类、`data-theme` 属性与 `style.colorScheme`；`main.ts` 挂载前调用 `initTheme()` 防止首屏闪烁
- Element Plus 暗色变量 (`element-plus/theme-chalk/dark/css-vars.css`) 与全站设计令牌 (`src/assets/styles/theme.css`，`--radish-*` 变量) 配合；`theme.css` 是视觉令牌唯一来源，需在 Element Plus 样式之后引入
- 认证页 (`/login` `/register` `/forgotPassword`) 强制亮色：`router.afterEach` 调用 `syncRouteTheme()`，离开后自动恢复用户偏好
- `MainLayout` 顶栏提供切换按钮

#### 6. 文件上传 (`src/composables/useUploadTasks.ts`)

全局模块级单例队列，`FileUpload.vue` 只是唤起选择器，`UploadTaskPanel.vue` 常驻 `MainLayout` 顶栏与拖拽区。

- 流程: 全量 MD5 (Worker 中计算，占进度 20%) → 秒传检查 (`getFileByMd5Api`，命中直接完成) → 小文件直传 (`<= chunkSize` 即 5MB，`uploadFileApi`) 或分片上传（断点续传查询已上传分片 `getUploadProgressApi` → 分片上传 `uploadChunkApi` → 合并 `mergeChunkApi` (占进度 80%)）
- 并发与重试: 同时 3 个文件、单文件 4 个分片并发；分片失败指数退避重试 3 次；`AbortController` 取消并调用 `cancelChunkApi` 清理服务端分片（服务端 TTL 兜底）
- 限制: 单文件最大 2GB（与后端 `radish.upload.max-total-file-size`、nginx 配置一致），单次最多选择 100 个，空文件拒绝；相同 `name|size|lastModified` 去重
- 任务状态: `queued` / `hashing` / `checking` / `uploading` / `merging` / `done` / `failed` / `cancelled`
- 所有任务结束且有成功上传时递增 `successVersion`，文件列表页据此刷新；登出/强制下线时调用 `resetUploadTasks()` 清空队列

#### 7. 列表页与页面骨架 (`src/components/layout/ListPage.vue`)

- 系统管理类列表页统一使用 `ListPage` 组件：头部 (`title` / `#prefix` / `#actions`) + 搜索区 (`#search`) + 表格区 (默认插槽) + 分页 (`#footer`)，可选左侧面板 `#aside`
- 约定: 表格统一写 `height="100%"`，由 `ListPage` 用 flex 撑满剩余空间，禁止在页面里写 `calc(100vh - 325px)` 之类的魔法数字
- 加载态使用 `skeleton/` 下的 `TableSkeleton` / `ListSkeleton` / `MessageSkeleton`（`ListPage` 已内置 `TableSkeleton`）

#### 8. 工作流模块

后端基于 warm-flow 引擎，前端提供自有管理页面与可视化设计器：

- 待办/已办/我发起的 (`Todo.vue` / `Done.vue` / `MyStart.vue`): 调用 `api/workflow.ts` (`/workflow/getTodos` 等)，支持审批、转办、驳回、流程跟踪 (`TraceDrawer.vue`)
- 流程定义 (`ProcessDefinition.vue`): 调用 `api/process.ts` (`/workflow/process/*`)，支持新增/编辑/启停/发布/取消发布/复制/导入导出 JSON；`wf_process` 为业务侧事实源
- 设计器 (`Designer.vue`): 拖拽式节点画布 (左侧流程目录 + 节点面板 + 画布 + 属性面板)，支持配置办理人、监听器 (`FlowListenerEditor.vue`)、保存为新版本草稿 (`/workflow/process/designerSave`)
- WebSocket `WORKFLOW_NOTIFY` 在 `MainLayout.vue` 中处理，用于实时通知
- Vite 代理已配置 `/warm-flow-ui` 与 `/warm-flow` 到 `http://127.0.0.1:8081`（同源代理，便于 iframe/设计器读取 token）

#### 9. 系统监控与 Redis 监控

- `Actuator.vue`: 顶部指标卡片 + 资源使用率 (CPU/堆/非堆/线程等) + ECharts 趋势图 (CPU/内存等 Tab 切换时懒加载/销毁实例) + 时间范围选择，后端返回 20~200 个 LTTB 降采样点；`showSymbol: false`
  - API (`api/actuator.ts`): `listCpuTrend`, `listMemoryTrend`, `listHeapMemoryTrend`, `listMetaspaceMemoryTrend`
- `RedisMonitor.vue`: 只读模式，展示 key 总数、内存占用、命中率等指标，按业务前缀分组、SCAN 分页查询 key、查看单个 key 详情（敏感值脱敏）(`api/redis.ts`: `/redis/overview` `/redis/groups` `/redis/keys` `/redis/value`)

#### 10. UI 布局

- 顶栏: 系统名 + 主题切换 + 上传入口 (进行中任务红点) + 消息图标 + 首页按钮 + 用户头像/下拉菜单
- 侧边栏: 可折叠菜单 (ElMenu)
- 主体: 多标签页 (ModuleTabs) + 路由视图
- 全局使用 Element Plus 小尺寸 (`<el-config-provider :size="'small'">` 等价配置已在 `app.use(ElementPlus, { size: 'small' })` 中设置)
- 全局图标已在 `main.ts` 中全量注册，无需单独 import 组件（图标类型/组件可按需 import）

### Vite 代理配置 (`vite.config.ts`)

| 前缀 | 目标 | 说明 |
| --- | --- | --- |
| `/api` | `http://127.0.0.1:8081` | 去掉 `/api` 前缀 |
| `/ws` | `ws://127.0.0.1:8081` | WebSocket |
| `/download` | `http://192.168.226.130:9000` | 去掉 `/download` 前缀 (MinIO) |
| `/warm-flow-ui` | `http://127.0.0.1:8081` | warm-flow 官方设计器静态页与接口 |
| `/warm-flow` | `http://127.0.0.1:8081` | warm-flow 接口 |

### 后端约定

后端是 Java Spring Boot 应用：
- **认证方式**: JWT (Bearer Token)，存于 `sessionStorage`（非 localStorage）
- **认证错误码**: 10003 (未登录), 10005 (Token 过期), 10006 (无权限)
- **响应结构**: `{ timestamp, code, msg, data, extra? }`，`code === 10000` 成功；分页 `PaginatedData` 对应后端 `PageVO` (`records` / `total`)
- **密码加密**: 登录密码使用 RSA 公钥加密（前端 `RSAUtil`，默认 RSA-OAEP）
- **密钥管理**: 后端支持 RSA/AES 密钥对生成，前端 `SecretKey.vue` 展示与生成
- **指纹识别**: `@fingerprintjs/fingerprintjs` 生成 `visitorId`，存于 sessionStorage 的 `fingerprint`
