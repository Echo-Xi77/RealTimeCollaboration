import { existsSync, readdirSync } from 'node:fs'
import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

// 组件按需引入发生在模板转换阶段，依赖扫描看不到这些样式入口，开发服务器会在运行中反复
// 重新预构建并刷新页面（路由懒加载因此失败）。这里把全部 Element Plus 样式入口提前声明。
const elementComponentsDir = fileURLToPath(
  new URL('./node_modules/element-plus/es/components', import.meta.url),
)
const elementStyleEntries = existsSync(elementComponentsDir)
  ? readdirSync(elementComponentsDir)
      .filter((name) => existsSync(`${elementComponentsDir}/${name}/style/index.mjs`))
      .map((name) => `element-plus/es/components/${name}/style/index`)
  : []

// Element Plus 按需引入，样式走 SCSS 源码，以便用 src/styles/element/index.scss 覆盖变量。
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const target = env.VITE_DEV_PROXY_TARGET || 'http://localhost:8080'
  return {
    plugins: [
      vue(),
      Components({
        dts: 'components.d.ts',
        resolvers: [ElementPlusResolver({ importStyle: 'sass' })],
      }),
    ],
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
    },
    css: {
      preprocessorOptions: {
        scss: {
          api: 'modern-compiler',
          additionalData: `@use "@/styles/element/index.scss" as *;`,
        },
      },
    },
    optimizeDeps: {
      include: [
        'element-plus/es',
        ...elementStyleEntries,
        '@element-plus/icons-vue',
        'axios',
        'pinia',
        'vue-router',
      ],
    },
    server: {
      port: 5173,
      strictPort: true,
      proxy: {
        '/api': { target, changeOrigin: false },
      },
    },
    preview: {
      strictPort: true,
      proxy: {
        '/api/ws': { target, changeOrigin: false, ws: true },
        '/api': { target, changeOrigin: false },
      },
    },
    build: {
      chunkSizeWarningLimit: 900,
    },
  }
})
