/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** HTTP API 基础路径，开发环境为 /api（走 Vite 代理） */
  readonly VITE_API_BASE_URL: string
  /** WebSocket 地址，允许同源路径或 ws://、wss:// 绝对地址 */
  readonly VITE_WS_URL: string
  /** 本地开发和构建预览的代理目标，仅 vite.config.ts 使用 */
  readonly VITE_DEV_PROXY_TARGET?: string
  /** 由后端或其它私有静态服务提供的启动背景地址 */
  readonly VITE_BOOT_ASSET_URL?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<object, object, unknown>
  export default component
}
