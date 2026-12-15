# RealTimeCollaboration

团队项目协作管理系统后端，基于 Spring Boot 3.2、Java 17、MySQL 8、MyBatis-Plus、JWT、WebSocket 和 Kafka。

## 当前进度

2026-12-15 本地功能验收通过。默认生产配置构建的前端在 Edge 中通过 177 项浏览器检查和 38 项接口契约检查。后端最终自验通过 82 项 HTTP 检查，覆盖注册、登录、建团队、邀请、建项目、建任务、指派、完成和统计。前端构建产物和后端可执行 JAR 已核对。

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
- 最终自验命令 `python scripts/self-test.py 8086` 通过 82 项 HTTP 检查，覆盖任务书全部 39 个 API 操作和 2 个文档入口，并验证 WebSocket 心跳、多端推送、在线状态、专注开始、每分钟更新与结束广播。
- 最终链路已通过注册→登录→建团队→邀请码加入→建项目→建任务→指派→执行→完成→统计。该轮 teamId=12、projectId=15、taskId=12、当日完成数 1、完成率 100%、专注时长 58 秒。请求状态结果保存在忽略目录 `target/final-http-results.json`，摘要保存在 `target/final-results.json`。
- 故障自验使用不可连接的 Kafka 地址 `127.0.0.1:61999`，登录、创建团队、创建项目、创建任务均返回 HTTP 200，发送失败写日志。跨域预检 OPTIONS `/api/users` 携带 Origin `http://localhost:5173` 返回 HTTP 200。
- 最终构建 `mvn -o -s .mvn-settings.xml -DskipTests package` 成功，`mvn -o -s .mvn-settings.xml test` 的 4 项聚合测试通过。Swagger 页面和 OpenAPI 文档返回 HTTP 200，实际截图位于 `docs/swagger-ui.png`。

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

通过 DB_PASSWORD、SPRING_DATASOURCE_URL、KAFKA_BOOTSTRAP_SERVERS、JWT_SECRET 设置本机配置。本次验收采用工作目录内的隔离 MySQL 3307、应用 8086，以及测试依赖启动的单节点 KRaft。application.yml 使用本地 MySQL 3306 默认配置。

`COLLAB_ALLOWED_ORIGINS` 同时配置 HTTP CORS 和 WebSocket 握手允许的前端来源，默认为 `http://localhost:5173`。部署时填写实际站点来源，多个值用逗号分隔，例如 `https://rtc.example.com,http://localhost:5173`。

部署配置验收使用编译后的 JAR。Swagger 返回 HTTP 200。列出的两个来源均通过 HTTP 预检和带令牌的 WebSocket 握手，未列出的跨域来源在两条链路均返回 403。

### Swagger 与页面截图

浏览器打开 `/swagger-ui.html`，在认证分组调用 login。复制返回的 token，点击 Authorize，填写 token 后执行其他接口。接口字段、枚举、请求 DTO 与返回 VO 以 `/v3/api-docs` 为准。

`docs/swagger-ui.png` 为本机 8086 验收实例的实际页面截图，展示 API 名称、JWT Authorize 入口、团队和任务接口。默认部署浏览器入口为 localhost:8080/swagger-ui.html。

![Swagger 实际页面](docs/swagger-ui.png)

## 全量接口自测清单

在仓库目录执行以下命令。脚本使用 Python 3 标准库调用 curl.exe 发送 HTTP 请求，使用原生 WebSocket 验证推送，需要应用、MySQL 与 Kafka 均启动。省略端口时使用 8080。脚本创建带随机后缀的验收用户、团队和角色，使用初始化 admin 账号管理验收数据，约一分钟内完成定时广播验证。

```powershell
python scripts/self-test.py 8080
```

本机验证命令为 `python scripts/self-test.py 8086`。每个请求都会验证 HTTP 状态，关键响应还校验业务字段。脚本的 POST/PUT 请求通过 UTF-8 JSON 文件交给 curl，避免 PowerShell 字符串转义改变请求正文。

| 模块 | 方法与路径 | 本次自测结果 |
|---|---|---|
| 认证 | POST /api/auth/register，POST /api/auth/login，GET /api/auth/info，PUT /api/auth/password | 注册、登录、18 个 ADMIN 权限与改密成功，匿名 401，禁用用户登录 401 |
| 用户 | GET /api/users，PUT /api/users/{id}/status，PUT /api/users/{id}/role | 分页、状态、切换角色及恢复关系通过，普通用户管理调用 403 |
| 角色权限 | GET /api/roles，POST /api/roles，PUT /api/roles/{id}，PUT /api/roles/{id}/permissions，GET /api/permissions | 创建改名、物理删除后批量重绑、清空权限和权限列表通过 |
| 团队 | POST /api/teams，GET /api/teams/my，PUT /api/teams/{id}，POST /api/teams/{id}/invite-code/regenerate | 创建、查询、修改和重置邀请码通过 |
| 成员 | POST /api/teams/join，GET /api/teams/{id}/members，DELETE /api/teams/{id}/members/{userId}，PUT /api/teams/{id}/members/{userId}/level，PUT /api/teams/{id}/transfer | 邀请加入、移除后恢复原记录、职务调整、转让及多端在线状态通过 |
| 项目 | POST /api/projects，GET /api/projects，PUT /api/projects/{id}，PUT /api/projects/{id}/archive | 管理者创建更新归档、任务统计通过，MEMBER 创建 403 |
| 任务 | POST /api/tasks，PUT /api/tasks/{id}，GET /api/tasks，PUT /api/tasks/{id}/status | 指派、可空字段清空、本人改派、mine/status/project 筛选通过，TODO→DONE 400，DOING→TODO 合法 |
| 专注 | POST /api/focus/start，POST /api/focus/finish，GET /api/focus/my | 进行中唯一性、今日累计、结束及重复结束通过，越权结束 403 |
| 通知 | GET /api/notifications，PUT /api/notifications/{id}/read，PUT /api/notifications/read-all | 分页筛选、本人已读、全部已读通过，越权通知 404 |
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

## 工作包交付索引

每包讲解位于 docs/wp1-讲解.md 至 docs/wp8-讲解.md，每份控制在 10 行以内。各包以中文提交独立交付，标签为 wp1-done 至 wp8-done。
