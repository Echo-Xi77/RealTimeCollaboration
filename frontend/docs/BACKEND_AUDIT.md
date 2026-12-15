# 后端审计报告 BACKEND_AUDIT

审计对象：`repository/`（Spring Boot 3.2.12 / Java 17）。依据：`后端开发任务书-给GPT.md` 与实际源码。
审计日期：2026-12-14。

## 0. 审计范围与方法

- 已逐文件阅读：`controller/`（10）、`dto/`（18）、`vo/`（17）、`service/impl/`（9 个全部）、`event/`（4）、`websocket/`（4）、`security/`（5）、`config/`（7）、`common/`（5）、`sql/schema.sql`、`sql/data.sql`、`application.yml`、`pom.xml`、部分 `mapper/`（Stats、Task、Focus、TeamMember、Permission、UserRole、StatDaily）及 `entity/`（Base、Task、User）。
- 未逐文件阅读：其余 entity、其余 mapper、`docs/wp*-讲解.md`、`scripts/self-test.py`（仅检索了关键字）、单元测试（仅看了用例名）。
- **未运行后端**，未连接 MySQL/Kafka，未请求过任何接口。凡标注"未实测"的结论只来自静态阅读。README 里的自测结果是后端交付方自述，本报告未复核。
- 标记含义：【源码】直接读自代码；【README】只在 README 中声明；【推断】由源码推出但未运行验证；【不确定】需要你或后端确认。

## 1. 后端概览

| 项 | 内容 |
|---|---|
| 端口 / 前缀 | 8080，所有业务接口前缀 `/api`，WebSocket 为 `/api/ws` |
| 认证 | 手写 `JwtFilter`，`Authorization: Bearer <jwt>`，有效期 24h（`expiration-ms: 86400000`） |
| 权限 | `@RequirePerm` 仅用于 3 个控制器；团队内职务在 Service 层校验 |
| 数据 | MySQL `collab`，13 张表（12 张任务书表 + `operation_log`），逻辑删除字段 `deleted` |
| 实时 | 原生 Spring WebSocket，连接表在内存（`WsSessionManager`），仅单机 |
| 消息 | Kafka 主题 `collab-events`，消费者写 `operation_log` 并聚合 `stat_daily` |
| 文档 | `/swagger-ui.html`、`/v3/api-docs`（可用于生成 TS 类型） |
| 测试 | 仅 `EventAggregationServiceTest`（4 个用例）；无接口级测试 |

## 2. 通用约定（前端封装必须遵守）

### 2.1 返回体与 HTTP 状态码【源码】

所有接口返回 `Result<T>`：`{ "code": number, "msg": string, "data": T | null }`。成功为 `code=200, msg="ok"`。

**错误时 HTTP 状态码与 body.code 同时变化**（`GlobalExceptionHandler.toHttpStatus`）：400/401/403/404 对应同名 HTTP 状态，其余业务码按 500。因此 Axios 必须同时处理：

1. HTTP 2xx 且 `code !== 200`（理论上不会出现，仍应兜底）；
2. HTTP 4xx/5xx，从 `error.response.data` 取 `code`、`msg`。

其它错误来源：

- 未带令牌或令牌无效：`JwtFilter` 直接写 `{code:401,msg:"未登录或令牌无效"}`，HTTP 401。
- 参数校验失败、缺参数、类型错误、JSON 解析失败：HTTP 400，`msg` 取第一个字段错误的默认文案。
- `DuplicateKeyException`：400「记录已存在，请刷新后重试」。
- 其它异常：500「系统错误」。
- **登录接口的 401 表示"用户名或密码错误/账号被禁用"**，不能触发"令牌过期、跳转登录页"的全局逻辑，需对 `/api/auth/login` 单独放行。

### 2.2 分页【源码】

- 请求：`pageNum`（默认 1，≥1）、`pageSize`（默认 10，1–100）。
- 响应：`data = { records: T[], total: number }`，不回传当前页和页大小。
- 使用分页的接口：`GET /api/users`、`/api/tasks`、`/api/notifications`、`/api/logs`。
- 其余列表（团队、成员、项目、角色、权限、统计）不分页，一次返回全部。

### 2.3 数据格式【源码 + 推断】

- `LocalDateTime` 无时区后缀，序列化为 ISO 字符串（**已实测**）：多数是 `2026-12-15T08:58:55`；`FocusVO.startTime` 和 `FOCUS_STARTED.startTime` 带 7 位小数秒，如 `2026-12-15T08:58:56.5349513`。前端解析时要容忍小数秒。
- 服务端时间取 JVM 本地时间，README 称部署时区为 Asia/Shanghai。前端不要用 `new Date(str)` 直接与浏览器当前时间做倒计时运算，浏览器不在东八区时会错位。
- 请求中的 `dueTime` 同样是无时区的 ISO 本地时间。
- ID 为 `Long` 的 JSON 数字，目前量级在 JS 安全整数内。
- 请求/响应字段名为驼峰。注意 `isCompleted`（专注）、`isRead`（通知）保持 `is` 前缀，不是 `completed`、`read`。

### 2.4 跨域与 WebSocket 来源【源码】

- HTTP CORS 方法包含 GET/POST/PUT/DELETE/OPTIONS，`allowCredentials=true`。
- HTTP CORS 与 WebSocket Origin 统一读取后端 `COLLAB_ALLOWED_ORIGINS`，默认允许 `http://localhost:5173`。
- 开发端口为 5173。部署或独立预览时，可以配置实际站点来源。生产前端默认使用相对地址，可由同域站点转发 HTTP 与 WebSocket。
## 3. 接口映射（共 40 个操作：任务书 39 个 + 后端新增 1 个）

权限列说明：「登录」= 需要有效 JWT；「ADMIN 权限码」= `@RequirePerm`；「团队职务」= Service 层校验，非团队成员一律 403「不是该团队成员」。

### 3.1 认证 `/api/auth`

| 方法 路径 | 请求 | 响应 data | 权限 / 备注 |
|---|---|---|---|
| POST `/register` | `{username≤50, password≤72, nickname≤50}` 均必填 | 无 | 公开。用户名已存在（含已删除）返回 400。密码无最小长度 |
| POST `/login` | `{username≤50, password≤72}` | `LoginVO{token,userId,username,nickname,roles[]}` | 公开。错误密码和被禁用账号同为 401「用户名或密码错误」 |
| GET `/info` | 无 | `AuthInfoVO{userId,username,nickname,avatar,roles[],permCodes[]}` | 登录 |
| PUT `/password` | `{oldPassword≤72, newPassword 6–72}` | 无 | 登录。旧密码错返回 400 |

