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
