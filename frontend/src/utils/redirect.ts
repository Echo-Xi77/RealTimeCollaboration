/**
 * 登录后的跳转目标只允许站内路径，防止 ?redirect=https://evil.example 之类的开放重定向。
 */
export function safeRedirect(value: unknown, fallback = '/teams'): string {
  if (typeof value !== 'string') return fallback
  if (!value.startsWith('/') || value.startsWith('//') || value.startsWith('/\\')) return fallback
  if (value === '/login' || value === '/register') return fallback
  return value
}