### 3.2 用户管理 `/api/users`（权限码 `user:manage`）

| 方法 路径 | 请求 | 响应 data | 备注 |
|---|---|---|---|
| GET `/` | query: `pageNum,pageSize,keyword?` | `PageVO<UserVO{id,username,nickname,avatar,status,roles[],createTime}>` | keyword 同时匹配用户名和昵称 |
| PUT `/{id}/status` | `{status: 0\|1}` | 无 | 禁用后无法再登录；已签发令牌不失效（见 §8） |
| PUT `/{id}/role` | `{roleId}` | 无 | 先清掉该用户全部旧角色，再绑定新角色（单角色模型） |

### 3.3 角色与权限（权限码 `role:manage`）

| 方法 路径 | 请求 | 响应 data | 备注 |
|---|---|---|---|
| GET `/api/roles` | 无 | `RoleVO[]{id,roleCode,roleName,permCodes[]}` | 不分页 |
| POST `/api/roles` | `{roleCode≤20, roleName≤50}` | `RoleVO` | 角色码重复（含已删除）返回 400 |
| PUT `/api/roles/{id}` | `{roleName}` | `RoleVO` | 只能改名称 |
| PUT `/api/roles/{id}/permissions` | `{permIds: number[]}` | 无 | 全量重绑，空数组清空；含不存在的 ID 返回 400 |
| GET `/api/permissions` | 无 | `PermissionVO[]{id,permCode,permName,permType}` | permType：1 菜单，2 按钮 |

没有删除角色、新建/修改/删除权限的接口。

### 3.4 团队 `/api/teams`

| 方法 路径 | 请求 | 响应 data | 权限 / 备注 |
|---|---|---|---|
| POST `/` | `{teamName≤50}` | `TeamVO{id,teamName,ownerId,level,inviteCode}` | 登录。创建者为 OWNER。**返回邀请码** |
| GET `/my` | 无 | `TeamSummaryVO[]{id,teamName,ownerId,level,inviteCode}` | 登录。**当前用户是该团队 OWNER 时 `inviteCode` 有值，其他职务为 null**（后端新增，见 §12），按团队 ID 倒序 |
| PUT `/{id}` | `{teamName}` | `TeamVO`（无邀请码） | OWNER |
| POST `/{id}/invite-code/regenerate` | 无 | `TeamVO`（含新邀请码） | OWNER。邀请码为 6 位数字 |
| POST `/join` | `{inviteCode: 6位数字}` | `TeamVO`（无邀请码，level 为本人职务） | 登录。已是成员则幂等返回；被移除过的用户加入后恢复为 MEMBER |
| GET `/{id}/members` | 无 | `TeamMemberVO[]{userId,username,nickname,level,joinTime,online}` | 任一成员。`online` 来自内存连接表 |
| DELETE `/{id}/members/{userId}` | 无 | 无 | OWNER，不能移除自己 |
| PUT `/{id}/members/{userId}/level` | `{level: "MANAGER"\|"MEMBER"}` | 无 | OWNER，不能改自己，不能设为 OWNER |
| PUT `/{id}/transfer` | `{userId}` | 无 | OWNER，目标必须是成员；原 OWNER 变 MANAGER |

成员列表由数据库按 `level` 字符串升序排列（MANAGER、MEMBER、OWNER），不是职务高低顺序，前端需自行排序。
### 3.5 项目 `/api/projects`

| 方法 路径 | 请求 | 响应 data | 权限 / 备注 |
|---|---|---|---|
| POST `/` | `{teamId, projectName≤100, description≤500?}` | `ProjectVO{id,teamId,projectName,description,status,total,done}` | OWNER / MANAGER |
| GET `/` | query: `teamId`（必填） | `ProjectVO[]` | 任一成员。**只返回进行中项目**，按创建时间倒序 |
| PUT `/{id}` | `{projectName, description?}` | `ProjectVO` | OWNER / MANAGER |
| PUT `/{id}/archive` | 无 | 无 | OWNER / MANAGER。归档后同时被逻辑删除，见 §5 |

`total`/`done` 为实时统计（每个项目 2 次查询）。没有按 ID 查询单个项目的接口。

### 3.6 任务 `/api/tasks`

| 方法 路径 | 请求 | 响应 data | 权限 / 备注 |
|---|---|---|---|
| POST `/` | `TaskRequest{projectId, title≤100, description≤1000?, assigneeId, priority 1–3, dueTime?}` | `TaskVO` | OWNER / MANAGER。指派人必须是该团队成员；状态固定为 TODO |
| PUT `/{id}` | 同上，**全量覆盖** | `TaskVO` | OWNER / MANAGER **或当前指派人**。可改项目（限同团队）和指派人 |
| GET `/` | query: `projectId`（必填）, `mine?`, `status?`, `pageNum`, `pageSize` | `PageVO<TaskVO>` | 项目所在团队成员。按创建时间倒序 |
| PUT `/{id}/status` | `{status: TODO\|DOING\|DONE}` | `TaskVO` | 当前指派人或 OWNER/MANAGER |

`TaskVO{id,projectId,title,description,assigneeId,creatorId,status,priority,dueTime,doneTime}`。只有 ID，没有指派人昵称、项目名、团队 ID。

`TaskRequest.priority` 的校验是 `@Positive @Max(3)` 且必填；`assigneeId`、`projectId` 必填；`description`、`dueTime` 传 null 表示清空。

### 3.7 番茄钟 `/api/focus`

| 方法 路径 | 请求 | 响应 data | 备注 |
|---|---|---|---|
| POST `/start` | `{taskId, planMinutes 1–1440}` | `FocusVO` | 任务必须指派给自己、所属项目进行中、任务非 DONE；同一用户同时仅 1 条进行中 |
| POST `/finish` | `{focusId, isCompleted: 0\|1}` | `FocusVO` | 只能结束自己的；重复结束返回已有结果，不会报错 |
| GET `/my` | 无 | `FocusMyVO{ongoing: FocusVO\|null, todayTotalSec}` | 今日累计含进行中部分 |

`FocusVO{id,userId,taskId,taskTitle,startTime,endTime,durationSec,isCompleted,planMinutes,remainMinutes}`。`remainMinutes` 向上取整，到 0 后停在 0，不会自动结束。

### 3.8 通知 `/api/notifications`

