# RealTimeCollaboration

团队项目协作管理系统，提供团队与项目、任务流转、实时通知、专注计时、团队统计和权限管理。前端采用 Vue 3、TypeScript、Element Plus、Pinia、ECharts 和 Vite，后端采用 Spring Boot 3.2、Java 17、MySQL 8、MyBatis-Plus、JWT、WebSocket 和 Kafka。仓库根目录为后端，frontend 子目录为前端，最终数据库共 13 张表。

## 当前进度

### 灵动岛消息通知（2026-12-29）

- PC 工作台收到团队聊天消息时，黑金胶囊从收起态展开，展示发送人、团队和摘要，约 4.5 秒后回缩。页面在后台时使用浏览器桌面通知，点击通知进入对应会话，未授权通知时使用页面标题未读提示。
- Android APK 前台使用同一套灵动岛动画，切到后台后通过原生通知桥接显示团队聊天系统通知，点击通知回到对应会话。应用内版本为 1.0.5，发布包版本为 v0.1.18.2。
- 构建自验：`npm.cmd run typecheck && npm.cmd run build`、`npm.cmd run build:apk`、`mvn.cmd -o -s .mvn-settings.xml test` 均通过。APK 签名校验通过，服务器包同步更新前端静态文件。

### 番茄钟个人等级（2026-12-29）

- 网页和 uni-app 通过 `GET /api/focus/my` 的 progress 读取累计经验、等级、本级经验、升级门槛和余秒。完成或中断后更新，个人经验跨团队累计。
- 决策与原因：有效秒数合计后每满 60 秒得 1 XP，余秒结转。首级需要 25 XP，每级再增加 5 XP。按服务端已结束记录汇总，避免重复结束、刷新或多端登录造成重复奖励。新记录按计划封顶，旧已结束记录沿用实际时长，旧进行中记录回退到 25 分钟。
- 旧库部署前运行 [专注升级脚本](sql/upgrade-focus.sql)。本地 Maven 测试、网页构建、uni-app H5 和 App 构建通过。Edge 登录后在 /focus 验证真实历史经验和 375px 布局。



### 团队聊天（2026-12-29）

工作台「团队聊天」默认显示全部团队，按团队新建私聊或群聊。支持文本消息、分会话草稿、历史翻页、实时更新和未读数。已有库升级见 [Windows 部署说明](deploy/windows/README.md)，增量脚本为 [sql/upgrade-chat.sql](sql/upgrade-chat.sql)。

- 自验使用 `mvn.cmd -o -s .mvn-settings.xml package`、`npm.cmd --prefix frontend run build`（含类型检查）通过，`curl.exe -I http://127.0.0.1:8080/swagger-ui/index.html` 可检查 Swagger。
- 独立 MySQL 库四账号实测通过。两人在 A、B 团队分别发起私聊，反向并发创建复用同一会话，读 A 后 B 仍未读。跨团队邀请、会话外读写、移除后读取均被拒绝。WebSocket 仅通知有效会话成员。
- Edge 桌面及 375×750 视口实测通过。切换会话检查草稿，发送文本，窄屏返回列表并选择队友建群。

#### 决策与原因

团队角色负责成员管理。聊天正文需同时满足当前团队成员和会话成员关系。移出团队时取消群聊资格、关闭涉及该成员的私聊，重新加入后需重新建立会话，防止读取离队期间的群消息。私聊以团队 ID 与排序后的双方 ID 唯一定位。HTTP 负责写入，事务提交后 WebSocket 推送会话标识，客户端重新鉴权获取正文并按消息 ID 去重。



移动端与迁移准备（2026-12-29 本机验收）。手机浏览器与电脑共用 Vue 生产构建。900px 及以下使用底部导航，管理员点头像进入管理页。任务、成员和管理列表自动切换为可操作卡片。任务编辑使用手机原生日期时间控件。

- 后端执行 `mvn -o -s .mvn-settings.xml package`，8/8 通过。前端执行 `npm run build`，类型检查和生产构建通过。
- 浏览器测试使用指向隔离数据库与 Kafka 的预览服务。在 frontend 下将 `RTC_WEB` 设为该服务的根地址，执行 `npm run e2e`（190/190）、`npm run e2e:mobile`（14/14）和 `npm run check:api`（38/38）。这些脚本会创建业务数据。若另设 `RTC_API` 或 `RTC_WS`，契约测试优先使用相应覆盖值。
- 在仓库根目录用 `python scripts/package-server.py` 生成 `target/rtc-server.zip`。解压校验、生成两种安装配置、独立新库建表与管理员登录已通过。Linux 站点部署及存量数据搬迁步骤见 [服务器迁移说明](deploy/README.md)。

