import { WEB, suffix, api, launch, makeUser, openPage, reporter } from './lib.mjs'

const result = reporter()
const user = await makeUser('smokemobile')
const admin = (await api('POST', '/auth/login', {
  body: { username: process.env.RTC_ADMIN_USER ?? 'admin', password: process.env.RTC_ADMIN_PASSWORD ?? '123456' },
})).data
const viewport = { width: 320, height: 740 }
const browser = await launch()

async function fits(page) {
  return page.evaluate(() => {
    const shell = document.querySelector('.shell__content')
    return document.documentElement.scrollWidth <= window.innerWidth &&
      (!shell || shell.scrollWidth <= shell.clientWidth)
  })
}

try {
  const guest = await browser.newPage({ viewport })
  await guest.goto(WEB + '/login')
  await guest.getByRole('button', { name: /^登\s*录$/ }).waitFor()
  result.check('320px 登录页无横向溢出', await fits(guest))
  await guest.close()

  const page = await openPage(browser, user, viewport)
  await page.goto(WEB + '/stats')
  await result.expectVisible('无团队时给出可操作的统计空状态', page.getByRole('link', { name: '前往我的团队' }))
  const team = (await api('POST', '/teams', { token: user.token, body: { teamName: '窄屏验收' + suffix } })).data
  const project = (await api('POST', '/projects', { token: user.token, body: { teamId: team.id, projectName: '窄屏项目' } })).data
  await page.reload()
  await page.getByRole('heading', { name: team.teamName }).waitFor()
  await page.getByRole('region', { name: '任务完成趋势' }).locator('canvas').waitFor()
  result.check('320px 团队统计无横向溢出', await fits(page))
  const trendData = page.getByText('查看趋势数据')
  await trendData.press('Enter')
  await result.expectVisible('键盘可展开趋势数据', page.getByRole('region', { name: '任务完成趋势' }).locator('dl dt').first())

  for (const [path, ready] of [
    ['/teams', page.getByRole('heading', { name: team.teamName })],
    ['/teams/' + team.id, page.getByRole('button', { name: '复制' })],
    ['/teams/' + team.id + '/projects', page.getByRole('heading', { name: project.projectName })],
    ['/projects/' + project.id + '/tasks', page.getByRole('heading', { name: project.projectName })],
    ['/my-tasks', page.getByText('没有指派给你的任务')],
    ['/notifications', page.getByText('暂无通知')],
    ['/focus', page.getByRole('link', { name: '前往我的任务' })],
  ]) {
    await page.goto(WEB + path)
    await ready.waitFor()
    result.check('320px 页面无横向溢出 ' + path, await fits(page))
  }
  await page.context().close()

  const adminPage = await openPage(browser, admin, viewport)
  await adminPage.route((url) => url.pathname === '/api/users', (route) => route.fulfill({
    status: 403, json: { code: 403, msg: '无权限', data: null },
  }), { times: 1 })
  await adminPage.goto(WEB + '/admin/users')
  await result.expectVisible('服务端拒绝时显示明确错误', adminPage.getByRole('status').getByText('无权限'))
  await adminPage.getByRole('button', { name: '重试' }).press('Enter')
  await result.expectVisible('键盘触发重试后恢复用户列表', adminPage.getByRole('button', { name: '修改角色' }).first())
  result.check('320px 管理页卡片无横向溢出', await fits(adminPage))
  await adminPage.getByRole('button', { name: '修改角色' }).first().press('Enter')
  const dialog = adminPage.getByRole('dialog', { name: '修改角色' })
  await result.expectVisible('键盘可以打开管理弹窗', dialog)
  await dialog.getByRole('combobox', { name: '新角色' }).waitFor()
  await dialog.getByRole('button', { name: '取消' }).press('Escape')
  await dialog.waitFor({ state: 'hidden' })
  result.check('Escape 可关闭管理弹窗', !(await dialog.isVisible()))
  await adminPage.locator('.shell__user').click()
  await adminPage.getByRole('menuitem', { name: '角色与权限' }).click()
  await adminPage.getByRole('button', { name: '绑定权限' }).first().waitFor()
  result.check('手机账号菜单进入角色管理', await fits(adminPage))
  await adminPage.locator('.shell__user').click()
  await adminPage.getByRole('menuitem', { name: '操作日志' }).click()
  await adminPage.waitForURL('**/admin/logs')
  await adminPage.locator('.rtc-records').waitFor()
  result.check('手机账号菜单进入操作日志', await fits(adminPage))
  result.check('无浏览器运行错误', adminPage.errors.length === 0, adminPage.errors.join(' | '))
} catch (error) {
  result.check('窄屏与键盘验收流程', false, String(error))
} finally {
  await browser.close()
  result.finish()
}
