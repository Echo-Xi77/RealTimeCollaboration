// 后端统一返回体与分页结构。依据 BACKEND_AUDIT.md §2。

export interface Result<T> {
  code: number
  msg: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
}

export interface PageQuery {
  /** 默认 1 */
  pageNum?: number
  /** 默认 10，最大 100 */
  pageSize?: number
}

/** 无时区的服务端本地时间，如 2026-12-14T10:30:00（Asia/Shanghai） */
export type LocalDateTimeString = string

/** 无时区的服务端日期，如 2026-12-14 */
export type LocalDateString = string

/** 前端拦截器统一抛出的错误 */
export class ApiError extends Error {
  readonly code: number
  readonly httpStatus: number | null

  constructor(code: number, msg: string, httpStatus: number | null = null) {
    super(msg)
    this.name = 'ApiError'
    this.code = code
    this.httpStatus = httpStatus
  }
}
