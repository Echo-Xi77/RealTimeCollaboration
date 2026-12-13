# 工作包 5 讲解

- 完成 `/api/ws?token=<JWT>` 握手鉴权与连接生命周期管理。
- `WsSessionManager` 按 userId 保存多端连接，支持用户定点推送和团队广播。
- 支持 `PING/PONG`、ONLINE_STATUS、TASK_ASSIGNED、TASK_STATUS_CHANGED 消息。
- 任务模块在指派和状态变化后写入通知并推送 WebSocket 消息。
- 团队成员列表读取实时在线状态，多端连接关闭到最后一端才广播下线。
- 答辩可能问：为什么用内存会话表？回答：当前是单体服务，内存管理满足契约并避免引入 Redis。
- 答辩可能问：如何保证多端在线状态？回答：按用户维护连接集合，集合从非空变空时才判定下线。
