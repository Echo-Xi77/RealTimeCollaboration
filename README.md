# 实时课堂互动系统（RealTimeCollaboration）

面向自习室/课堂场景的实时互动系统：教师创建房间，学生免注册（前端生成 UUID）加入，支持答题、弹幕、抢答、共享番茄钟等互动（部分模块开发中）。

## 技术栈

- **后端**：Spring Boot 3.x（Java 17，jakarta.* 体系）+ MyBatis-Plus + MySQL 8 + Redis + WebSocket（STOMP，原生 WebSocket，禁用 SockJS）
- **实时态架构**：房间实时态只存 Redis（双 key：`room:{id}` String + `room:{id}:members` Hash，TTL 14400 秒同生共死）；MySQL 只做存档
- **接口验证**：IDEA HTTP Client（`requests.http` + `http-client.env.json`）
- **版本管理**：Git + GitHub（私有仓库，按任务卡打 tag）

## 模块清单

| 模块 | 位置 | 职责 |
|------|------|------|
| common | `common/` | 统一返回体 `R<T>`、业务异常 `BizException`、全局异常处理 |
| config | `config/WebSocketConfig.java` | STOMP over WebSocket 配置：端点 `/ws`、广播前缀 `/topic`、应用前缀 `/app` |
| controller | `controller/` | REST 接口层（禁止出现推送代码，推送统一走 ws/RoomChannelSender） |
| service | `service/RoomService.java` | 房间生命周期与 Redis 实时态 |
| dto | `dto/` | 请求体 record（JoinRequest / StudentIdRequest） |
| db | `db/init.sql` | MySQL 建表脚本（5 张表，utf8mb4_0900_ai_ci），供后续存档卡使用 |

## REST 接口清单（前缀 `http://localhost:8080`）

| # | 方法 | 路径 | 说明 | 成功返回 data |
|---|------|------|------|---------------|
| 1 | GET | `/api/ping` | 健康检查 | `null` |
| 2 | POST | `/api/rooms` | 创建房间（6 位数字码，SET NX 原子占位） | `{"roomId":"123456"}` |
| 3 | POST | `/api/rooms/{roomId}/join` | 加入房间（body: studentId + nickname，幂等覆盖昵称） | `memberCount` |
| 4 | POST | `/api/rooms/{roomId}/leave` | 离开房间 | `memberCount` |
| 5 | POST | `/api/rooms/{roomId}/heartbeat` | 心跳（校验房间+成员身份后刷新 TTL） | `memberCount` |
| 6 | GET | `/api/rooms/{roomId}` | 查询房间（只读，不刷新 TTL） | roomId/createdAt/memberCount/members |

另有 WebSocket 通道：端点 `ws://localhost:8080/ws`，连通性验证走 `/app/echo` → `/topic/echo`；房间事件订阅 `/topic/room/{roomId}`，信封 `{type, data, ts}`（type: JOINED/LEFT/CLOSED，data 只带变更者 + memberCount）。前端约定：**先 GET 房间快照、后订增量事件**——订阅前先调 `GET /api/rooms/{roomId}` 拿全量成员列表建立本地状态，再通过订阅事件维护增量，心跳不产生广播。

### 错误码体系

| code | 含义 |
|------|------|
| 200 | 成功 |
| 4001 | 参数缺失 |
| 4004 | 房间不存在或已过期 / 成员不在房间内 |
| 4005 | 房间码生成冲突次数过多（重试 5 次仍失败） |
| 500 | 系统异常（兜底，不向前端泄漏内部细节） |

## 验收方法

前置：MySQL80 服务与 Redis 服务运行中、`classroom` 库已建（`db/init.sql`）。

1. 启动：`cd backend && mvn spring-boot:run`（JDK 17+、Maven 3.8+）
2. 打开 IDEA，用 HTTP Client 执行 `requests.http`：
   - 先执行第 1 步创建房间，把返回的 roomId 填入 `http-client.env.json` 的 `roomId` 变量
   - 按顺序执行 8 步：创建 → 两人加入 → 查询 → 心跳 → 一人离开 → 查询 → 关闭 → 再查询
   - 第 8 步期望返回 `{"code":4004,"msg":"房间不存在或已过期"}`
3. Redis 侧验证：`redis-cli` 中 `keys room:*`、`ttl room:{roomId}` 应为双 key 结构且 TTL ≈ 14400；close 后清空

## 当前进度

- ✅ 卡 1：Spring Boot 3 骨架（统一返回体/异常处理/健康检查）
- ✅ 卡 2：建表 SQL 审查与执行（5 张表）
- ✅ 卡 3：WebSocket 配置与 STOMP 连通性验证（tag `card3-done`）
- ✅ 卡 4：房间生命周期 + Redis 实时态（tag `card4-done`，已推送远程）
- 📋 Backlog：推送（卡 5）、答题/弹幕/抢答、番茄钟（卡 13）等

## 项目宪法（摘要）

详见 `AGENTS.md`。核心约束：Spring Boot 3 用 jakarta.*；禁用 SockJS 与 `setAllowedOrigins("*")`；推送逻辑只允许出现在 ws/RoomChannelSender；WebSocket 消息统一信封 `{type, data, ts}`；房间实时态只存 Redis；答题一票制（禁止 UPDATE 改答案）；新建表必须显式 `COLLATE=utf8mb4_0900_ai_ci`。
