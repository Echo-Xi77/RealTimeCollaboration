# 本地素材模式

首页启动页支持可选的本地背景素材。把本机素材放到 `frontend/public/local-assets/boot-background.webp` 后，开发服务会优先显示它。素材目录已加入 Git 忽略规则，不会进入提交、标签或 GitHub。

删除该文件后，首页自动回退到仓库内的原创 CSS 启动场景，项目仍可正常构建和运行。
