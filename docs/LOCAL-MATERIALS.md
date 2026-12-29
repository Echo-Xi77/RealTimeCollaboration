# 私有素材模式

首页启动页从后端提供的公共接口读取背景图。把素材放到仓库目录下的 `private-assets/boot-background.webp`。所有访问同一个前端地址的设备会从同一个运行中的后端服务器加载它。

`private-assets/*` 已加入 Git 忽略规则，图片不会进入提交、标签、Git 历史或 GitHub。只有 `.gitkeep` 占位文件可以进版本管理。素材保存在后端仓库目录外侧，不会被 Vite 构建复制到 `dist/`。

后端默认读取 `private-assets/boot-background.webp`。也可通过 `COLLAB_BOOT_ASSET_PATH` 配置绝对路径。后端只提供这一张图片，并会按文件扩展名设置 image/webp、image/png 或 image/jpeg类型。

前端请求 `/api/public/boot-background.webp`。图片缺失时，启动页自动显示仓库内编写的 CSS 场景。前后端分离时，可用 `VITE_BOOT_ASSET_URL` 配置后端素材接口地址。

手机或平板访问时，与电脑连接同一 Wi-Fi，然后使用电脑的局域网 IP 打开 `http://电脑IP:5173`。Vite 已配置监听局域网网卡，并由代理处理开发环境的 API 与 WebSocket 跨设备 Origin。Windows 防火墙需允许前端 5173 端口。

这个方式在所有设备可访问到这台运行服务的电脑时共享素材。电脑服务关闭或换到没有素材的服务器时，会回退到 CSS 场景。
