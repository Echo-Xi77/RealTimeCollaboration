import { existsSync, readdirSync } from 'node:fs'
import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv, type ProxyOptions } from 'vite'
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
  const proxyApi: ProxyOptions = {
    target,
    changeOrigin: false,
    ws: true,
    configure(proxy) {
      proxy.on('proxyReq', (proxyRequest) => {
        proxyRequest.setHeader('origin', 'http://localhost:5173')
      })
      proxy.on('proxyReqWs', (proxyRequest) => {
        proxyRequest.setHeader('origin', 'http://localhost:5173')
      })
    },
  }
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
          additionalData: `@use "@/styles/element/index.scss" as *;\n`,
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
      host: true,
      port: 5173,
      strictPort: true,
      proxy: {
        '/api': proxyApi,
      },
    },
    preview: {
      host: true,
      strictPort: true,
      proxy: {
        '/api/ws': proxyApi,
        '/api': proxyApi,
      },
    },
    build: {
      chunkSizeWarningLimit: 900,
    },
  }
})
