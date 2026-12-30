# RTC 单机迁移

## Ubuntu 26.04 专用新机快速安装

将域名解析到本机，开放 TCP 80 和 443。以 root 将包解压到 /root/rtc-kit，进入目录执行 `bash install-ubuntu.sh rtc.example.com`，换成自己的域名。安装过程会访问 Ubuntu 软件源与 Apache，按 Certbot 的提示完成证书申请。成功后跳过下方手动安装步骤。首次管理员口令保存在 /root/rtc-init/admin-password。

脚本按 2 GiB 主机设置 MySQL、单节点 Kafka 和应用，创建 /opt/rtc/current，写入 systemd、Nginx 配置。遇到下载、DNS 或证书错误，修复后在同一目录重跑原命令。已安装的实例按下方升级流程处理。诊断使用 `journalctl -u rtc -u rtc-kafka -n 40 --no-pager`。安装脚本仅用于空机，已有数据库迁移使用下方手动流程。

## 手动安装

此包面向有 systemd 的 Linux，手机、平板和电脑从同一个 HTTPS 域名根路径访问。前端在 web/，后端为 rtc.jar。服务器需具备 JDK 17（含 java 源文件运行能力）、MySQL 8、Kafka、Nginx、unzip。示例按本机 MySQL 3306、Kafka 9092、应用 8080 编写。确认服务器时间和应用使用的亚洲上海时区。对外提供 80 和 443，数据库、Kafka 和应用端口只限本机。单实例运行，在线状态和 WebSocket 会话在进程内。

## 1. 部署前

将域名 A 记录指向公网 IP，准备匹配域名的证书与私钥。示例路径为 /etc/letsencrypt/live/域名/ 下的 fullchain.pem 和 privkey.pem。已有站点时先检查域名、监听端口、现有站点配置及证书路径。将 rtc-server.zip 传到服务器 /tmp。以下命令用 root 执行，示例路径适合首次安装。

```bash
set -e
getent passwd rtc >/dev/null || useradd --system --user-group --home-dir /opt/rtc --shell /usr/sbin/nologin rtc
install -d -m 755 /opt/rtc
mkdir /opt/rtc/v1
unzip -q /tmp/rtc-server.zip -d /opt/rtc/v1
cd /opt/rtc/v1
sha256sum -c SHA256SUMS
ln -s /opt/rtc/v1 /opt/rtc/current
java -version
mysql -e 'SELECT VERSION(); SHOW DATABASES LIKE "collab";'
```

确认目标为全新实例或已妥善备份的空库。以下两种初始化方式二选一。用实际域名替换 rtc.example.com。Setup 在服务器生成单独的数据库账号密码、JWT 随机密钥、域名配置。临时目录必须是新路径，妥善保管生成的凭据。

## 2A. 全新安装

```bash
umask 077
java -cp jbcrypt.jar Setup.java fresh rtc.example.com /root/rtc-init
mysql --default-character-set=utf8mb4 < sql/schema.sql
mysql --default-character-set=utf8mb4 < /root/rtc-init/data.sql
```

管理员为 admin，初始随机口令位于 /root/rtc-init/admin-password。首次登录后改密。初始化 SQL 含 16 张表、角色、权限和管理员。

## 2B. 迁移已有业务数据

源端先暂停写入，等 Kafka 消费追平，停止原应用。核实库名、实例和用户列表，确认是否要带入历史测试数据。使用 MySQL 8 客户端，按实际端口修改下例。使用 --result-file 避免 PowerShell 重定向改变编码。

```text
mysqldump -h 127.0.0.1 -P 3307 -u root -p --single-transaction --no-tablespaces --set-gtid-purged=OFF --default-character-set=utf8mb4 --result-file=collab.sql collab
```

将备份单独安全传输到目标机 /root/collab.sql。恢复已有数据只执行下面这组命令。使用新的空 Kafka 数据目录或专用新集群，避免历史事件重复计入已迁移统计。已有管理员密码跟随数据库迁移，在开放访问前确认已设置强口令。

```bash
umask 077
java -cp jbcrypt.jar Setup.java restore rtc.example.com /root/rtc-init
mysql -e 'CREATE DATABASE collab CHARACTER SET utf8mb4;'
mysql --default-character-set=utf8mb4 collab < /root/collab.sql
```

## 3. 启动服务

确认 MySQL、Kafka 已启动，Kafka 支持创建 collab-events。按实际安装路径调整 rtc.service 的 Java 路径、生成的 rtc.env 和 rtc.conf。若要使用自备启动背景，将 WebP 单独安装为 /etc/rtc/boot-background.webp，授权 rtc 用户只读。缺省使用内置背景。

```bash
mysql < /root/rtc-init/grant.sql
mysql collab -e 'SHOW TABLES; SELECT COUNT(*) FROM user;'
install -d -m 750 -o root -g rtc /etc/rtc
install -m 600 /root/rtc-init/rtc.env /etc/rtc/rtc.env
install -m 644 rtc.service /etc/systemd/system/rtc.service
systemctl daemon-reload
systemctl enable --now rtc
systemctl status rtc --no-pager
```

等日志显示服务启动完成。访问本机接口预期 401，表示未登录。确认首页和深层路由返回 200。

```bash
journalctl -u rtc -n 30 --no-pager
curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8080/api/users
install -m 644 /root/rtc-init/rtc.conf /etc/nginx/conf.d/rtc.conf
nginx -t
systemctl reload nginx
curl -I https://rtc.example.com/
curl -I https://rtc.example.com/my-tasks
```

手机使用蜂窝网络、电脑使用另一网络登录两个账号，创建团队、凭码加入、创建项目、指派任务、开始并完成任务。检查实时通知、专注计时、统计与操作日志。浏览器网络面板应有 /api/ws 升级 101。核实人数、任务数与源库一致后再切换流量。更换 JWT 密钥后用户需要重新登录。

## 4. 升级与回退

更新前备份数据库、/etc/rtc 和站点配置。新包解压到新版本目录，校验 SHA256SUMS，沿用既有配置和数据库。先在 /opt/rtc 内创建临时链接指向新版本，再用 mv -Tf 原子替换 current 软链接，并 systemctl restart rtc。失败时将 current 切回上一版本并重启。跨服务器切回旧站前先停写并核对增量数据，避免两端同时写入。

## 重新构建

源码根目录执行 mvn package，在 frontend 下执行 npm ci 和 npm run build，回到根目录执行 python scripts/package-server.py，产物为 target/rtc-server.zip。构建脚本仅收集运行文件。业务备份、服务器生成的密钥与私有背景独立保管。

## 已有数据库升级团队聊天

先备份 collab 库，在新包解压目录使用具备建表权限的账号执行以下命令。导入旧版备份时，在导入完成后执行。

```sh
mysql -u root -p --default-character-set=utf8mb4 collab -e "source sql/upgrade-chat.sql"
```

该脚本只创建三张聊天表，可重复执行。新安装已在 schema.sql 中包含这些表。已有站点保留原配置，更新 rtc.jar 与 web 目录，重启服务并验证 /chat 和 /api/ws。

## 已有数据库升级专注等级

备份数据库后，在新包目录执行以下命令，再切换到新版 JAR 和前端。新安装的 schema.sql 已含计划时长字段。

```sh
mysql -u root -p --default-character-set=utf8mb4 collab -e "source sql/upgrade-focus.sql"
```

旧的进行中记录按照原默认值 25 分钟补齐计划。历史已结束记录保留原时长。
