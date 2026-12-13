# RealTimeCollaboration

团队项目协作管理系统后端，基于 Spring Boot 3.2、Java 17、MySQL 8、MyBatis-Plus、JWT、WebSocket 和 Kafka。

## 当前进度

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
- 决策与原因：任务只能在同一团队的活动项目间调整，避免更换项目时绕开团队成员与职务边界；被指派人可编辑任务内容，但不能变更项目或指派对象。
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
