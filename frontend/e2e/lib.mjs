// e2e 公共工具：启动浏览器、调用接口准备数据、简单的断言汇总
import { fileURLToPath } from 'node:url'
import { chromium } from 'playwright-core'

export const WEB = process.env.RTC_WEB ?? 'http://localhost:5173'
export const SHOTS = fileURLToPath(new URL('./.screenshots', import.meta.url))
const BROWSER =
  process.env.RTC_BROWSER ?? 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'

export const suffix = String(Date.now()).slice(-7)

export function launch() {
  return chromium.launch({ executablePath: BROWSER, headless: true })
}

/** 经 Vite 代理调用后端接口，用来快速准备测试数据 */
export async function api(method, path, { token, body, query } = {}) {
  const url = `${WEB}/api${path}${query ? '?' + new URLSearchParams(query) : ''}`
  const res = await fetch(url, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  })
  const json = await res.json().catch(() => null)
  return { status: res.status, data: json?.data, msg: json?.msg }
}

export async function makeUser(tag) {
  const username = `${tag}${suffix}`
  const nickname = `${tag.toUpperCase()}${suffix}`
  await api('POST', '/auth/register', { body: { username, password: 'pass1234', nickname } })
  const login = await api('POST', '/auth/login', { body: { username, password: 'pass1234' } })
  return { username, nickname, id: login.data.userId, token: login.data.token }
}

/** 打开一个已登录（令牌写入 localStorage）的页面 */
export async function openPage(browser, user, viewport = { width: 1280, height: 860 }) {
  const context = await browser.newContext({ viewport })
  await context.addInitScript((token) => localStorage.setItem('rtc.token', token), user.token)
  const page = await context.newPage()
  page.errors = []
  page.on('pageerror', (e) => page.errors.push(e.message))
  page.on('console', (m) => {
    if (m.type() === 'warning' && m.text().includes('Failed to resolve')) page.errors.push(m.text())
  })
  return page
}

export function reporter() {
  const results = []
  return {
    check(name, ok, detail = '') {
      results.push(ok)
      console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  -> ' + detail : ''}`)
    },
    /** 等待某个条件出现；超时记为失败而不是中断整个脚本 */
    async expectVisible(name, locator, timeout = 6000) {
      const ok = await locator.waitFor({ timeout }).then(() => true, () => false)
      results.push(ok)
      console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}`)
      return ok
    },
    finish() {
      const failed = results.filter((r) => !r).length
      console.log(`--- ${results.length - failed}/${results.length} passed`)
      process.exitCode = failed ? 1 : 0
    },
  }
}