| 方法 路径 | 请求 | 响应 data | 备注 |
|---|---|---|---|
| GET `/` | query: `unread?`, `pageNum`, `pageSize` | `PageVO<NotificationVO{id,type,title,content,refId,isRead,createTime}>` | `unread=true` 仅未读，`false` 仅已读，省略为全部。按 ID 倒序 |
| PUT `/{id}/read` | 无 | 无 | 非本人或不存在返回 404 |
| PUT `/read-all` | 无 | 无 | 仅作用于自己 |
| GET `/unread-count` | 无 | `number`（`Result<Long>`） | **后端新增**（§12）。当前用户未读通知数 |

未读数用新增的 `GET /api/notifications/unread-count`（§12）。

### 3.9 统计 `/api/stats`（需为团队成员，无权限码）

| 方法 路径 | 请求 | 响应 data |
|---|---|---|
| GET `/team` | `teamId`, `dateFrom?`, `dateTo?`（yyyy-MM-dd，默认最近 7 天） | `TeamStatsVO{completionTrend[{date,taskDone}], totalTasks, doneTasks, completionRate(0–100), overdueTasks, memberTaskDistribution[{userId,nickname,total,done}]}` |
| GET `/leaderboard` | `projectId` | `LeaderboardVO[]{userId,nickname,focusSec}`，秒数降序 |
| GET `/online` | `teamId` | `OnlineMemberVO[]{userId,nickname,level,online,taskTitle,remainMinutes}`，**只返回在线成员** |

### 3.10 操作日志（权限码 `log:view`）

`GET /api/logs?userId?&pageNum&pageSize` → `PageVO<OperationLogVO{id,userId,action,detail,ip,createTime}>`。`detail` 是事件 JSON 字符串，`ip` 恒为 null。
## 4. 权限体系

### 4.1 全局 RBAC【源码】

- 种子数据：角色 `ADMIN`、`USER`；18 个权限码；admin/123456 绑定 ADMIN；**只有 ADMIN 角色绑定了全部 18 个权限码，USER 角色没有绑定任何权限**（`data.sql` 末尾只对 `role_code='ADMIN'` 做 CROSS JOIN）。
- 18 个权限码：`user:manage`、`role:manage`、`team:create`、`team:view`、`team:manage`、`project:create`、`project:view`、`project:update`、`project:archive`、`task:create`、`task:update`、`task:view`、`task:status`、`focus:manage`、`notification:view`、`notification:read`、`stats:view`、`log:view`。
- **实际被强制校验的只有 3 个**：`user:manage`（`/api/users`）、`role:manage`（`/api/roles`、`/api/permissions`）、`log:view`（`/api/logs`）。其余 15 个仅存在于数据库，没有任何接口使用。
- 拦截器每次请求查库校验，权限变更即时生效。无 `@RequirePerm` 的接口只需登录。

对前端的含义：
1. 普通用户的 `GET /api/auth/info` 返回 `permCodes: []`。菜单可见性不能靠 `permCodes` 判断普通业务页面，只能用它判断「用户管理 / 角色权限 / 操作日志」三个管理入口。
2. 如果 ADMIN 通过角色接口给 USER 绑定了权限，只会在 `permCodes` 里出现，不会改变业务接口的可访问性。
3. 一个用户同一时刻只有一个全局角色（`updateRole` 会清掉旧角色）。

### 4.2 团队内职务【源码】

| 操作 | OWNER | MANAGER | MEMBER |
|---|---|---|---|
| 改团队名、重置邀请码、移除成员、调职务、转让 | ✔ | | |
| 创建 / 修改 / 归档项目 | ✔ | ✔ | |
| 创建任务 | ✔ | ✔ | |
| 修改任务（含改派） | ✔ | ✔ | 仅限指派给自己的任务 |
| 更新任务状态 | ✔ | ✔ | 仅限指派给自己的任务 |
| 开始专注 | 仅限指派给自己的任务（任何职务） | | |
| 查看成员 / 项目 / 任务 / 统计 | 团队成员均可 | | |

前端按钮显隐可按此表控制，但所有校验以服务端为准。

### 4.3 令牌与登录态【源码】

- JWT 载荷只含 `sub=userId`、`iat`、`exp`；**不含角色或权限**。
- 无刷新令牌接口，无登出接口。令牌 24 小时到期后只能重新登录。
- `JwtFilter` 只验签和有效期，**不检查用户是否被禁用或删除**。被禁用用户已持有的令牌在到期前仍可调用业务接口，只是无法再登录。【推断：未实测】
- WebSocket 握手只在建立连接时校验令牌，之后令牌过期不会断开连接。

## 5. 业务规则与限制（均来自源码）

### 5.1 团队

- 邀请码 6 位数字，全局唯一，随机生成最多重试 10 次。
- 邀请码在「创建团队」「重置邀请码」响应里返回；**新增后**，`GET /teams/my` 对 OWNER 的团队也返回 `inviteCode`（§12）。`/join`、`PUT /teams/{id}` 仍不含邀请码，MANAGER/MEMBER 看不到邀请码。
- 被移除成员的数据库记录是逻辑删除，再次凭码加入时复用原行并重置为 MEMBER。
- 移除成员不会清理其名下任务；这些任务仍指派给已被移除的用户，该用户也不再能看到它们（任务列表需要团队成员身份）。
- 没有解散团队、没有「退出团队」接口。OWNER 不能被移除，也不能自行降级，只能先转让。

### 5.2 项目

- 归档实现为 `status=0` 加逻辑删除。归档后：项目列表不再返回；`PUT /projects/{id}` 与任务接口对它返回 404；其下任务无法再查询、改状态或开始专注；统计只计入进行中项目。**没有取消归档或查看已归档项目的接口**。
- 项目只能改名称和描述，不能转移团队。

### 5.3 任务

- 状态机：`TODO→DOING`、`DOING→TODO`、`DOING→DONE`。`TODO→DONE`、`DONE→任何状态`、同状态重复提交，都返回 400「不允许的任务状态流转」。**DONE 是终态**，不能重新打开。
- 变更到 DONE 时写入 `doneTime`（服务端当前时间）。
- 创建时：`creatorId` 为当前用户，状态 `TODO`，`assigneeId` 必须是该项目所属团队的成员（否则 403「不是该团队成员」）。
- 修改任务：允许改项目，但目标项目必须在同一团队且进行中（否则 400）。提交的是完整对象，漏传 `priority` 或 `assigneeId` 会 400。
- **没有删除任务、任务评论、任务详情（GET 单个）接口**。任务书 §4 表中提到的"评论"没有对应 API 和表。
- 任务列表必须带 `projectId`，**没有"我在所有项目里的任务"接口**；`mine=true` 只在该项目内过滤。无关键字搜索、无自定义排序，只有创建时间倒序。
- `status` 参数非法值返回 400。

