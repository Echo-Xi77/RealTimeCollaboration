import type { LocalDateTimeString } from '@/types'

// 后端时间是无时区的服务端本地时间（部署在 Asia/Shanghai）。
// 展示时直接按字符串格式化，比较时按 +08:00 换算，避免依赖浏览器所在时区。
const SERVER_OFFSET = '+08:00'

const pad = (n: number): string => String(n).padStart(2, '0')

/** 2026-12-14T10:30:00 → 2026-12-14 10:30 */
export function formatDateTime(value: LocalDateTimeString | null | undefined): string {
  if (!value) return '—'
  return value.slice(0, 16).replace('T', ' ')
}

export function formatDate(value: LocalDateTimeString | null | undefined): string {
  return value ? value.slice(0, 10) : '—'
}

/** 服务端本地时间字符串 → 毫秒时间戳 */
export function toEpochMs(value: LocalDateTimeString): number {
  const normalized = value.length === 16 ? `${value}:00` : value.split('.')[0]!
  return Date.parse(`${normalized}${SERVER_OFFSET}`)
}

export function isOverdue(dueTime: LocalDateTimeString | null, now = Date.now()): boolean {
  return dueTime != null && toEpochMs(dueTime) < now
}

/** 日期选择器得到的 Date（按选择器本地分量） → 发给后端的无时区字符串 */
export function toServerLocal(date: Date): string {
  return (
    `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
    `T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
  )
}

/** 秒 → 1h 05m / 12m / 45s */
export function formatDuration(totalSec: number): string {
  const sec = Math.max(0, Math.floor(totalSec))
  const h = Math.floor(sec / 3600)
  const m = Math.floor((sec % 3600) / 60)
  if (h > 0) return `${h}h ${pad(m)}m`
  if (m > 0) return `${m}m`
  return `${sec}s`
}

/** 秒 → 25:00 */
export function formatClock(totalSec: number): string {
  const sec = Math.max(0, Math.floor(totalSec))
  return `${pad(Math.floor(sec / 60))}:${pad(sec % 60)}`
}
