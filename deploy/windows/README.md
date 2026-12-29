# RTC 部署到 Windows Server x64

此包服务于 https://echoxun.dpdns.org 。电脑、手机浏览器和 Android 客户端共用同一套接口。Caddy 负责 HTTPS、前端静态文件和 WebSocket，Spring Boot 仅监听本机 8080。单实例部署。保留旧站和备份直至新站验收完成。

## 服务器准备

- 安装系统级 JDK 17、MySQL 8 和 Kafka。将 java.exe 和 mysql.exe 加入系统 PATH，使用全新 PowerShell 窗口检查 java -version、mysql --version。确认 MySQL 3306、Kafka 9092 均在本机可用，Kafka 可创建 collab-events，设为开机启动。
- 域名 A 记录指向服务器公网 IP。检查 AAAA 记录。如有反向代理或 CDN，首次验收先用 DNS 直连。检查云安全组和 Windows 防火墙的 TCP 80、443 放行情况，以及 IIS 等已有服务的端口占用。数据库、Kafka、8080 限本机访问。已有 IIS 和其他站点时需先协调入口。
- 使用管理员 PowerShell。将可信 ZIP 传到 C:\RTC\rtc-windows.zip。C:\RTC 只允许管理员和 SYSTEM 写入。解压后 C:\RTC\app 下应直接有 rtc.jar。初始化脚本校验包内 SHA256，生成受限的同级 config 目录。按需要选择 fresh 或 restore。
- 2GB 内存服务器默认使用 `-Xms128m -Xmx512m -XX:+UseSerialGC -XX:MaxMetaspaceSize=192m`，避免 Java 无上限扩堆把系统推入交换。若服务器升级到 4GB 以上，可在 `C:\RTC\config\rtc.env` 修改 `JAVA_TOOL_OPTIONS` 后重启 `RTC-Api`。

```powershell
Unblock-File C:\RTC\rtc-windows.zip
Expand-Archive C:\RTC\rtc-windows.zip C:\RTC\app
Set-Location C:\RTC\app
Test-NetConnection 127.0.0.1 -Port 9092
mysql -u root -p -e "SHOW DATABASES LIKE 'collab';"
```

## 选择一种数据库方案

以下步骤面向空的目标实例。已有 collab 库或 rtc_app 账号时先做好备份并核对，遇到报错先检查再继续。初始化脚本只在首次安装执行。密码和 JWT 密钥在服务器生成。

### A. 从本机迁移已有数据

源机器先暂停业务写入，等待 Kafka 消费完成，再停止应用。确认源实例和测试账号范围，本机现有开发库曾用 3307 端口。导出例子如下。

```powershell
mysqldump -h 127.0.0.1 -P 3307 -u root -p --single-transaction --no-tablespaces --set-gtid-purged=OFF --default-character-set=utf8mb4 --result-file=collab.sql collab
```

在服务器运行下面的初始化命令。将备份通过安全渠道单独传到 C:\RTC\config\collab.sql。使用独立的空 Kafka 集群避免重放旧统计事件。保留源账号，确认管理员已更换默认密码再开放入口。

```powershell
powershell -NoProfile -ExecutionPolicy RemoteSigned -File .\Initialize.ps1 -Mode restore
mysql -u root -p -e "CREATE DATABASE collab CHARACTER SET utf8mb4;"
mysql -u root -p --default-character-set=utf8mb4 collab -e "source C:/RTC/config/collab.sql"
```

### B. 新安装

```powershell
powershell -NoProfile -ExecutionPolicy RemoteSigned -File .\Initialize.ps1 -Mode fresh
mysql -u root -p --default-character-set=utf8mb4 -e "source C:/RTC/app/sql/schema.sql"
mysql -u root -p --default-character-set=utf8mb4 -e "source C:/RTC/config/data.sql"
```

新装账号为 admin，随机初始密码位于 C:\RTC\config\admin-password，首次登录后请改密。

## 两种方案都要执行

```powershell
mysql -u root -p -e "source C:/RTC/config/grant.sql"
mysql -u root -p collab -e "SHOW TABLES; SELECT COUNT(*) FROM user;"
```

核对 13 张表。按需编辑 C:\RTC\config\rtc.env 的数据库和 Kafka 地址。可将自备启动背景保存为 C:\RTC\config\boot-background.webp。仅 web 子目录对外提供静态文件。

在管理员 PowerShell 中执行下列命令。注册 RTC-Api、RTC-Web 两个本地服务账号开机任务并启动，Caddy 在 DNS 和公网端口就绪后自动申请证书。

```powershell
powershell -NoProfile -ExecutionPolicy RemoteSigned -File .\Autostart.ps1
Get-ScheduledTask RTC-Api,RTC-Web
curl.exe -i http://127.0.0.1:8080/api/users
curl.exe -I https://echoxun.dpdns.org/my-tasks
```

等应用启动后，本机未登录接口预期 401，公网网页预期 200。检查浏览器 /api/ws 升级 101。使用蜂窝网络和电脑登录两账号，验证凭码加入、项目指派、任务完成、通知、专注和统计。核对源库与目标库人数、任务数。重新启动服务器后再测一次。

## 排障和升级

如需单独查看控制台错误，先停止对应任务，API 使用 powershell -File .\Start.ps1 -Component Api，前端使用 powershell -File .\Start.ps1 -Component Web。排障完成后停止手动实例，再启动相应任务。同一时间运行一份服务，证书保存在受限目录 C:\RTC\config\web-state 下。

```powershell
Stop-ScheduledTask RTC-Web
Stop-ScheduledTask RTC-Api
```

升级前备份数据库、config 和 app 目录，停止两个任务并确认端口释放。用新包替换 app，沿用同级 config，重新运行 Autostart.ps1 更新任务及访问权限。回退时恢复原 app，再次运行 Autostart.ps1。跨实例切换前核对新增写入。

第三方工具 Caddy 来自 caddyserver.com，按 Apache License 2.0 发布。可执行 caddy.exe version 和 caddy.exe list-modules --packages 检查随包版本和模块。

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