2026-12-22 本地清理与安全修复：已删除测试用户、团队、项目、任务、通知和专注记录，仅保留 admin、ADMIN/USER 角色及权限基础数据。管理员不能修改自己的状态或角色，禁用其他用户后其已有 JWT 会立即失效，后续请求和再次登录均返回 401。用户搜索增加用户名/昵称组合条件和 ID 稳定排序，项目与任务列表增加 ID 定序。首页公开启动素材已同时从 JWT 过滤器和权限拦截器放行，缺少私有素材时返回 404 并继续使用前端内置场景。数据库备份位于 target/collab-backup-before-user-cleanup-20261222.sql。本轮自测：mvn -o -s .mvn-settings.xml test 8/8 通过，mvn -o -s .mvn-settings.xml -DskipTests package 通过，npm.cmd run build 通过，Swagger HTTP 200，管理员登录成功，管理员自禁用 HTTP 400，禁用验证账号登录和旧 JWT 均返回 HTTP 401，清理后用户列表总数 1，前端 Vite 代理经 8080 登录 HTTP 200。

2026-12-15 全项目自检与修复验收通过。本轮后端 Maven verify 的 4 项单元测试通过，HTTP 自测通过 85 项检查，覆盖全部 42 个 API 操作。前端锁文件离线安装、类型检查和生产构建通过，真实接口契约检查 38/38 通过。浏览器完整回归九组 182/182 通过，包含新增 5 项请求竞态检查。

