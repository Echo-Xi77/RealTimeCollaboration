# AGENTS.md — 实时课堂互动系统 项目约束

## 架构约束

- 学生免注册：student_id 为前端生成的 UUID，不建用户账号表
- 推送逻辑只允许出现在 ws/RoomChannelSender，REST Controller 禁止出现推送代码
- WebSocket 消息统一信封 {type, data, ts}
- 房间实时态只存 Redis，MySQL 只存档
- **答题一票制：answer_record 一人一题一票，提交后禁止修改答案。**
  由 `uk_room_q_student (room_id, question_id, student_id)` 唯一键强制，
  写入路径禁止使用 `ON DUPLICATE KEY UPDATE` / `UPDATE` 改答案，
  与任务卡 9 抢答 SETNX 幂等语义保持一致。
- 排序规则统一：全库 Collation 保持 utf8mb4_0900_ai_ci。今后新建任何表，
  必须显式写 `COLLATE=utf8mb4_0900_ai_ci`，保持全库排序规则统一。

## 待办功能（Backlog）
- 番茄钟模块（暂定卡 13，阶段 3 收尾）：
- 模式：自习室共享番茄钟（参考 chill with you），房间内人人可用，无权限区分
- 控制：任意成员可开始/暂停/重置，共享计时状态（Redis pomodoro:{roomId}），last-write-wins 不加锁
- 同步：服务端广播 endTs 一次，客户端本地对表倒计时（禁止服务端每秒推送）
- 结束：广播 POMODORO_END 全房事件
- 视觉：动态壁纸式背景动画（暂缓，阶段 4 前端卡再定，注意性能：CSS/canvas，禁视频/GIF）