### 5.4 专注

- 一个用户全局只能有一条进行中记录，并发请求靠用户行锁串行化，第二个返回 400「已有进行中的专注」。
- 只能在「指派给自己、所属项目进行中、未完成」的任务上开始。TODO 状态的任务也能开始，**开始专注不会自动把任务改为 DOING**。
- `planMinutes` 只存在服务端内存（`FocusServiceImpl.plans`），不入库。服务重启后进行中记录的计划时长一律恢复为 25 分钟。
- `isCompleted` 完全由客户端上报，服务端不校验是否已经满时长。`durationSec` 按服务端起止时间计算。
- 倒计时到 0 后不自动结束，必须由客户端调用 `/focus/finish`。**如果用户直接关掉浏览器，记录会一直处于进行中**，该用户再次开始会被 400 拒绝，只能调用 `/focus/my` 取出 `ongoing.id` 后手动结束。
- 每 60 秒服务端向团队广播一次 `FOCUS_UPDATED`，由单线程调度器遍历全部进行中记录。
## 6. WebSocket 协议（实际实现）

### 6.1 连接

- 地址：`ws://<host>:8080/api/ws?token=<jwt>`。令牌放在 query 参数，**不支持 `Authorization` 头**。
- 令牌缺失或无效：握手返回 HTTP 401，浏览器侧只会看到连接失败（拿不到状态码和原因）。
- 同一用户可多连接，内存里按用户聚合；第一个连接建立时广播上线，最后一个关闭时广播下线。
- 服务端不主动发心跳，也不主动断开空闲连接。是否会被网关或 Tomcat 空闲超时断开，**未配置也未实测**。
- 无重连、无离线消息补发。断线期间错过的消息只能靠 HTTP 重新拉取。

### 6.2 上行（客户端 → 服务端）

只处理 `{"type":"PING"}`，回复 `{"type":"PONG","data":{}}`（只回给发送的那一个连接）。其它内容和非法 JSON 被静默忽略。

### 6.3 下行信封

统一为 `{"type": string, "data": object}`，**没有 `ts` 字段**（任务书示例也没有）。

| type | 触发 | 接收方 | data 实际字段 |
|---|---|---|---|
| `ONLINE_STATUS` | 用户第一个连接建立 / 最后一个连接关闭 | 该用户所属每个团队的在线成员（含自己），**每个团队各发一条** | `userId`, `online`, `teamId`（新增） |
| `TASK_ASSIGNED` | 创建任务；修改任务且指派人变化 | 新指派人（可能就是操作者本人） | `taskId`, `taskTitle`, `dueTime`（可为 null） |
| `TASK_STATUS_CHANGED` | 任务状态变更 | 指派人 + 创建者（相同则只发一次，含操作者本人） | `taskId`, `status`, `operatorName` |
| `FOCUS_STARTED` | 开始专注（事务提交后） | 任务所属团队全部在线成员（含自己） | `focusId`, `teamId`, `userId`, `nickname`, `taskId`, `taskTitle`, `planMinutes`, `startTime`（`focusId`、`teamId`、`startTime` 为新增） |
| `FOCUS_UPDATED` | 每 60 秒，针对每条进行中记录 | 同上 | `focusId`, `teamId`, `userId`, `remainMinutes`（前两项新增） |
| `FOCUS_ENDED` | 结束专注（首次） | 同上 | `focusId`, `teamId`, `userId`, `durationSec`, `isCompleted`（`focusId`、`teamId`、`isCompleted` 为新增） |
| `PONG` | 收到 PING | 发送者 | `{}` |

消息均在数据库事务提交后发送，推送失败只记日志。

### 6.4 协议缺口（前端设计必须绕开）

1. ~~消息不带 `teamId`~~：**已由后端补充**（§12）。`ONLINE_STATUS`、`FOCUS_*` 现在都带 `teamId`。`TASK_ASSIGNED`、`TASK_STATUS_CHANGED` 仍不带，它们只发给指派人/创建者，不需要团队维度。
2. ~~`FOCUS_*` 缺 `focusId`、`startTime`、`isCompleted`~~：**已由后端补充**（§12）。`startTime` 是无时区的服务端本地时间字符串，仍不应与浏览器时钟直接相减；别人的倒计时用 `planMinutes` 与每分钟的 `FOCUS_UPDATED.remainMinutes` 校正。进入页面时的初始状态用 `GET /api/stats/online?teamId=` 获取。
3. `FOCUS_UPDATED` 的 `remainMinutes` 已向上取整且最低为 0，**精度只有分钟**，秒级动画需要前端自行插值。
4. **没有通知消息**：任务指派/状态变更写入 `notification` 表，但 WebSocket 推送的是 `TASK_ASSIGNED` / `TASK_STATUS_CHANGED`，不含通知 ID、不含未读数。通知中心的列表和未读数仍需 HTTP 拉取；收到 WS 消息后应触发一次重新拉取。
5. `TASK_STATUS_CHANGED` 的 DB 通知只写给**指派人**，而 WS 同时推给指派人和创建者。创建者收到实时提示，但通知中心里没有对应记录；若指派人本人就是操作者，也会给自己写一条通知。
6. 任务改派时，原指派人不会收到任何通知或消息。
7. `NOTICE`（任务书 §7）和 `DUE_SOON`（任务书 §5.11）在源码中**没有任何触发点**，前端不会收到这两类消息，也不会有对应通知记录。
8. 被移除出团队的用户，其已建立的连接保持不变，但后续团队广播按数据库成员关系发送，不会再收到该团队消息。
## 7. 统计与事件

- 事件体：`{eventType,userId,teamId,refId,occurredAt}`。六种 `eventType`：`LOGIN`、`TASK_CREATED`、`TASK_ASSIGNED`、`TASK_STATUS_CHANGED`、`FOCUS_STARTED`、`FOCUS_ENDED`。事务提交后异步发送，Kafka 不可用时只记日志，不影响主业务。
- 消费者写 `operation_log`，再对 `stat_daily` 重算并 upsert。聚合异步，**存在延迟，Kafka 不可用时永久缺失**。
- `/stats/team` 的数据来源分两类：
  - **实时查询任务表**：`totalTasks`、`doneTasks`、`completionRate`（保留 2 位小数，0–100）、`overdueTasks`、`memberTaskDistribution`（无任务的成员也会列出，total=0）。
  - **读 `stat_daily`**：`completionTrend`（按日 `taskDone`，缺失日期补 0）。刚完成任务后趋势图可能晚几秒才更新。