- 工作包 1 工程代码、12 张表 DDL、初始化数据脚本和讲解文档已完成，Maven 编译打包通过。
- 自测 `java -jar target/real-time-collaboration-1.0.0-SNAPSHOT.jar`，应用启动成功。
- 自测 `Invoke-WebRequest http://localhost:8080/swagger-ui.html`，HTTP 200。
- 自测 `Invoke-WebRequest http://localhost:8080/v3/api-docs`，HTTP 200。
- 数据库脚本已在工作目录下隔离启动的 MySQL 8.0.44 测试实例（3307 端口）执行，验证得到 12 张表、18 个权限码和 ADMIN 的 18 条权限关联。本机既有 MySQL 3306 端口的 root 密码与任务书默认值不符，因此未更改该实例。
- 自测 SQL：`mysql --host=127.0.0.1 --port=3307 --user=root --password --execute="source sql/schema.sql"`，执行成功；随后同样执行 `source sql/data.sql`，初始化成功。
- 自测应用：`java -jar target/real-time-collaboration-1.0.0-SNAPSHOT.jar --server.port=8081 --spring.datasource.url=<本机 collab JDBC URL>`，启动成功；`Invoke-WebRequest http://localhost:8081/swagger-ui.html` 和 `/v3/api-docs` 均返回 HTTP 200。
- DDL 决策：关系表保留联合唯一键，重复关联通过恢复 `deleted=0` 重用原记录。角色权限重绑采用物理删除旧关联后批量插入。
- `operation_log` 延后至工作包 7 创建。
- 工作包 2 认证与 RBAC 已实现，Maven 编译打包通过。
- 自测命令 `curl.exe -L -o NUL -w "%{http_code}" http://localhost:8081/swagger-ui.html` 和 `curl.exe -o NUL -w "%{http_code}" http://localhost:8081/v3/api-docs`，均返回 HTTP 200。
- 自测命令 `curl.exe -X POST http://localhost:8081/api/auth/login -H "Content-Type: application/json" --data-binary "@target/admin-login.json"`，admin 登录成功并返回 ADMIN 角色；携带该令牌请求 `GET /api/auth/info` 返回 18 个权限码。
- 自测命令 `curl.exe -X POST http://localhost:8081/api/auth/register -H "Content-Type: application/json" --data-binary "@target/register-test-user.json"`，普通账号注册和登录成功；该账号携带令牌请求 `GET /api/users?pageNum=1&pageSize=10` 返回 HTTP 403。
- 自测命令 `curl.exe http://localhost:8081/api/users?pageNum=1&pageSize=10 -H "Authorization: Bearer <ADMIN_TOKEN>"` 和 `curl.exe http://localhost:8081/api/roles -H "Authorization: Bearer <ADMIN_TOKEN>"`，均返回 HTTP 200；未携带令牌请求 `/api/auth/info` 返回 HTTP 401。
- 决策与原因：用户管理的角色设置为单个全局角色，因此更新时先逻辑删除该用户现有关联，再恢复或插入目标关联；团队内 OWNER/MANAGER/MEMBER 权限留在后续业务 Service 校验。
- 工作包 3 团队、成员与项目接口已实现，Maven 编译打包、应用启动、Swagger 页面和 OpenAPI 文档均通过。
- 自测命令 `curl.exe -X POST http://localhost:8081/api/teams -H "Content-Type: application/json" -H "Authorization: Bearer <OWNER_TOKEN>" --data-binary "@target/create-team.json"` 创建团队返回 200 并生成六位邀请码；`curl.exe -X POST http://localhost:8081/api/teams/join ...` 加入成功；`curl.exe http://localhost:8081/api/teams/1/members ...` 返回双方成员。
- 自测 OWNER 创建、改名、重置邀请码、调整职务、移除成员、转让 OWNER 均返回 200；移除后重新加入复用了原 `team_member` 行并恢复 `deleted=0`。
- 自测命令 `curl.exe -X POST http://localhost:8081/api/projects ...` 由 OWNER/MANAGER 创建项目成功；由 MEMBER 创建项目返回 HTTP 403；`curl.exe http://localhost:8081/api/projects?teamId=1 ...` 返回项目任务统计；`curl.exe -X PUT http://localhost:8081/api/projects/1/archive ...` 归档成功且项目不再出现在活动列表。
- 决策与原因：成员列表中的 `online` 在 WebSocket 工作包完成前返回 `false`，后续接入同一内存连接管理器以反映真实在线状态。
- 工作包 4 任务模块已实现，Maven 离线编译打包通过，任务列表支持项目、指派人和状态筛选及分页。
- 自测 `Invoke-WebRequest http://localhost:8081/swagger-ui.html` 与 `Invoke-WebRequest http://localhost:8081/v3/api-docs`，均返回 HTTP 200。
- 自测命令 `curl.exe -X POST http://localhost:8081/api/tasks -H "Authorization: Bearer <ADMIN_TOKEN>" -H "Content-Type: application/json" --data-binary "@target/wp4-task.json"`，创建返回 HTTP 200；状态更新请求体使用 `target/wp4-done.json` 与 `target/wp4-doing.json`，TODO 直接转 DONE 返回 HTTP 400，TODO→DOING→DONE 均返回 HTTP 200 且写入 doneTime。
- 自测命令 `curl.exe "http://localhost:8081/api/tasks?projectId=3&mine=true&status=DONE&pageNum=1&pageSize=10" -H "Authorization: Bearer <ADMIN_TOKEN>"`，返回 HTTP 200 和 3 条 DONE 任务；通知表随创建、指派变更和状态变更写入记录。
- 决策与原因：任务只能在同一团队的活动项目间调整，避免更换项目时绕开团队成员与职务边界；工作包 8 契约核对后，被指派人也可按第 6.6 节接口更新同团队项目和指派对象。
- 工作包 5 WebSocket 通知已实现，包含 JWT 握手校验、按用户多端会话管理、在线状态广播、心跳 PING/PONG、任务指派和状态变更定点推送。
- 自测 `mvn -o -s .mvn-settings.xml -DskipTests package` 编译打包成功，启动后 Swagger `/swagger-ui.html` 与 `/v3/api-docs` 均返回 HTTP 200。
- WebSocket 自测连接 `ws://localhost:8082/api/ws?token=<JWT>` 成功，收到 `ONLINE_STATUS`；发送 `{"type":"PING"}` 收到 `PONG`；创建任务收到 `TASK_ASSIGNED`，变更状态收到 `TASK_STATUS_CHANGED`，关闭连接后成员列表 online 变为 false。
- 决策与原因：同一用户的多个 WebSocket 连接共享在线状态，只有最后一个连接关闭时才广播下线，避免多端登录互相误判。
- 工作包 6 已完成专注开始、结束、我的专注、每分钟服务端广播，并补齐第 6.8 节通知分页和已读接口。
- 自测 `mvn -o -s .mvn-settings.xml -DskipTests package` 成功，8083 测试实例启动成功，`curl.exe -L http://localhost:8083/swagger-ui.html` 与 `/v3/api-docs` 返回 200。
- curl 自测 `POST /api/focus/start {taskId:5,planMinutes:2}` 两个并发请求得到 200、400，数据库仅创建一条进行中记录；`GET /api/focus/my` 正确返回进行中记录和今日秒数。
- curl 自测 `POST /api/focus/finish {focusId:1,isCompleted:0}` 越权请求返回 403，本人结束返回 200、durationSec=2，重复结束返回相同结果。原生 WebSocket 客户端收到 FOCUS_STARTED、定时 FOCUS_UPDATED 和 FOCUS_ENDED。
- curl 自测通知列表、单条已读、全部已读通过，越权操作其他用户通知返回 404，全部已读后 unread=true 总数为 0。本轮共完成 22 项 HTTP 检查并验证心跳、任务推送和断线广播。
- 决策与原因：已审核 DDL 未包含计划分钟字段，因此 planMinutes 存放在单机内存，重启后进行中记录按 25 分钟恢复倒计时；专注实际时间始终以数据库起止时间计算。倒计时到零继续显示 0，由 finish 明确结束并保存是否完成。今日累计按本机 Asia/Shanghai 时区截取当天交集，包含进行中秒数。
- 已完成包文件改动及原因（工作包 6）：UserMapper 增加用户行锁以保护并发专注开始，TaskMapper 增加任务所属团队查询以支持结束及定时广播；新增 AfterCommit 用于事务提交后安全发送消息。
- 工作包 7 已接入全部六类 Kafka 事件、操作日志写入、stat_daily 聚合及团队统计、专注排行、在线专注接口，operation_log DDL 已追加并应用测试库。
- 自测 `mvn -s .mvn-settings.xml test`，4 项聚合单元测试全部通过；`mvn -o -s .mvn-settings.xml -DskipTests package` 打包成功。使用 Spring Kafka 测试依赖启动单节点 KRaft broker 后启动 8085 实例，Swagger 页面与 OpenAPI 返回 200。
- curl 自测 `GET /api/stats/team?teamId=8` 在完成任务前返回超期数 1、完成数 0，TODO→DOING→DONE 后返回完成数 1、完成率 100%、超期数 0、当日趋势完成数 1。
- curl 自测 `GET /api/stats/leaderboard?projectId=9` 返回该成员累计 2 秒；专注进行中请求 `GET /api/stats/online?teamId=8` 返回任务标题和剩余 1 分钟；开始日期晚于结束日期返回 400。数据库查询确认 stat_daily 中 task_done=1、task_created=1、focus_sec=2（分属创建者与被指派人），operation_log 含六类事件。
- 决策与原因：五字段 Kafka 消息保持任务书原样，聚合按关联的数据库记录和发生日期重算再 upsert，完成量归属被指派人、创建量归属创建者，专注时长归入结束日期；改派已完成任务会刷新原指派人的统计。LOGIN 的 teamId 为空，只写日志；契约未带 IP，因此日志 ip 为空。
- 决策与原因：统计默认最近 7 天，完成趋势含零值日期，当前完成率和超期数基于活动项目，历史按日统计保留。Kafka 发送同步异常和异步失败均记录日志，主业务继续返回结果。
- 已完成包文件改动及原因（工作包 7）：AuthServiceImpl、TaskServiceImpl、FocusServiceImpl 增加六类事件调用；TaskMapper 增加行锁防止并发状态流转重复生效；TaskServiceImpl 将 WebSocket 发送推迟到事务提交后；application.yml 增加 Kafka 连接与超时；schema.sql 追加 operation_log。

