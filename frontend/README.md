# RTC 前端

Vue 3 + TypeScript + Element Plus + Axios + Vite + Vue Router + Pinia + 原生 WebSocket + ECharts + SCSS。

接口、字段、权限与 WebSocket 协议以 [docs/BACKEND_AUDIT.md](docs/BACKEND_AUDIT.md) 为准，该文档依据后端源码编写。

## 运行

```bash
npm ci
npm run dev        # http://localhost:5173，端口固定
npm run typecheck
npm run build
```

- 后端需要先启动在 `http://localhost:8080`（MySQL、Kafka 见 [仓库运行说明](../README.md)）。
- 开发服务固定在 5173。后端默认允许 `http://localhost:5173`，可用 `COLLAB_ALLOWED_ORIGINS` 配置其它来源。
- `/api` 由 Vite 代理到后端（`VITE_DEV_PROXY_TARGET`），WebSocket 直连 `VITE_WS_URL`。
- 开发环境可访问 `/dev/theme` 目检主题。

## 端到端测试

`npm run e2e` 用 Playwright 驱动本机 Edge（`RTC_BROWSER` 可换浏览器路径），覆盖认证、团队与项目、任务、实时通知、FOCUS WORLD、团队统计、管理后台、窄屏与键盘操作。截图保存在 `e2e/.screenshots/`。需要先启动后端与 `npm run dev`。脚本会在测试库创建带随机后缀的验收数据，专注测试需要等待服务端每分钟广播。

## 当前进度

- 本轮全项目自检修复了任务筛选与团队路由切换的请求竞态、刷新成员列表缺失，以及旧账号延迟 401 清除新会话的问题。新增 5 项竞态回归，九组浏览器检查共 182/182 通过，真实接口检查 38/38、类型检查与生产构建通过。正式源码目录为仓库内的 frontend。[仓库当前进度](../README.md)

- P3 任务验收 37/37 通过，覆盖任务创建、编辑、状态流转、分页、归档后访问和「我的任务」。
- P4 通知验收 23/23 通过，覆盖任务实时提示、全部/未读/已读筛选、分页、单条及全部已读、未读角标和重连补拉。
- 历史记录：2026-12-15 在本机前端 5173 与后端 8080 上运行工作包阶段浏览器自测，四组共 101 项通过。`npm run build` 通过。
- P5 FOCUS WORLD 验收 23/23 通过。由本人未完成任务进入专注，可设置计划分钟、完成或中断。切换页面保留浮窗，刷新从服务端恢复。团队房间接收实时开始、每分钟更新和结束事件。构建通过。
- P5 完成后重跑 `npm run e2e`，五组共 124 项通过。
- P6 团队统计（`node e2e/stats.e2e.mjs`）16/16 通过。任务完成后，旁观者无需刷新即可看到完成趋势 +1。日期筛选、项目专注排行、在线成员和切换团队也已验证。
- P7 管理后台（`node e2e/admin.e2e.mjs`）20/20 通过，覆盖用户搜索、启用禁用、变更角色、创建和重命名角色、权限重绑和清空、日志筛选与事件详情，以及普通用户访问 403。
- 历史记录：P8 收尾验收（`node e2e/responsive.e2e.mjs`）17/17 通过，覆盖 320px 页面、键盘操作、错误重试和统计空状态。此前重新执行 `npm run e2e`，八组 177/177 通过。
- `npm run check:api` 38/38 通过。后端 Swagger UI 与 OpenAPI 文档均返回 HTTP 200。生产构建通过，应用入口 JavaScript 为 93.08 kB gzip，统计页按需加载的 JavaScript 为 184.00 kB gzip。用本地 API 配置构建后的产物在 Edge 上通过 6 项冒烟检查，包含统计、管理路由和真实 WebSocket 连接。
- 使用默认生产配置构建，经 `npm run preview -- --host 127.0.0.1` 验证真实 HTTP 与 WebSocket 同源转发。指定 `RTC_WEB=http://127.0.0.1:4173` 后执行 `npm run e2e`，177/177 通过。接口契约经预览代理执行，38/38 通过。

### 决策与原因

- 日期范围对应任务完成趋势，完成率、任务总数、已完成、超期和成员任务量采用后端的当前快照。统计页可见时每 5 秒补拉聚合结果，因 Kafka 异步更新且任务状态推送发给任务相关人。在线成员通过团队 WebSocket 事件和重连刷新。
- 仅拥有 `user:manage` 的账号可以使用角色 ID 分配角色。读取角色列表需要 `role:manage`，同时拥有两项权限的账号可从下拉列表选择。
- 后端禁用账号后会拒绝新登录，已签发令牌仍有效至到期。前端确认框已说明这一行为。