- `stat_daily` 里虽有 `task_created`、`focus_sec`，但**没有任何接口对外返回**。趋势接口只给 `taskDone`。
- `/stats/leaderboard` 以项目为单位，只统计已结束的专注；没有团队级排行，也没有今日/本周维度。
- `/stats/online` 只返回在线成员；离线成员需要结合 `/teams/{id}/members` 展示。`taskTitle` 为 null 且 `remainMinutes=0` 表示没有在本团队专注。
- `operation_log.detail` 是事件 JSON 原文，`ip` 恒为 null。`LOGIN` 事件 `teamId` 为空。

## 8. 任务书与实际实现的差异

| # | 任务书 | 实际实现 | 影响 |
|---|---|---|---|
| 1 | §6.1 `auth/info` 返回"菜单权限码列表" | 返回所有绑定到角色的权限码，且 USER 角色未绑定任何权限 | 普通用户 `permCodes=[]`，见 §4.1 |
| 2 | §3.2 权限码用 `@RequirePerm` 校验 | 18 个码里只有 3 个被使用 | 另 15 个无实际作用 |
| 3 | §6.4 邀请码重置/加入 | 原实现邀请码只在创建与重置响应里出现；现已在 `/teams/my` 对 OWNER 补充返回 | 已解决（§12） |
| 4 | §6.5 归档为"软删除归档" | `status=0` 且逻辑删除 | 归档不可见、不可恢复 |
| 5 | §6.6 `PUT /tasks/{id}` 仅 OWNER/MANAGER 或指派人 | 一致；README 说明指派人可改派、可换同团队项目 | 前端对指派人也要开放编辑 |
| 6 | §6.6 列表参数 `projectId=&mine=&status=` 未说明 `projectId` 是否必填 | `projectId` **必填** | 无法做跨项目"我的任务" |
| 7 | §6.7 开始专注时"向团队广播" | 一致，但广播内容不含 `focusId`、`startTime` | 见 §6.4 |
| 8 | §7 `ONLINE_STATUS` 等"团队在线成员" | 原实现消息不含 `teamId`；现已补充 | 已解决（§12） |
| 9 | §7 `NOTICE` 通知类型；§5.11 `DUE_SOON` | 均无触发点 | 无到期提醒 |
| 10 | §7 信封 `{type,data}` | 一致，无 `ts` | 前端不要依赖服务端时间戳 |
| 11 | §4 MEMBER 可"评论" | 无评论接口与表 | 前端不做评论 |
| 12 | §6.9 `stats/team` "完成趋势、当前完成率、超期数、成员任务量" | 一致 | — |
| 13 | §6.10 日志含 `ip` | `ip` 恒为 null | 日志页不要展示 IP 列，或展示"—" |
| 14 | §6.7 `planMinutes` 任务书未规定存储 | 仅内存，重启后按 25 分钟 | 倒计时展示以 `remainMinutes` 为准 |
| 15 | §5.12 `stat_daily` 含 `task_created`、`focus_sec` | 已存储，但接口不返回 | 趋势图只有"完成数" |
| 16 | §6.2 禁用用户"不可登录" | 只拦截登录，不吊销已签发令牌 | 管理员禁用后用户最多再活 24h |

没有发现任务书要求的接口缺失：任务书的 39 个 API 操作全部在源码中找到对应控制器方法；另有 1 个按本次需求新增（未读数）。上表差异多为"任务书未规定、实现取了某个选择"，不是缺陷。
## 9. 不确定事项与后端能力缺口

### 9.1 不确定事项（需要你确认或实测）

1. **设计资料缺失**：`前端开发文档.txt` 提到「RTC 工业档案设计体系」「FOCUS WORLD」，项目内没有对应的设计规范、色板、字体、插画或原型。根目录唯一的图片 `微信图片_20261215004042_180_1.jpg` 是一张粉橙发色、穿粉色外套的动漫少女插画，看不出是 UI 稿还是头像或角色素材。你已说明该图是**番茄钟（FOCUS WORLD 全局悬浮番茄钟与专注场景）的角色参考图**：粉橙色短发双马尾、红瞳、粉色棒球外套加黄色围巾、蓝色蝴蝶结与星星发饰，背景为黄色斜纹星形。它只用于角色造型和配色参考，不是 UI 稿；RTC 工业档案设计体系的规范文档仍未提供。
2. ~~校验失败 `msg` 的语言~~ **已实测**：全部是英文技术文案，HTTP 均为 400，例如 `must not be blank`、`size must be between 0 and 50`、`list.pageSize: must be less than or equal to 100`、`Required request parameter 'teamId' for method parameter type Long is not present`。前端拦截器对不含中文的 400 文案统一替换为"请求参数有误，请检查后重试"，表单校验以前端规则为准。
3. WebSocket 空闲超时与反向代理行为未知。前端先按「每 25–30 秒发一次 PING、断线指数退避重连」设计。
4. 部署域名由环境变量配置，详见 §2 和前端 README。
5. 后端是否已在本机运行、数据库与 Kafka 是否可用，未检查。README 提到本机 3306 的 MySQL root 密码与默认值不符，需要设置环境变量 `DB_PASSWORD`。
6. 备份包 `RealTimeCollaboration-backup-2026-12-14.zip` 未解压，与当前源码是否一致未核对。
7. `repository/.idea`、`backend/.idea` 里存在两份 IDE 配置，`backend/` 下没有代码，属于遗留目录，不影响前端。

### 9.2 后端能力缺口（前端无法单独解决）

