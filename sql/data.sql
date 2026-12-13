USE collab;

INSERT INTO `role` (role_code, role_name)
VALUES ('ADMIN', '系统管理员'), ('USER', '普通用户')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name);

INSERT INTO `permission` (perm_code, perm_name, perm_type)
VALUES
  ('user:manage', '用户管理', 1),
  ('role:manage', '角色与权限管理', 1),
  ('team:create', '创建团队', 2),
  ('team:view', '查看团队', 1),
  ('team:manage', '管理团队成员', 2),
  ('project:create', '创建项目', 2),
  ('project:view', '查看项目', 1),
  ('project:update', '修改项目', 2),
  ('project:archive', '归档项目', 2),
  ('task:create', '创建任务', 2),
  ('task:update', '修改任务', 2),
  ('task:view', '查看任务', 1),
  ('task:status', '更新任务状态', 2),
  ('focus:manage', '专注打卡', 2),
  ('notification:view', '查看通知', 1),
  ('notification:read', '处理通知', 2),
  ('stats:view', '查看统计', 1),
  ('log:view', '查看操作日志', 1)
ON DUPLICATE KEY UPDATE
  perm_name = VALUES(perm_name),
  perm_type = VALUES(perm_type);

INSERT INTO `user` (username, password, nickname, status)
VALUES ('admin', '$2a$10$q3esmSvvAmvVm5dRfotpd.SuplkCBFujp5dBevnTqvLy/ZvtkEndy', '系统管理员', 1)
ON DUPLICATE KEY UPDATE nickname = VALUES(nickname), status = VALUES(status), deleted = 0;

INSERT INTO user_role (user_id, role_id, deleted)
SELECT u.id, r.id, 0
FROM `user` u
JOIN `role` r ON r.role_code = 'ADMIN'
WHERE u.username = 'admin'
ON DUPLICATE KEY UPDATE deleted = 0;

INSERT INTO role_permission (role_id, perm_id, deleted)
SELECT r.id, p.id, 0
FROM `role` r
CROSS JOIN `permission` p
WHERE r.role_code = 'ADMIN'
ON DUPLICATE KEY UPDATE deleted = 0;
