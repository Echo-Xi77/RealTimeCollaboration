import { fileURLToPath } from 'node:url'
import { chromium } from 'playwright-core'

const BASE = process.env.RTC_WEB ?? 'http://localhost:5173'
const EDGE = process.env.RTC_BROWSER ?? 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
const OUT = fileURLToPath(new URL('./.screenshots', import.meta.url))
const results = []
const check = (name, ok, detail = '') => {
  results.push({ name, ok })
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  -> ' + detail : ''}`)
}

// 在线状态消息只发给团队成员。admin 如果还没有加入任何团队，先建一个，避免这条检查依赖库里的历史数据
{
  const call = async (method, path, token, body) => {
    const res = await fetch(`${BASE}/api${path}`, {
      method,
      headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
      body: body ? JSON.stringify(body) : undefined,
    })
    return (await res.json()).data
  }
  const admin = await call('POST', '/auth/login', null, { username: 'admin', password: '123456' })
  const teams = await call('GET', '/teams/my', admin.token)
  if (teams.length === 0) await call('POST', '/teams', admin.token, { teamName: '管理员的团队' })
}

const browser = await chromium.launch({ executablePath: EDGE, headless: true })
const context = await browser.newContext({ viewport: { width: 1280, height: 800 } })
const page = await context.newPage()
const consoleErrors = []
page.on('console', (m) => m.type() === 'error' && consoleErrors.push(m.text()))
page.on('pageerror', (e) => consoleErrors.push('pageerror: ' + e.message))

const wsFrames = []
page.on('websocket', (ws) => {
  ws.on('framereceived', (f) => wsFrames.push(String(f.payload)))
})

async function toast() {
  const el = page.locator('.el-message').last()
  await el.waitFor({ timeout: 5000 })
  return (await el.innerText()).trim()
}