| # | 缺口 | 影响页面 | 前端临时方案 |
|---|---|---|---|
| G1 | ~~无读取邀请码接口~~ **已解决** | 团队设置 | `/teams/my` 对 OWNER 返回 `inviteCode`（§12） |
| G2 | ~~无未读通知数接口~~ **已解决** | 顶栏铃铛 | `GET /api/notifications/unread-count`（§12） |
| G3 | 跨项目任务列表已由本地后端提供 | "我的任务"页 | `GET /api/tasks/mine` 返回分页任务，含团队和项目名称 |
| G4 | 任务/成员无昵称联表 | 任务看板 | 拉成员列表后在前端映射 `assigneeId`、`creatorId` |
| G5 | 本地后端提供单项目查询，任务仍无单条详情接口 | 项目任务深链接 | `GET /api/projects/{id}` 加载项目上下文。通知记录仅含任务 ID，通知中心直接展示记录 |
| G6 | 无任务删除、评论、取消归档、退出团队、解散团队 | 对应入口 | 不做，界面不放这些入口 |
| G7 | 无头像上传与个人资料修改（昵称、头像） | 个人中心 | 只做改密码，头像用 `nickname` 首字母或默认图 |
| G8 | 无登出、无令牌刷新 | 登录态 | 前端清除本地令牌即登出；24h 到期后跳登录 |
| G9 | 非 ADMIN 无法查询用户 | 指派选人 | 只能从团队成员列表选人，已满足需求 |
| G10 | ~~WS 消息缺 `teamId`、`focusId`、`startTime`~~ **已解决** | FOCUS WORLD 实时场景 | 见 §6.3、§12 |
| G11 | 退出浏览器后专注记录悬挂 | 专注 | 启动应用时调用 `/focus/my`；有悬挂记录则提示"继续/结束" |
| G12 | 无到期提醒（`DUE_SOON`） | 通知 | 前端可根据 `dueTime` 在本地标红，不产生通知记录 |

G1、G2、G10 已按你的要求在后端补充（§12）。其余缺口前端可绕过，是否也要补由你决定。

### 9.3 已核实无误的部分

- 40 个 API 操作的路径、方法、参数名和校验规则与 §3 一致，均读自控制器与 DTO。
- 所有错误统一走 `Result` 结构，包含 JWT 过滤器的 401。
- WebSocket 消息类型与字段与 §6.3 一致，均读自发送处。

## 10. 前端架构实施方案

固定技术栈：Vue 3（`<script setup lang="ts">`）、TypeScript、Element Plus、Axios、Vite、Vue Router、Pinia、原生 WebSocket、ECharts（按需）、SCSS。

### 10.1 目录（位于项目根目录 `frontend/`）

```
frontend/
├─ docs/BACKEND_AUDIT.md
├─ .env.development / .env.production   VITE_API_BASE_URL, VITE_WS_URL
├─ src/
│  ├─ api/            按后端控制器拆分：auth、users、roles、teams、projects、tasks、focus、notifications、stats、logs
│  ├─ types/          与 VO/DTO 一一对应的 TS 类型（手写，或由 /v3/api-docs 生成后校对）
│  ├─ utils/http.ts   Axios 实例与拦截器
│  ├─ utils/ws.ts     WebSocket 客户端（连接、心跳、重连、事件分发）
│  ├─ stores/         auth、team、notification、presence、focus、ws
│  ├─ router/         路由表、登录守卫、管理员守卫
│  ├─ layouts/        AppShell（侧栏+顶栏）、AuthLayout
│  ├─ views/          auth、teams、projects、tasks、focus-world、stats、admin
│  ├─ components/     业务组件（TaskCard、MemberChip、PomodoroTimer、FocusFloat…）
│  └─ styles/         tokens.scss、element-overrides.scss、mixins、focus-world 独立样式
```

### 10.2 关键设计决策

1. **HTTP 层**：请求拦截器附加 Bearer；响应拦截器同时处理成功路径与 `error.response.data`（见 §2.1），统一抛出 `{code,msg}`；401 时清令牌并跳登录，但 `/auth/login` 例外；业务 `msg` 用 `ElMessage` 展示，参数校验类 400 的英文技术文案做兜底替换。
2. **类型**：以 §3 的字段表为准手写类型；`isCompleted`、`isRead` 保留后端命名；时间字段类型为 `string`（无时区本地时间），统一经 `utils/datetime.ts` 解析，倒计时一律使用服务端 `remainMinutes`，不与浏览器时钟比较。
3. **认证**：令牌存 `localStorage`，`auth` store 启动时调 `/auth/info` 恢复。管理入口可见性仅依据 `permCodes` 中的 `user:manage` / `role:manage` / `log:view`；业务页面对所有登录用户开放，按钮显隐依据当前团队的 `level`（来自 `/teams/my`）。
4. **WebSocket**：独立 `ws` store 持有单例连接，登录后建立、登出后关闭；每 25 秒 `PING`；断线指数退避重连（1s→30s），重连成功后触发各 store 重新拉取（成员在线、通知未读数、`/focus/my`、`/stats/online`）。消息按 `type` 分发，`ONLINE_STATUS`、`FOCUS_*` 带 `teamId`，presence store 以 `teamId + userId` 为键。
5. **通知**：铃铛未读数用 `GET /api/notifications/unread-count`；收到 `TASK_ASSIGNED` / `TASK_STATUS_CHANGED` 后弹出 `ElNotification` 并重新拉取未读数。
6. **Focus 状态**：`focus` store 保存我的进行中记录；本地倒计时以 `/focus/my` 返回的 `remainMinutes` 为基准在前端秒级递减，到点只提示不自动结束，由用户确认后调用 `/focus/finish`。他人的专注状态来自 `FOCUS_*` 消息和 `/stats/online`。
7. **主题**：Element Plus 以 SCSS 变量覆盖（`@forward 'element-plus/theme-chalk/src/common/var.scss' with (...)`）加 `element-overrides.scss` 对表格、表单、弹窗、标签、分页等做系统化定制；设计 token 放在 `tokens.scss`，具体取值**等待你提供的 RTC 工业档案设计规范**。
8. **FOCUS WORLD**：独立路由与独立样式目录，不使用 Element Plus 默认外观；全局悬浮番茄钟作为 AppShell 内的独立组件，只依赖 `focus` store。
9. **ECharts**：仅在统计页按需引入（折线：完成趋势；柱状：成员任务量；排行条形图），`echarts` 模块使用按需导入以控制包体积。
10. **环境配置**：`VITE_API_BASE_URL`、`VITE_WS_URL` 必须来自 env；开发时固定端口 5173。
## 11. 分阶段开发计划

每个阶段结束都以"可运行、可演示"为交付标准，并与后端联调；阶段之间等你确认再继续。

