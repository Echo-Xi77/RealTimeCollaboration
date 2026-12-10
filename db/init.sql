-- ============================================================
-- 实时课堂互动系统 建表脚本
-- 约定：MySQL 8 / utf8mb4 / 房间实时态只在 Redis，MySQL 只存档
-- 业务规则：answer_record 一人一题一票（uk_room_q_student 强制），禁止改答案
-- ============================================================

CREATE TABLE room (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_code  VARCHAR(8)   NOT NULL COMMENT '6位房间码',
  title      VARCHAR(100) NOT NULL DEFAULT '未命名课堂',
  status     TINYINT      NOT NULL DEFAULT 0 COMMENT '0进行中 1已结束',
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ended_at   DATETIME     NULL,
  UNIQUE KEY uk_room_code (room_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房间表(存档)';

CREATE TABLE question (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  type         TINYINT      NOT NULL COMMENT '1单选 2判断 3多选',
  content      VARCHAR(500) NOT NULL,
  options      TEXT         NOT NULL COMMENT 'JSON数组',
  answer       VARCHAR(20)  NOT NULL COMMENT '标准答案',
  duration_sec INT          NOT NULL DEFAULT 30,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题库';

CREATE TABLE answer_record (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id     BIGINT      NOT NULL,
  question_id BIGINT      NOT NULL,
  student_id  CHAR(36)    NOT NULL COMMENT '前端UUID',
  nickname    VARCHAR(50) NOT NULL,
  answer      VARCHAR(20) NOT NULL,
  is_correct  TINYINT     NOT NULL DEFAULT 0,
  cost_ms     BIGINT      NOT NULL DEFAULT 0,
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_room_q_student (room_id, question_id, student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='答题记录';

CREATE TABLE barrage (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id    BIGINT      NOT NULL,
  student_id CHAR(36)    NOT NULL,
  nickname   VARCHAR(50) NOT NULL,
  content    VARCHAR(50) NOT NULL,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_room_time (room_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='弹幕';

CREATE TABLE rush_record (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id     BIGINT      NOT NULL,
  question_id BIGINT      NOT NULL,
  student_id  CHAR(36)    NOT NULL,
  nickname    VARCHAR(50) NOT NULL,
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_room_q (room_id, question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='抢答记录(每题唯一胜者)';