- 工作包 8 已完成日志分页、Swagger JWT 授权入口、实际页面截图、启动说明与可重复运行的 curl 自测脚本。
- 最终自验命令 `python scripts/self-test.py 8086` 通过 82 项 HTTP 检查，覆盖当时检查的 39 个 API 操作和 2 个文档入口，并验证 WebSocket 心跳、多端推送、在线状态、专注开始、每分钟更新与结束广播。
- 最终链路已通过注册→登录→建团队→邀请码加入→建项目→建任务→指派→执行→完成→统计。该轮 teamId=12、projectId=15、taskId=12、当日完成数 1、完成率 100%、专注时长 58 秒。请求状态结果保存在忽略目录 `target/final-http-results.json`，摘要保存在 `target/final-results.json`。
- 故障自验使用不可连接的 Kafka 地址 `127.0.0.1:61999`，登录、创建团队、创建项目、创建任务均返回 HTTP 200，发送失败写日志。跨域预检 OPTIONS `/api/users` 携带 Origin `http://localhost:5173` 返回 HTTP 200。
- 最终构建 `mvn -o -s .mvn-settings.xml -DskipTests package` 成功，`mvn -o -s .mvn-settings.xml test` 的 4 项聚合测试通过。Swagger 页面和 OpenAPI 文档返回 HTTP 200，实际截图位于 `docs/swagger-ui.png`。

### 本轮全项目自检与修复