| 阶段 | 内容 | 依赖 / 验收 |
|---|---|---|
| P0 工程与设计底座（**已完成，未目检**） | Vite + Vue 3 + TS 脚手架；env 配置；Axios 封装；路由骨架；Pinia；SCSS token 与 Element Plus 主题覆盖；全局类型 | 已通过 `vue-tsc` 类型检查与 `vite build`。主题变量用临时取值；开发服务器已启动但本环境无法访问本机端口，未在浏览器里看过页面（见 `frontend/README.md`） |
| P1 认证与外壳（**已完成并联调**） | 登录、注册、改密码；AppShell；路由守卫；管理员入口按 `permCodes` 显隐 | 已在真实后端 + Edge 浏览器上验证，见 §13：admin 看到 3 个管理入口，普通用户看不到且直达 403，伪造令牌被踢回登录页 |
| P2 团队与项目（**已完成并联调**） | 团队列表/创建/加入/改名/重置邀请码；成员管理（职务、移除、转让）；项目列表/创建/编辑/归档 | 已在真实后端 + Edge 上验证，见 §13.5：MEMBER 看不到邀请码和任何管理按钮；刷新后 OWNER 仍能看到邀请码；成员在线状态由 WebSocket 实时更新 |
| P3 任务（已完成并联调） | 项目任务列表、跨项目的我的任务、筛选、创建、编辑、状态流转和分页 | 37/37 通过，见 §13.6 |
| P4 实时与通知（已完成并联调） | 通知中心、顶栏铃铛、任务实时提示与断线重连补拉 | 23/23 通过，见 §13.6 |
| P5 专注与 FOCUS WORLD（已完成并联调） | 任务入口、开始与结束、全局悬浮计时器、团队实时房间、刷新和重连恢复 | 23/23 通过，见 §13.7 |
| P6 统计（已完成并联调） | 团队趋势、完成率、超期、成员任务量、项目排行、在线成员 | 16/16 通过，旁观者无需刷新即可看到完成趋势 +1 |
| P7 管理后台（已完成并联调） | 用户管理、角色与权限绑定、操作日志 | 20/20 通过，普通用户直链守卫及接口 403 已验证 |
| P8 收尾（已完成并联调） | 响应式、空/错/加载态、键盘操作、构建体积及验收文档 | 17/17 通过，完整浏览器回归和生产构建通过 |

### 11.1 需要你确认的决策

1. RTC 工业档案设计体系的规范尚未提供。番茄钟角色已按用户要求采用原图（§9.1-1）。
2. G1、G2、G10 已由后端补充（§12），其余缺口（G3–G9、G11、G12）是否也要补后端，还是前端按 §9.2 的临时方案绕过。
3. 前端是否沿用 `frontend/` 放在项目根目录（已按此约定写入本报告），与 `repository/`（后端 Git 仓库）并列，不放进后端仓库。
4. 是否允许在 P0 阶段使用 `openapi-typescript` 从 `/v3/api-docs` 生成类型作为校对参照（不会替代手写类型）。需要先把后端跑起来。

## 12. 后端补充记录（本次审计后由前端侧修改）

按你的要求补充了 §9.2 里的 G1、G2、G10 三项，均为**向后兼容的新增**：没有删除或改名任何已有字段、接口，已有调用方不受影响。改动在 `repository/` 下，**尚未提交 Git**。

| 缺口 | 改动文件 | 内容 |
|---|---|---|
| G1 邀请码 | `vo/TeamSummaryVO.java`、`mapper/TeamMemberMapper.java` | `GET /api/teams/my` 的每项新增 `inviteCode`；SQL 用 `CASE WHEN tm.level='OWNER'` 只对 OWNER 返回，其它职务为 null |
| G2 未读数 | `controller/NotificationController.java`、`service/NotificationService.java`、`service/impl/NotificationServiceImpl.java` | 新增 `GET /api/notifications/unread-count`，返回当前用户 `is_read=0` 的数量 |
| G10 WS 字段 | `service/impl/FocusServiceImpl.java`、`websocket/WsSessionManager.java` | `FOCUS_STARTED` 增加 `focusId`、`teamId`、`startTime`；`FOCUS_UPDATED` 增加 `focusId`、`teamId`；`FOCUS_ENDED` 增加 `focusId`、`teamId`、`isCompleted`；`ONLINE_STATUS` 对用户所属的每个团队各发一条，并带 `teamId` |

### 12.1 验证状态

- 已验证：`mvn -o -s .mvn-settings.xml test` 编译通过，原有 4 个聚合单元测试通过。
- **未验证**：没有启动应用，没有连接 MySQL/Kafka，没有请求新接口，没有用 WebSocket 客户端实测消息内容。`scripts/self-test.py` 没有运行，也没有为新增内容补测试。
- 行为变化提示：`ONLINE_STATUS` 以前对"同时在多个相同团队里的人"每个团队也各发一次（内容相同），现在每条带有不同的 `teamId`，数量不变。

### 12.2 前端使用约定

- 邀请码：只在 OWNER 的团队卡片/设置页显示 `inviteCode`；为 null 时不渲染该区域。重置后用返回的 `TeamVO.inviteCode` 刷新本地缓存。
- 未读数：登录后、WS 重连后、收到 `TASK_ASSIGNED` / `TASK_STATUS_CHANGED` 后、标记已读后各调用一次。
- FOCUS WORLD：以 `focusId` 作为场景里角色/番茄钟的稳定键，以 `teamId + userId` 判断归属；`FOCUS_ENDED.isCompleted` 为 1 播放完成动画，0 播放中断动画。

## 13. 联调记录（2026-12-15）

### 13.1 环境

- 后端：用当前源码（含 §12 改动）重新打包，`java -jar` 启动在 8080；数据库是工作目录内的隔离测试实例 `127.0.0.1:3307`（不是本机 3306）；Kafka 是测试依赖启动的内嵌 KRaft（`localhost:61270`）。
- 前端：Vite 开发服务器 5173，`/api` 代理到 8080，WebSocket 直连 `ws://localhost:8080/api/ws`。
- 浏览器：Edge（无头），用 Playwright 驱动。测试用的 Playwright 脚本放在系统临时目录，**没有放进项目**；接口契约核对脚本放进了项目：`frontend/scripts/api-contract-check.mjs`（`npm run check:api`）。
- 测试在数据库里留下了带随机后缀的用户、团队、项目和任务（测试库，未清理）。

### 13.2 结果

| 检查 | 结果 |
|---|---|
| 接口契约（经 Vite 代理，31 项） | 31/31 通过：注册登录、团队与邀请码、加入、任务创建/指派/状态机、通知与未读数、专注开始/重复/结束、统计、权限 403、管理员接口、Kafka 消费写入操作日志 |
| WebSocket（含 §12 新字段） | `ONLINE_STATUS`、`FOCUS_STARTED`、`FOCUS_ENDED` 的 `teamId`、`focusId`、`startTime`、`isCompleted` 均实际收到；`TASK_ASSIGNED`、`TASK_STATUS_CHANGED`、PING/PONG 正常 |
| 浏览器 P1 流程（16 项） | 16/16 通过：未登录跳转并保留 redirect、错误密码提示、admin 登录与 3 个管理入口、WS 状态点变绿、退出登录、注册自动登录、普通用户无管理入口且直达 403、改密码、伪造令牌被踢回、站内 redirect 过滤 |

