# imba-radish-ui

`imba-radish` 后台管理系统的前端工程，基于 **Vue 3 + TypeScript + Vite 5 + Element Plus**，由后端菜单驱动动态路由，通过 WebSocket 与后端实时通信。项目整体说明（含后端架构、部署与数据库）见仓库根目录 [README.md](../README.md)，详细开发约定见 [CLAUDE.md](CLAUDE.md)。

## 技术栈

| 技术 | 版本 | 说明 |
| :--- | :--- | :--- |
| Vue | 3.x | Composition API + `<script setup lang="ts">` |
| TypeScript | 5.6.x | 类型安全 |
| Vite | 5.4.x | 构建工具（开发端口 5147，监听 `0.0.0.0`） |
| Element Plus | 2.9.x | 中文语言包、全局 small 尺寸、图标全量注册 |
| Vue Router | 4.4.x | 静态路由 + 后端菜单驱动动态路由 |
| ECharts | 6.0.x | 系统监控趋势图（LTTB 降采样数据） |
| Axios | 1.7.x | `src/utils/http.ts` 统一封装 |
| markdown-it / vue3-markdown-it | 14.x / 1.x | AI 回答 Markdown 渲染 |
| ESLint / Stylelint / Prettier | 10 / 18 / 3 | 代码规范与格式化 |

状态管理不使用 Pinia/Vuex，跨组件共享状态由模块级单例 composable 提供：`useTheme`（亮暗主题）、`useAvatar`（头像）、`useUploadTasks`（全局上传队列）。

## 常用命令

```bash
npm install        # 安装依赖
npm run dev        # 启动开发服务器（端口 5147）
npm run build      # 生产构建
npm run preview    # 预览生产构建
npm run typecheck  # vue-tsc --noEmit 类型检查
npm run lint       # stylelint + eslint 检查
npm run lint:fix   # 自动修复
npm run format     # Prettier 格式化
```

`.env` 中的 `VITE_APP_NAME` 是构建期系统名称默认值；运行时品牌配置由后端 `/systemConfig/public` 下发，可在「系统设置」页修改而无需重新构建前端。

## 目录结构

```
src/
├── api/          # 按业务模块拆分的 API 请求层
├── types/        # TypeScript 类型（api.d.ts / method.ts 为通用类型唯一定义处）
├── composables/  # useTheme / useAvatar / useUploadTasks
├── utils/        # http / websocket / websocketManager / rsa / filemd5 / download ...
├── workers/      # md5.worker.ts（Web Worker 计算文件全量 MD5）
├── components/   # FileUpload / UploadTaskPanel / SliderCaptcha / layout/ListPage / skeleton/
├── layouts/      # MainLayout + ModuleTabs / TopModuleMenu
├── router/       # 静态路由 + 动态路由生成与导航守卫
├── config/       # app.ts（运行时品牌）/ systemConfig.ts / global-config.ts
├── views/        # Dashboard / login / register / chat / system（含 workflow） / error
└── assets/       # 图片、global.css、theme.css（设计令牌唯一来源）
```

## 关键约定

- **响应处理**：`ApiResponse<T>` 中 `code === 10000` 为成功；后端 `msg` 有值时 `http.ts` 拦截器自动弹提示，**页面不再二次提示**；`silent: true` 可关闭全局提示。
- **数值精度**：后端 `Long` 类型 ID 以字符串返回，前端一律按 `string` 定义。
- **Token 与认证**：`Authorization` 从 `sessionStorage` 读取并以 `Bearer` 注入；密码登录先过滑块验证码，再用 RSA-OAEP（`node-forge`）加密密码；「记住用户名」仅存用户名到 `localStorage`。
- **WebSocket**：`getWebSocketInstance()` 返回全局单例，支持自动重连、断线消息队列、PING/PONG 心跳，以及 `AI` 流式回答、`WORKFLOW_NOTIFY`、`FORCE_OFFLINE`、`REFRESH_TOKEN` 等指令。
- **动态路由**：菜单由 `/menu/getMenuRoute` 返回，通过 `import.meta.glob('../views/**/*.vue')` 映射组件；登录跳转前需 `await ensureRoutesReady(token)`，登出/认证失效时调用 `resetDynamicRoutes()`。
- **样式**：统一使用 `src/assets/styles/theme.css` 的 `--radish-*` 设计令牌，支持亮/暗主题切换；认证页强制亮色。
- **上传**：`useUploadTasks` 单例队列管理 MD5 秒传、5MB 分片断点续传、并发 3 文件 / 4 分片、指数退避重试与取消；单文件上限 2GB。

## 开发代理（vite.config.ts）

| 前缀 | 目标 | 说明 |
| :--- | :--- | :--- |
| `/api` | `http://127.0.0.1:8081` | 移除 `/api` 前缀，透传真实 IP |
| `/ws` | `ws://127.0.0.1:8081` | WebSocket，透传真实 IP |
| `/download` | MinIO 地址 | 移除 `/download` 前缀，透传真实 IP |