try {
  // 1. 未登录访问受保护页 -> 登录页，带 redirect
  await page.goto(BASE + '/stats')
  await page.waitForURL('**/login**')
  check('未登录访问 /stats 跳转登录页并带 redirect', page.url().includes('redirect=') && page.url().includes('stats'), page.url())
  await page.screenshot({ path: OUT + '/01-login.png' })

  // 2. 错误密码
  await page.getByPlaceholder('用户名').fill('admin')
  await page.getByPlaceholder('密码').fill('wrong-password')
  await page.getByRole('button', { name: '登录' }).click()
  const t1 = await toast()
  check('错误密码提示后端文案且停留在登录页', t1.includes('用户名或密码错误') && page.url().includes('/login'), t1)
  check('错误密码没有触发"登录已失效"流程', !t1.includes('失效'))

  // 3. admin 登录 -> 回到 redirect 页面
  await page.getByPlaceholder('密码').fill('123456')
  await page.getByRole('button', { name: '登录' }).click()
  await page.waitForURL((u) => u.pathname === '/stats')
  check('admin 登录后回到 redirect 指向的 /stats', new URL(page.url()).pathname === '/stats', page.url())

  const adminItems = await page.locator('.shell__side .el-menu-item').allInnerTexts()
  check('admin 看到 3 个管理入口', ['用户管理', '角色与权限', '操作日志'].every((t) => adminItems.some((i) => i.includes(t))), adminItems.join(' | '))

  // 4. WebSocket
  await page.locator('.shell__ws[aria-label="实时连接正常"]').waitFor({ timeout: 8000 }).then(
    () => check('WebSocket 连接成功（状态点为正常）', true),
    async () => check('WebSocket 连接成功（状态点为正常）', false, await page.locator('.shell__ws').getAttribute('aria-label')),
  )
  await page.screenshot({ path: OUT + '/02-shell-admin.png' })

  // 5. 退出登录
  await page.locator('.shell__user').click()
  await page.getByText('退出登录').click()
  await page.waitForURL('**/login**')
  const tokenAfterLogout = await page.evaluate(() => localStorage.getItem('rtc.token'))
  check('退出登录后清除令牌并回到登录页', tokenAfterLogout === null)

  // 6. 注册新用户 -> 自动登录
  const suffix = String(Date.now()).slice(-8)
  const username = 'e2e' + suffix
  await page.getByRole('link', { name: '注册' }).click()
  await page.waitForURL('**/register**')
  await page.getByPlaceholder('登录用的用户名').fill(username)
  await page.getByPlaceholder('显示给团队成员的名字').fill('E2E ' + suffix)
  await page.getByPlaceholder('至少 6 位').fill('pass1234')
  await page.getByPlaceholder('再次输入密码').fill('pass1234')
  await page.getByRole('button', { name: '注册并登录' }).click()
  await page.waitForURL((u) => u.pathname === '/teams')
  check('注册成功后自动登录并进入 /teams', new URL(page.url()).pathname === '/teams', page.url())

  const userItems = await page.locator('.shell__side .el-menu-item').allInnerTexts()
  check('普通用户看不到管理入口', !userItems.some((i) => ['用户管理', '角色与权限', '操作日志'].some((t) => i.includes(t))), userItems.join(' | '))
  await page.screenshot({ path: OUT + '/03-shell-user.png' })

  // 7. 普通用户直接访问管理页 -> 403 页
  await page.goto(BASE + '/admin/users')
  await page.getByText('无权访问').first().waitFor({ timeout: 5000 })
  check('普通用户直达 /admin/users 显示无权访问页', true)

  // 8. 改密码：旧密码错误 / 正确
  await page.goto(BASE + '/teams')
  await page.locator('.shell__user').click()
  await page.getByText('修改密码').click()
  const dlg = page.locator('.el-dialog').last()
  const inputs = dlg.locator('input[type=password]')
  await inputs.nth(0).fill('not-the-old-one')
  await inputs.nth(1).fill('newpass123')
  await inputs.nth(2).fill('newpass123')
  await dlg.getByRole('button', { name: '确认修改' }).click()
  const t2 = await toast()
  check('旧密码错误时提示后端文案', t2.includes('当前密码不正确'), t2)
  await inputs.nth(0).fill('pass1234')
  await dlg.getByRole('button', { name: '确认修改' }).click()
  await page.waitForFunction(() => [...document.querySelectorAll('.el-message')].some((e) => e.textContent.includes('密码已修改')))
  check('旧密码正确时修改成功', true)

  // 9. 令牌失效 -> 跳登录
  await page.evaluate(() => localStorage.setItem('rtc.token', 'not-a-valid-jwt'))
  await page.goto(BASE + '/my-tasks')
  await page.waitForURL('**/login**')
  check('伪造令牌访问受保护页被踢回登录页并带 redirect', page.url().includes('my-tasks'), page.url())

  // 10. 已登录访问 /login 被弹回
  await page.getByPlaceholder('用户名').fill(username)
  await page.getByPlaceholder('密码').fill('newpass123')
  await page.getByRole('button', { name: '登录' }).click()
  await page.waitForURL((u) => u.pathname === '/my-tasks')
  await page.goto(BASE + '/login')
  await page.waitForURL((u) => u.pathname === '/teams')
  check('改密码后可用新密码登录；已登录访问 /login 跳回 /teams', true)

  // 11. 开放重定向
  await page.evaluate(() => localStorage.clear())
  await page.goto(BASE + '/login?redirect=https://evil.example/x')
  await page.getByPlaceholder('用户名').fill(username)
  await page.getByPlaceholder('密码').fill('newpass123')
  await page.getByRole('button', { name: '登录' }).click()
  await page.waitForURL((u) => u.pathname === '/teams')
  check('redirect 指向外站时被忽略', new URL(page.url()).origin === new URL(BASE).origin, page.url())

  check('WebSocket 收到过 ONLINE_STATUS 消息', wsFrames.some((f) => f.includes('ONLINE_STATUS')), wsFrames.slice(0, 2).join(' ; '))
} catch (error) {
  check('脚本异常中断', false, String(error).split('\n')[0])
  await page.screenshot({ path: OUT + '/99-failure.png' }).catch(() => undefined)
} finally {
  console.log('--- console errors:', consoleErrors.length ? consoleErrors.join('\n  ') : 'none')
  await browser.close()
  const failed = results.filter((r) => !r.ok).length
  console.log(`--- ${results.length - failed}/${results.length} passed`)
  process.exitCode = failed ? 1 : 0
}