## 联调

后端、数据库、Kafka 都起来后，前端启动 `npm run dev`，再执行：

```bash
npm run check:api
```

脚本对真实后端跑一遍主要接口和 WebSocket，核对字段与 `docs/BACKEND_AUDIT.md` 一致（地址可用 `RTC_API`、`RTC_WS` 覆盖）。它会往数据库写入带随机后缀的用户、团队和任务，请对着测试库运行。联调结果见审计报告 §13。

- [x] 注册、登录、会话恢复和权限守卫
- [x] 建团队、生成邀请码、成员凭码加入、建项目
- [x] 创建并指派任务、切换状态到完成、旁观者查看完成统计
- [x] 实时通知及未读计数、重连补拉
- [x] 开始和结束专注、刷新恢复、团队在线及专注排行
- [x] 用户、角色和操作日志管理
- [x] 窄屏、键盘操作、错误重试及生产构建

## 构建预览与部署

```bash
npm run build
npm run preview -- --host 127.0.0.1
```

本地预览使用 `http://127.0.0.1:4173`，由 Vite 将 `/api` 和 `/api/ws` 转发到后端。后端端口变更时，通过 `VITE_DEV_PROXY_TARGET` 设置预览的代理目标。

部署时，将 `dist/` 放到静态站点，配置 Vue 路由回退到 `index.html`。同域部署使用默认配置，将 `/api/*` 转发到后端，并允许 `/api/ws` 升级为 WebSocket 连接。后端的 `COLLAB_ALLOWED_ORIGINS` 填浏览器访问前端的完整来源（含协议和非默认端口），多个值用逗号分隔。

前后端分域时，在构建前将 `VITE_API_BASE_URL` 和 `VITE_WS_URL` 分别设置为后端 HTTP 和 WebSocket 的绝对地址。前端使用 HTTPS 时，WebSocket 地址使用 `wss://`。

## 目录

| 路径 | 内容 |
|---|---|
| `src/types/` | 与后端 DTO/VO 一一对应的类型、WebSocket 消息联合类型 |
| `src/api/` | 按后端控制器拆分的接口函数，返回已拆包的 `data` |
| `src/utils/http.ts` | Axios 实例与拦截器：附加令牌、统一 `ApiError`、401 处理（登录接口除外） |
| `src/utils/ws.ts` | WebSocket 客户端：25 秒心跳、指数退避重连、按类型分发 |
| `src/utils/datetime.ts` | 无时区服务端时间的格式化与比较（按 +08:00） |
| `src/stores/` | `auth`（令牌、用户、权限码）、`team`（团队与当前职务）、`ws`（连接单例）、`notification`（未读数和列表刷新信号）、`focus`（会话恢复、秒级倒计时及今日累计） |
| `src/router/` | 路由表（登录后页面挂在 AppShell 下）、登录与权限守卫、页面标题 |
| `src/session.ts` | 会话生命周期：登录后连接 WebSocket 并拉团队，登出/401 时统一清理 |
| `src/layouts/` | `AuthLayout`（登录注册）、`AppShell`（侧栏、团队切换、实时连接状态、用户菜单） |
| `src/views/auth/` | 登录、注册；注册成功后自动登录，登录后只跳转站内 `redirect` |
| `src/styles/` | 设计 token、Element Plus 变量覆盖与结构样式、FOCUS WORLD 独立配色 |

## 主题

配色取自番茄钟角色：藏青（蝴蝶结）做文字和侧栏，黄色（围巾）做当前位置和提醒，珊瑚（外套）做"进行中"，页面底色是带一点蓝的浅灰。拉丁字母和数字使用打包的 Nunito（`@fontsource-variable/nunito`），中文走系统字体。界面里只重复出现一个装饰：角色背景里的黄色斜条纹，用在进行中的进度条和登录页。

要改外观时只需修改：

- `src/styles/tokens.scss`：运行期 CSS 变量（颜色、圆角、阴影、字体）
- `src/styles/element/index.scss`：Element Plus 编译期变量，取值与上面保持一致
- `src/styles/element-overrides.scss`：Element Plus 的结构性覆盖（表格、弹窗、分页等）
- `src/styles/focus-world/tokens.scss`：FOCUS WORLD 自己的一套配色

Element Plus 组件通过 `el-config-provider` 使用中文文案。设计评审截图用 `SHOT_TAG=名称 node e2e/capture.mjs`，保存在 `e2e/.screenshots/名称/`。