- 正式前端源码纳入 `frontend/`，包含用户提供的番茄钟角色原图、依赖锁文件、接口检查和浏览器回归脚本。此前工作台外层的前端未被 Git 跟踪，本次统一交付。
- 修复快速切换任务筛选、项目和团队时旧响应覆盖当前页面的问题。页面卸载后使未完成请求失效，认证及团队状态在退出登录后拒绝旧请求回写。
- 团队外壳与详情页同时加载团队列表时复用进行中的请求，修复刷新详情页偶发不显示成员的问题。
- 401 处理核对请求所属令牌，旧账号的延迟响应不会清除新账号会话，当前账号失效时仍正常清理并跳转登录。
- 后端自测补齐项目详情、我的任务、通知未读数 3 个接口的断言，`python scripts/self-test.py 8080` 通过 85 项 HTTP 检查，覆盖 42 个 API 操作。
- 最终链路通过注册→登录→建团队→邀请码加入→建项目→建任务→指派→执行→完成→统计。本轮 teamId=82、projectId=79、taskId=173，完成率 100%，当日完成数 1，专注累计 5 秒。
- `mvn -o -s .mvn-settings.xml verify` 通过，4 项单元测试零失败。`.mvn-settings.xml` 是本机配置，已被忽略，普通环境使用 `mvn verify`。
- `cd frontend` 后执行 `npm ci --offline --no-audit --no-fund` 和 `npm run build` 均通过。入口 JavaScript 为 93.21 kB gzip，统计页按需加载 JavaScript 为 184.00 kB gzip。
- 本轮后端端口 8080，隔离 MySQL 端口 3307，Kafka 使用本机测试 broker。`curl.exe -L -o NUL -w "%{http_code}" http://localhost:8080/swagger-ui/index.html` 返回 200，`/v3/api-docs` 返回 200。下方各工作包保留了其完成时使用的端口与历史结果。
- 生产构建使用默认 `.env.production`，通过 `npm run preview -- --host 127.0.0.1 --port 4174` 验证 HTTP 和 WebSocket 同源代理。PowerShell 设置 `$env:RTC_API='http://127.0.0.1:4174/api'`、`$env:RTC_WS='ws://127.0.0.1:4174/api/ws'` 后执行 `npm run check:api`，38/38 通过。
- PowerShell 设置 `$env:RTC_WEB='http://127.0.0.1:4174'` 后执行 `npm run e2e`，九组 182/182 通过，认证 16、团队项目 25、任务 37、通知 23、专注 23、统计 16、管理后台 20、响应式与键盘 17、请求竞态 5。覆盖真实 WebSocket 每分钟广播、跨账号切换、页面刷新与 320px 窄屏。
- `.gitignore` 补充构建目录、本地配置、截图及 Python 缓存排除，提交前检查暂存文件和敏感配置。

### 2026-12-17 首页视觉与本机数据清理

- 首页保留现有角色插画，改为原创的工业档案与轻科幻协作开场页，移除虚构的任务名称、成员缩写、百分比、倒计时和通知姓名。
- 本机测试库已清理团队、成员关系、项目、任务、专注记录、通知和日统计数据，保留用户、角色、权限和管理员账号。清理前 SQL 备份位于 `target/collab-backup-before-business-cleanup-20261216.sql`。
- 路由修复：根路径 `/` 独立展示开场页，业务路径 `/teams`、`/my-tasks`、`/stats` 等仍由登录保护，未登录访问 `/teams` 跳转 `/login?redirect=/teams`。
- 本地自测：`npm.cmd run build` 通过，浏览器访问 `/` 标题为“让团队的每一步都被看见。”，页面错误数为 0；320px 视口无横向溢出；未登录访问 `/teams` 正确跳转登录页。
- 素材决策：已检查现有项目素材并参考官方官网的构图方向，未复制第三方角色、页面代码或受版权保护的官网素材。图像生成请求未返回可落盘文件，因此当前使用已有角色插画和原创 CSS 场景层，保证构建可复现。
- 首页启动页二次调整：按游戏官网入口的视觉节奏重做为全屏暗场、巨型 RTC 标识、中心定位核心、远景地平线、扫描纹理和底部加载线。首页不再引用角色插画，角色继续只用于番茄钟页面。参考官方站点的构图与动效逻辑，未抓取或提交官方原始素材。
- 私有素材模式：启动页通过 `/api/public/boot-background.webp` 从后端读取图片。图片位于 Git 忽略的 `private-assets/`，支持 WebP、PNG 与 JPEG，并放在前端 `dist/` 以外，对局域网设备可见，不会进 GitHub。Vite 已启用局域网监听和开发代理 Origin 处理。缺图时使用 CSS 场景。说明见 `docs/LOCAL-MATERIALS.md`。
- 本次自验于 2026-12-17 完成：仓库前端与工作台前端的 `npm.cmd run build` 均通过，`mvn -o -s .mvn-settings.xml test` 8 个测试全部通过。`git check-ignore` 确认启动图文件被排除；目前未放入实际图片，所以尚未用手机做实网验收。

## 启动步骤

### 环境与数据库

使用 JDK 17、Maven 3.9、MySQL 8、Kafka 3.6 KRaft。默认应用端口 8080，MySQL 端口 3306，数据库 collab，Kafka 地址 localhost:9092。初始化账号为 admin，初始密码为 123456。