### 13.3 联调中发现并已修复的前端问题

1. **Vite 冷启动白屏**：Element Plus 的样式入口在模板转换阶段才被发现，开发服务器运行中反复重新预构建，路由懒加载的 `AppShell.vue` 请求失败（504 Outdated Optimize Dep）。已在 `vite.config.ts` 提前声明全部样式入口，并给路由加 `onError`：懒加载失败时整页刷新一次。
2. **Element Plus 覆盖样式被后加载的组件样式盖掉**：侧栏背景、选中菜单文字颜色错误。已把 `element-overrides.scss` 包在 `body` 下提高优先级，并显式设置菜单变量。
3. **页头标题被裁切**：`<p>` 默认外边距撑高了标题区。已清除。

### 13.4 初次联调范围

- 没有对 `npm run build` 的产物做浏览器测试（只验证了开发服务器）。
- 没有在 Chrome、Firefox、Safari 上测试，也没有测试窄屏（登录页有 820px 以下的单栏样式，未看过）。
- WebSocket 断线重连、令牌过期后的重连放弃，只有代码，没有实际断网测试。
- 除登录、注册、外壳、改密码、团队与项目外，其它页面还是占位，P3 起实现。

### 13.5 P2 联调记录（2026-12-15）

两个独立浏览器会话（所有者 A、成员 B）对真实后端跑完整流程，25/25 通过，并已把脚本放进项目（`frontend/e2e/`，`npm run e2e`）：

| 流程 | 验证点 |
|---|---|
| 团队 | 新用户空状态；创建团队后看到邀请码；刷新后邀请码仍在（`/teams/my` 对 OWNER 返回）；重命名；错误邀请码提示"邀请码不存在"；B 凭码加入 |
| 权限显隐 | MEMBER 看不到邀请码、重命名、成员操作列、项目创建/编辑/归档；被设为管理员后下拉显示管理员 |
| 项目 | 创建、编辑、归档（归档后列表为空）；卡片进度 0/0 |
| 实时 | A 看到 B 在线；B 关闭页面后，A 不刷新就看到 B 变离线（`ONLINE_STATUS.teamId` 起作用） |
| 所有权 | A 转让给 B 后 A 变管理员、邀请码面板消失；B 看到邀请码并移除 A；A 随后访问团队页提示"不是成员"，团队列表为空 |
| 页面健康 | 无未处理异常，无"未解析组件/指令"警告（`v-loading` 指令可用） |

联调中发现并修复：

1. **标签对比度不足**：浅色 `el-tag` 在纸张底色上几乎看不见（所有者的琥珀色、"我"标记）。职务改用自定义 `LevelTag`（所有者琥珀底墨字、管理员蓝底、成员描边），"我"标记改为墨底。
2. 团队页顶栏职务标签原先显示英文 `OWNER`，现与其它页面统一为中文。

已知限制：团队列表卡片不展示成员数和项目数（后端 `/teams/my` 没有这两个字段）；没有"退出团队"和"解散团队"（后端无接口）；被移除成员名下的任务仍保留（后端行为，界面已在移除确认框中说明）。

### 13.6 P3/P4 接手验收（2026-12-15）

- P3 在本地真实后端复跑任务浏览器脚本，37/37 通过。`8080/v3/api-docs` 已提供项目详情、跨项目任务和未读计数三个接口，前端继续使用现有本地后端实现。
- P4 接入通知中心、顶栏未读计数和任务事件提示。持久化列表和计数由 HTTP 返回，收到 WebSocket 事件、重连或标记已读后刷新；任务创建者收到状态推送时，仍以接口返回的实际未读数为准。
- P4 浏览器自测 23/23 通过，覆盖双会话实时指派、状态变更、断线期间通知的补拉、未读计数、筛选和边界分页。通知中心按后端记录展示内容，通知记录只有任务 ID，目前缺少单任务详情接口。
- `npm run e2e` 已纳入 P3/P4，两组与认证和团队测试合计 101 项通过。`npm run build` 通过。

### 13.7 P5 接手验收（2026-12-15）

- 本地真实后端和两个 Edge 会话，`node e2e/focus.e2e.mjs` 通过 23 项。验证任务预选、1 分钟专注、路由切换和刷新恢复、队友实时入场、真实每分钟消息、归零待确认、完成和中断。P5 已纳入 `npm run e2e`。
- 本地秒级倒计时从服务器返回的剩余分钟开始，使用浏览器单调计时，每次收到服务器分钟更新时校正。团队房间直接展示服务器的剩余分钟及实时完成或中断反馈。
- 前端调用 `/focus/my` 恢复自己的进行中记录，换团队或重连时用 `/stats/online` 恢复所选团队的场景。刷新后秒数精度由后端剩余分钟字段决定，后端重启后的 25 分钟回退规则继续生效。
- 专注计时器和全局悬浮番茄钟使用用户提供的原图，前端素材位于 `src/assets/focus-character.jpg`。成员卡片显示各自的昵称首字。页面截图位于 `e2e/.screenshots/p5-01-focus-world.png`。

### 13.8 P6–P8 接手验收

- P6：`node e2e/stats.e2e.mjs` 16/16 通过。用第三个团队成员验证任务从待办流转至完成后，趋势增加 1，完成率变为 100%。同时验证默认 7 天、单日筛选、项目排行、实时在线和跨团队数据隔离。
- P7：`node e2e/admin.e2e.mjs` 20/20 通过。包含已有管理员、普通账号和仅有 `user:manage` 的委派账号。只有角色管理权限才可读取角色列表，委派账号使用 ID 修改角色。禁用会拒绝新登录，现有令牌继续有效至到期。
- P8：`node e2e/responsive.e2e.mjs` 17/17 通过。320px 下表格在容器内滚动。验证键盘展开图表数据、打开和关闭管理对话框，以及模拟列表接口 403 后可重试恢复。用本地配置构建的静态产物在现有本地站点同源冒烟通过 6/6，验证真实统计、图表加载、管理路由和 WebSocket。
- `npm run build`、`npm run e2e`（177/177）及 `npm run check:api`（38/38）通过。此次浏览器验收使用 Edge。
