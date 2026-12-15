import axios, { AxiosError, type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import 'element-plus/es/components/message/style/index'
import { ApiError, type Result } from '@/types'
import { tokenStorage } from '@/utils/storage'

declare module 'axios' {
  interface AxiosRequestConfig {
    /** true 时拦截器不弹出错误提示，由调用方自行处理 */
    silent?: boolean
  }
}

/** 这两个接口的 401 表示账号密码错误，不能触发"登录失效"流程 */
const ANON_PATHS = ['/auth/login', '/auth/register']

let unauthorizedHandler: (() => void) | null = null

/** 由 auth store 注册：令牌失效时清理登录态并跳转登录页（避免 http 与 store 循环依赖） */
export function setUnauthorizedHandler(handler: () => void): void {
  unauthorizedHandler = handler
}

const instance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000,
})

instance.interceptors.request.use((config) => {
  const token = tokenStorage.get()
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  return config
})

const HAS_CJK = /[一-鿿]/

/** 校验失败类 400 的 msg 可能是英文技术文案，不直接展示 */
function friendlyMessage(code: number, msg: string | undefined): string {
  if (!msg) return code >= 500 ? '系统繁忙，请稍后重试' : '请求失败'
  if (code === 400 && !HAS_CJK.test(msg)) return '请求参数有误，请检查后重试'
  return msg
}

function isAnonPath(url: string | undefined): boolean {
  return !!url && ANON_PATHS.some((p) => url.startsWith(p))
}

function notify(config: AxiosRequestConfig | undefined, error: ApiError): void {
  if (!config?.silent) {
    ElMessage.error(error.message)
  }
}

instance.interceptors.response.use(
  (response) => {
    const body = response.data as Result<unknown> | undefined
    // 正常情况下失败不会走到这里（后端失败时 HTTP 状态码同步变化），仍做兜底
    if (body && typeof body === 'object' && 'code' in body && body.code !== 200) {
      const error = new ApiError(body.code, friendlyMessage(body.code, body.msg), response.status)
      notify(response.config, error)
      return Promise.reject(error)
    }
    return response
  },
  (raw: AxiosError<Result<unknown>>) => {
    const status = raw.response?.status ?? null
    const body = raw.response?.data
    let error: ApiError
    if (raw.response) {
      const code = body && typeof body.code === 'number' ? body.code : (status ?? 500)
      error = new ApiError(code, friendlyMessage(code, body?.msg), status)
    } else if (raw.code === 'ECONNABORTED') {
      error = new ApiError(0, '请求超时，请稍后重试')
    } else {
      error = new ApiError(0, '无法连接服务器，请检查网络或后端是否已启动')
    }

    if (error.code === 401 && !isAnonPath(raw.config?.url)) {
      const currentToken = tokenStorage.get()
      const requestAuthorization = raw.config?.headers.get('Authorization')
      if (currentToken && requestAuthorization === `Bearer ${currentToken}`) {
        unauthorizedHandler?.()
        if (!raw.config?.silent) ElMessage.warning('登录已失效，请重新登录')
      }
    } else {
      notify(raw.config, error)
    }
    return Promise.reject(error)
  },
)

async function unwrap<T>(promise: Promise<{ data: Result<T> }>): Promise<T> {
  const response = await promise
  return response.data.data
}

/** 所有请求返回已拆包的 data；失败抛出 ApiError */
export const http = {
  get<T>(url: string, params?: object, config?: AxiosRequestConfig): Promise<T> {
    return unwrap<T>(instance.get(url, { ...config, params }))
  },
  post<T>(url: string, body?: unknown, config?: AxiosRequestConfig): Promise<T> {
    return unwrap<T>(instance.post(url, body, config))
  },
  put<T>(url: string, body?: unknown, config?: AxiosRequestConfig): Promise<T> {
    return unwrap<T>(instance.put(url, body, config))
  },
  delete<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
    return unwrap<T>(instance.delete(url, config))
  },
}
