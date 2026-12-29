# RTC 移动端 1.0.1

独立 uni-app Vue 3 工程。团队、项目、任务、通知、专注、团队统计和账号设置共用 RTC 服务端。系统管理请使用电脑网页。

## 本地构建

将 mobile 目录放到工作目录下的 repository 中，在 mobile 下执行。使用 Node 22、Python 3.11、JDK 17 和 Android SDK。将 java、javac、keytool、python 加入 PATH，ANDROID_HOME 指向含 platforms/android-35 和 build-tools/35.0.0 的 SDK。

```powershell
npm.cmd ci
npm.cmd run build:apk
npm.cmd run build:app
```

第一条构建命令将 dist/build/h5 内置到 Android WebView，输出 ../target/RTC-Android.apk。最低 Android 8，使用支持现代 JavaScript 的系统 WebView。启动页和界面随包安装，业务请求走 https://echoxun.dpdns.org/api/ 和同域 /api/ws。服务器上线后才能登录。修改域名需同步 android/MainActivity.java、src/session.js 和服务器配置。

首次构建会在工作目录 RTC-Android-signing 创建本地签名。更新安装必须保留原 rtc.p12 和 password.txt，在 src/manifest.json 递增 versionCode。将签名单独加密备份，勿分发。Android 包名为 org.dpdns.echoxun.rtc。

第二条构建命令生成 dist/build/app。RTC 已绑定 DCloud AppID。使用绑定账号登录 HBuilderX，导入 mobile 工程，选择发行、原生 App 云打包、Android 安心打包。使用上述包名和原签名，别名 rtc，关闭广告选项。切换 H5 和 App-Plus 运行环境后可能需要重新登录。

## 浏览器验收

将 dist/build/h5 放在独立站点根路径，同源反代 /api/* 到 RTC 后端，支持 WebSocket，并把站点来源加入 COLLAB_ALLOWED_ORIGINS。使用两个账号验证建团队、邀请码加入、建项目、分派、通知、专注恢复、完成任务和统计。