在仓库目录执行数据库脚本，`--password` 会交互式读取本机密码。schema.sql 用于首次建库建表，data.sql 用于初始化角色、权限和管理员。升级已有工作包 1 数据库时，仅执行 schema.sql 末尾新增的 operation_log 建表语句，然后按需执行 data.sql。

```powershell
mysql --host=127.0.0.1 --port=3306 --user=root --password --default-character-set=utf8mb4 --execute="source sql/schema.sql"
mysql --host=127.0.0.1 --port=3306 --user=root --password --default-character-set=utf8mb4 --execute="source sql/data.sql"
```

application.yml 通过 `${DB_PASSWORD:123456}` 读取数据库密码，本机密码通过环境变量设置。JWT 签名使用 JWT_SECRET，开发默认值是配置文件中的占位文本。自定义签名值使用至少 32 字节的随机字符串，或者以 `base64:` 为前缀提供至少 32 字节的 Base64 值。

### Kafka 单节点 KRaft

下载 Apache Kafka 3.6.2 的 Scala 2.13 二进制发行包，在解压目录首次初始化存储并启动。示例使用发行包自带的 `config/kraft/server.properties`，监听 localhost:9092。[Kafka 发行包](https://archive.apache.org/dist/kafka/3.6.2/)

```powershell
$kafkaClusterId = & .\bin\windows\kafka-storage.bat random-uuid
& .\bin\windows\kafka-storage.bat format --cluster-id $kafkaClusterId --config .\config\kraft\server.properties
& .\bin\windows\kafka-server-start.bat .\config\kraft\server.properties
```

应用启动时会创建单分区、单副本主题 collab-events，消费者组为 collab-statistics。主题事件仅包含 eventType、userId、teamId、refId、occurredAt。Kafka 暂时不可用时，业务请求仍按数据库结果返回，发送失败可在应用日志中查看。

### 编译与运行应用

```powershell
mvn test
mvn -DskipTests package
java -jar target/real-time-collaboration-1.0.0-SNAPSHOT.jar
```

通过 DB_PASSWORD、SPRING_DATASOURCE_URL、KAFKA_BOOTSTRAP_SERVERS、JWT_SECRET 设置本机配置。本轮全项目自检采用工作目录内的隔离 MySQL 3307、应用 8080，以及测试依赖启动的单节点 KRaft。工作包 8 的历史验收应用端口为 8086。application.yml 使用本地 MySQL 3306 默认配置。

`COLLAB_ALLOWED_ORIGINS` 同时配置 HTTP CORS 和 WebSocket 握手允许的前端来源，默认为 `http://localhost:5173`。部署时填写实际站点来源，多个值用逗号分隔，例如 `https://rtc.example.com,http://localhost:5173`。

部署配置验收使用编译后的 JAR。Swagger 返回 HTTP 200。列出的两个来源均通过 HTTP 预检和带令牌的 WebSocket 握手，未列出的跨域来源在两条链路均返回 403。

### 前端启动与构建

使用 Node.js 22.12 或更高版本及 npm，在仓库根目录执行。后端先运行在 8080。

```powershell
cd frontend
npm ci
npm run dev
```

开发入口为 `http://localhost:5173`，Vite 监听局域网网卡，手机和平板可通过运行电脑的局域网 IP 加端口 5173 访问。HTTP 与 WebSocket 均通过 Vite 代理到后端，局域网 Origin 会在代理中转换为开发环境已允许的本机来源。构建和预览执行以下命令。

```powershell
npm run build
npm run preview -- --host 127.0.0.1
```

默认预览地址为 `http://127.0.0.1:4173`，HTTP 和 WebSocket 代理到后端 8080。可用 `VITE_DEV_PROXY_TARGET` 更改后端地址。局域网跨设备访问需要 Windows 防火墙放行 5173 端口。正式部署的 Web 服务需将页面路由回退到 `index.html`，并转发 `/api` 与支持 Upgrade 的 `/api/ws`，详见 [前端说明](frontend/README.md)。

前端浏览器自测依赖本机 Edge，可通过 `RTC_BROWSER` 指定 Chromium 可执行文件。后端和前端运行后，在前端目录执行。

```powershell
$env:RTC_WEB='http://localhost:5173'
$env:RTC_API='http://localhost:8080/api'
$env:RTC_WS='ws://localhost:8080/api/ws'
npm run check:api
npm run e2e
```

脚本会写入带随机后缀的测试用户、团队及任务，使用初始化管理员账号，专注测试需等待每分钟广播。浏览器截图位于忽略目录 `frontend/e2e/.screenshots/`。

### Swagger 与页面截图

浏览器打开 `/swagger-ui.html`，在认证分组调用 login。复制返回的 token，点击 Authorize，填写 token 后执行其他接口。接口字段、枚举、请求 DTO 与返回 VO 以 `/v3/api-docs` 为准。

`docs/swagger-ui.png` 为本机 8086 验收实例的实际页面截图，展示 API 名称、JWT Authorize 入口、团队和任务接口。默认部署浏览器入口为 localhost:8080/swagger-ui.html。

![Swagger 实际页面](docs/swagger-ui.png)

## 全量接口自测清单

在仓库目录执行以下命令。脚本使用 Python 3 标准库调用 curl.exe 发送 HTTP 请求，使用原生 WebSocket 验证推送，需要应用、MySQL 与 Kafka 均启动。省略端口时使用 8080。脚本创建带随机后缀的验收用户、团队和角色，使用初始化 admin 账号管理验收数据，约一分钟内完成定时广播验证。

```powershell
python scripts/self-test.py 8080
```

本轮验证命令为 `python scripts/self-test.py 8080`，85 项检查通过，覆盖全部 42 个 API 操作。工作包 8 历史实例使用 8086。每个请求都会验证 HTTP 状态，关键响应还校验业务字段。脚本的 POST/PUT 请求通过 UTF-8 JSON 文件交给 curl，避免 PowerShell 字符串转义改变请求正文。

| 模块 | 方法与路径 | 本次自测结果 |
|---|---|---|
| 认证 | POST /api/auth/register，POST /api/auth/login，GET /api/auth/info，PUT /api/auth/password | 注册、登录、18 个 ADMIN 权限与改密成功，匿名 401，禁用用户登录 401 |
| 用户 | GET /api/users，PUT /api/users/{id}/status，PUT /api/users/{id}/role | 分页、状态、切换角色及恢复关系通过，普通用户管理调用 403 |
| 角色权限 | GET /api/roles，POST /api/roles，PUT /api/roles/{id}，PUT /api/roles/{id}/permissions，GET /api/permissions | 创建改名、物理删除后批量重绑、清空权限和权限列表通过 |
| 团队 | POST /api/teams，GET /api/teams/my，PUT /api/teams/{id}，POST /api/teams/{id}/invite-code/regenerate | 创建、查询、修改和重置邀请码通过 |
| 成员 | POST /api/teams/join，GET /api/teams/{id}/members，DELETE /api/teams/{id}/members/{userId}，PUT /api/teams/{id}/members/{userId}/level，PUT /api/teams/{id}/transfer | 邀请加入、移除后恢复原记录、职务调整、转让及多端在线状态通过 |
| 项目 | POST /api/projects，GET /api/projects，GET /api/projects/{id}，PUT /api/projects/{id}，PUT /api/projects/{id}/archive | 管理者创建更新归档、任务统计通过，MEMBER 创建 403 |
| 任务 | POST /api/tasks，PUT /api/tasks/{id}，GET /api/tasks，GET /api/tasks/mine，PUT /api/tasks/{id}/status | 指派、可空字段清空、本人改派、mine/status/project 筛选通过，TODO→DONE 400，DOING→TODO 合法 |
| 专注 | POST /api/focus/start，POST /api/focus/finish，GET /api/focus/my | 进行中唯一性、今日累计、结束及重复结束通过，越权结束 403 |
| 通知 | GET /api/notifications，GET /api/notifications/unread-count，PUT /api/notifications/{id}/read，PUT /api/notifications/read-all | 分页筛选、本人已读、全部已读通过，越权通知 404 |
| 统计 | GET /api/stats/team，GET /api/stats/leaderboard，GET /api/stats/online | 完成趋势、完成率、超期数、成员任务量、专注排行和在线专注通过 |
| 日志 | GET /api/logs | ADMIN 按用户分页成功，USER 403，分页参数非法 400 |
| 文档与校验 | GET /swagger-ui.html，GET /v3/api-docs | HTTP 200，Bearer 授权定义存在，缺少参数、类型错误、页码非法均 400 |

### WebSocket 与 Kafka 自测结果

- 同一用户两个连接均收到 TASK_ASSIGNED，任务状态变化收到 TASK_STATUS_CHANGED，PING 回 PONG。
- 开始、定时更新、结束专注分别收到 FOCUS_STARTED、FOCUS_UPDATED、FOCUS_ENDED，客户端未上报剩余时间。
- 上线和最后一端离线收到 ONLINE_STATUS，关闭一端后另一端维持在线。
- 消费者写入六类事件日志，完成任务后 stat_daily.task_done 为 1，已完成任务改派后总完成量保持 1。
- Kafka 地址不可连接时，登录、团队、项目与任务创建仍返回成功，发送错误写入日志。

## 决策与原因

| 事项 | 实施方式与原因 |
|---|---|
| 仓库位置与分支 | 工作台根目录存放任务书，实际 Git 仓库位于 repository 子目录。远端实际分支为 master，各包提交及 wp1-done 至 wp8-done 标签按该分支交付 |
| 前端源码交付 | 前端原位于工作台外层，未纳入 Git，本轮复制至仓库 frontend 子目录，原目录同步修复以兼容已有本地启动习惯 |
| 请求并发 | 页面仅接受当前请求的结果，团队并行初始化复用同一请求，退出登录使旧请求失效，保证筛选、路由与账号切换的一致性 |
| 旧案归档 | legacy-classroom-final 标签保留旧案历史，清理后重新开发 |
| 关系恢复 | user_role、team_member 等保留唯一键，重复关联恢复 deleted=0 的原记录；角色权限按审核要求物理删除后批量插入 |
| 团队内权限 | Service 根据 team_member.level 校验，全局 ADMIN 管理使用 RequirePerm |
| 任务编辑 | 第 6.6 节允许管理者和本人更新，包括同团队项目及改派对象，接收人必须是对应团队成员 |
| 专注计划分钟 | 审核 DDL 未含计划分钟字段，单机内存保存，服务重启后进行中记录的倒计时按 25 分钟恢复。已存起止时间和实际秒数持久保存 |
| 专注结束 | 剩余到零时广播 0，finish 显式结束，保留用户的完成或中断标记；重复结束返回已有结果 |
| 时间与统计 | MySQL/JVM 本次使用 Asia/Shanghai，今日时长按当天交集累计，历史聚合的专注秒数归入结束日期，团队趋势默认最近 7 天 |
| Kafka 聚合 | 以关联记录重算对应日结果后 upsert，避免重试简单累加；日志按消费写入，发送失败记录日志，统计具有异步延迟 |
| 日志 IP | 五字段 Kafka 契约没有 IP，operation_log.ip 保存为空 |
| NOTICE 与 DUE_SOON | 连接管理器支持通用消息信封，任务书仅定义了消息类型，当前触发点按任务、专注和在线协议实现 |

## 已完成工作包文件的必要改动

| 工作包 | 文件 | 改动与原因 |
|---|---|---|
| 4 | TaskMapper | 增加通用任务 CRUD 能力，保留包 3 依赖的任务统计查询 |
| 5 | TaskServiceImpl、TeamServiceImpl | 接入任务实时推送和成员在线状态 |
| 6 | UserMapper、TaskMapper | 加入用户行锁和任务团队查询，保证专注并发唯一性与团队广播 |
| 7 | AuthServiceImpl、TaskServiceImpl、FocusServiceImpl、TaskMapper | 接入事件，任务行锁保护状态机，事务提交后推送 |
| 7 | application.yml、schema.sql | 增加 Kafka 配置，追加审核同意的 operation_log |
| 8 | common/GlobalExceptionHandler、config/SwaggerConfig | 参数缺失、类型错误统一 400，记录系统异常，增加 Swagger Bearer 授权 |
| 8 | dto 目录内全部旧 DTO | 补齐任务书要求的 Validated 类注解，字段规则继续参与请求校验 |
| 8 | entity/TaskEntity、entity/ProjectEntity、TaskServiceImpl | 可空字段支持显式清空，按第 6.6 节允许本人更新和改派 |
| 8 | RoleMapper、RolePermissionMapper、TeamMapper、RoleServiceImpl、TeamServiceImpl、UserServiceImpl | 角色权限批量重绑、关系恢复与所有权变更加锁，保证并发一致性 |
| 8 | websocket/CollabWebSocketHandler、WsSessionManager | 心跳只回复当前连接，处理非法上行 JSON，移除未使用依赖 |
| 8 | docs/wp4-讲解.md | 同步任务更新权限的最终契约表述 |
| 全项目自检 | scripts/self-test.py | 补齐前端联调新增的 3 个接口检查，将覆盖范围更新至 42 个 API 操作，本轮后端 Java 源码保持原实现 |

## 工作包交付索引

每包讲解位于 docs/wp1-讲解.md 至 docs/wp8-讲解.md，每份控制在 10 行以内。各包以中文提交独立交付，标签为 wp1-done 至 wp8-done。

## 运行限制

- 专注计划分钟存在单机内存中，后端重启后进行中会话按 25 分钟恢复，起止时间与实际秒数已持久化。
- 在线状态由单机内存连接管理器维护，当前适用单实例运行。
- Kafka 统计有异步延迟，事件发送失败会写日志，当前没有 outbox 或持久化补偿队列。
- GitHub 提交包含源码、SQL 和运行说明。本机数据库数据、MySQL/Kafka 可执行程序及本地配置需在运行环境准备。
