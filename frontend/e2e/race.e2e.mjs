import { WEB, api, launch, makeUser, openPage, reporter, suffix } from './lib.mjs'

const t = reporter()
const browser = await launch()
let releasePending = () => {}
try {
  const user = await makeUser('race')
  const team = (await api('POST', '/teams', { token: user.token, body: { teamName: '竞态回归' + suffix } })).data
  const project = (await api('POST', '/projects', { token: user.token, body: { teamId: team.id, projectName: '竞态项目' + suffix } })).data
  for (const [title, completed] of [['竞态待办', false], ['竞态完成', true]]) {
    const task = (await api('POST', '/tasks', { token: user.token, body: { projectId: project.id, title, assigneeId: user.id, priority: 1 } })).data
    if (completed) {
      await api('PUT', `/tasks/${task.id}/status`, { token: user.token, body: { status: 'DOING' } })
      await api('PUT', `/tasks/${task.id}/status`, { token: user.token, body: { status: 'DONE' } })
    }
  }
  const page = await openPage(browser, user)
  await page.routeWebSocket('**/api/ws**', (socket) => socket.close())
  for (const [label, path, endpoint] of [
    ['项目任务', `/projects/${project.id}/tasks`, '/api/tasks'],
    ['我的任务', '/my-tasks', '/api/tasks/mine'],
  ]) {
    await page.goto(WEB + path)
    await page.locator('.el-table__row', { hasText: '竞态待办' }).waitFor()
    let captured
    const held = new Promise((resolve) => { captured = resolve })
    const released = new Promise((resolve) => { releasePending = resolve })
    const handler = async (route) => {
      const url = new URL(route.request().url())
      if (url.pathname !== endpoint || url.searchParams.get('status') !== 'TODO') return route.continue()
      const response = await route.fetch()
      captured()
      await released
      await route.fulfill({ response })
    }
    await page.route('**/api/tasks**', handler)
    await page.locator('.el-radio-button', { hasText: '待办' }).click()
    await held
    await page.locator('.el-radio-button', { hasText: '已完成' }).click()
    await page.locator('.el-table__row', { hasText: '竞态完成' }).waitFor()
    const oldResponse = page.waitForResponse((response) => {
      const url = new URL(response.url())
      return url.pathname === endpoint && url.searchParams.get('status') === 'TODO'
    })
    releasePending()
    await (await oldResponse).finished()
    await page.waitForTimeout(1000)
    t.check(`${label}旧筛选响应不能覆盖当前筛选`,
      await page.locator('.el-table__row', { hasText: '竞态完成' }).count() === 1 &&
      await page.locator('.el-table__row', { hasText: '竞态待办' }).count() === 0)
    await page.unroute('**/api/tasks**', handler)
  }
  // 旧账号请求延迟返回 401 时，保留用户刚建立的新账号会话。
  const nextUser = await makeUser('next')
  let capturedExpired
  const expiredHeld = new Promise((resolve) => { capturedExpired = resolve })
  const expiredReleased = new Promise((resolve) => { releasePending = resolve })
  const expiredHandler = async (route) => {
    const url = new URL(route.request().url())
    if (url.pathname !== '/api/tasks/mine' || url.searchParams.get('status') !== 'TODO') return route.continue()
    capturedExpired()
    await expiredReleased
    await route.fulfill({ status: 401, contentType: 'application/json', body: JSON.stringify({ code: 401, msg: '登录已失效', data: null }) })
  }
  await page.route('**/api/tasks/mine**', expiredHandler)
  await page.locator('.el-radio-button', { hasText: '待办' }).click()
  await expiredHeld
  await page.locator('.shell__user').click()
  await page.getByText('退出登录').click()
  await page.waitForURL('**/login**')
  await page.getByPlaceholder('用户名').fill(nextUser.username)
  await page.getByPlaceholder('密码').fill('pass1234')
  await page.getByRole('button', { name: '登录', exact: true }).click()
  await page.waitForURL((url) => url.pathname === '/teams')
  const newToken = await page.evaluate(() => localStorage.getItem('rtc.token'))
  const expiredResponse = page.waitForResponse((response) => response.url().includes('/api/tasks/mine') && response.status() === 401)
  releasePending()
  await (await expiredResponse).finished()
  await page.waitForTimeout(1000)
  t.check('旧账号的延迟401保留新账号会话',
    newToken !== null && newToken !== user.token &&
    await page.evaluate(() => localStorage.getItem('rtc.token')) === newToken &&
    new URL(page.url()).pathname === '/teams')
  await page.unroute('**/api/tasks/mine**', expiredHandler)
  await page.route('**/api/tasks/mine**', (route) => route.fulfill({
    status: 401, contentType: 'application/json', body: JSON.stringify({ code: 401, msg: '登录已失效', data: null }),
  }))
  await page.getByRole('menuitem', { name: '我的任务', exact: true }).click()
  await page.waitForURL('**/login**')
  t.check('当前账号的401仍清理会话并跳转登录', await page.evaluate(() => localStorage.getItem('rtc.token')) === null)
  t.check('竞态测试无未处理页面异常', page.errors.length === 0, page.errors.join(' | '))
} catch (error) {
  t.check('竞态脚本执行', false, String(error))
} finally {
  releasePending()
  await browser.close()
  t.finish()
}
