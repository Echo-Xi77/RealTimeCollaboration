import { WEB, suffix, api, launch, makeUser, openPage, reporter } from './lib.mjs'

const result = reporter()
const account = await makeUser('adminsample')
const delegated = await makeUser('admindelegate')
const admin = (await api('POST', '/auth/login', {
  body: { username: process.env.RTC_ADMIN_USER ?? 'admin', password: process.env.RTC_ADMIN_PASSWORD ?? '123456' },
})).data
const roleCode = 'QA_' + suffix
const roleName = '验收角色 ' + suffix
const renamed = '委派用户管理 ' + suffix
const browser = await launch()

try {
  const ordinary = await openPage(browser, account)
  for (const path of ['users', 'roles', 'logs']) {
    await ordinary.goto(WEB + '/admin/' + path)
    await result.expectVisible('普通用户被拦在 /admin/' + path + ' 外', ordinary.getByText('当前账号没有访问该页面的权限。'))
  }
  result.check('普通用户调用管理接口返回 403', (await api('GET', '/users', { token: account.token })).status === 403)
  await ordinary.context().close()

  const page = await openPage(browser, admin)
  await page.goto(WEB + '/admin/roles')
  await page.getByRole('button', { name: '新建角色' }).click()
  const dialog = page.getByRole('dialog')
  await dialog.getByRole('textbox', { name: '角色代码' }).fill(roleCode)
  await dialog.getByRole('textbox', { name: '角色名称' }).fill(roleName)
  await dialog.getByRole('button', { name: '保存' }).click()
  const roleRow = page.getByRole('row').filter({ hasText: roleCode })
  await result.expectVisible('新建角色写入真实角色列表', roleRow.getByText(roleName))
  await roleRow.getByRole('button', { name: '重命名' }).click()
  await dialog.getByRole('textbox', { name: '角色名称' }).fill(renamed)
  await dialog.getByRole('button', { name: '保存' }).click()
  await result.expectVisible('角色名称更新', roleRow.getByText(renamed))

  await roleRow.getByRole('button', { name: '绑定权限' }).click()
  await dialog.getByRole('checkbox', { name: /user:manage/ }).press('Space')
  await dialog.getByRole('button', { name: '保存' }).click()
  await roleRow.getByText('1 项权限').click()
  await result.expectVisible('绑定的权限可在角色行查看', roleRow.getByText('user:manage', { exact: true }))
  const roles = (await api('GET', '/roles', { token: admin.token })).data
  const role = roles.find((item) => item.roleCode === roleCode)
  await api('PUT', '/users/' + delegated.id + '/role', { token: admin.token, body: { roleId: role.id } })

  await page.getByRole('menuitem', { name: '用户管理' }).click()
  const query = page.getByRole('textbox', { name: '搜索用户' })
  await query.fill(account.nickname)
  await query.press('Enter')
  const userRow = page.getByRole('row').filter({ hasText: account.username })
  await result.expectVisible('按昵称搜索用户', userRow.getByRole('cell', { name: account.username, exact: true }))
  await userRow.getByRole('button', { name: '禁用' }).click()
  await dialog.getByRole('button', { name: '确认禁用' }).click()
  await result.expectVisible('禁用后可重新启用', userRow.getByRole('button', { name: '启用' }))
  result.check('禁用账号无法新登录', (await api('POST', '/auth/login', {
    body: { username: account.username, password: 'pass1234' },
  })).status === 401)
  await userRow.getByRole('button', { name: '启用' }).click()
  await dialog.getByRole('button', { name: '确认启用' }).click()
  await result.expectVisible('重新启用后状态正常', userRow.getByText('正常', { exact: true }))

  await userRow.getByRole('button', { name: '修改角色' }).click()
  await page.waitForTimeout(600) // 等对话框的打开动画结束，否则焦点被对话框收回，下拉会立刻关闭
  await dialog.getByRole('combobox', { name: '新角色' }).press('ArrowDown')
  await page.getByRole('option', { name: new RegExp(roleCode) }).click()
  await dialog.getByRole('button', { name: '保存角色' }).click()
  await result.expectVisible('新角色替换原用户角色', userRow.getByText(roleCode, { exact: true }))

  const limited = await openPage(browser, delegated)
  await limited.goto(WEB + '/admin/users')
  await result.expectVisible('仅有用户权限仍可进入用户管理', limited.getByRole('textbox', { name: '搜索用户' }))
  result.check('委派用户无角色管理入口', await limited.getByRole('menuitem', { name: '角色与权限' }).count() === 0)
  await limited.getByRole('textbox', { name: '搜索用户' }).fill(account.username)
  await limited.getByRole('button', { name: '搜索' }).click()
  await limited.getByRole('row').filter({ hasText: account.username }).getByRole('button', { name: '修改角色' }).click()
  await result.expectVisible('仅有用户权限时可通过角色 ID 修改', limited.getByRole('spinbutton', { name: '新角色 ID' }))
  await limited.getByRole('spinbutton', { name: '新角色 ID' }).fill(String(roles.find(({ roleCode }) => roleCode === 'USER').id))
  await limited.getByRole('dialog').getByRole('button', { name: '保存角色' }).click()
  await result.expectVisible('按 ID 修改角色成功', limited.getByRole('row').filter({ hasText: account.username }).getByText('USER', { exact: true }))
  await limited.context().close()

  await page.getByRole('menuitem', { name: '角色与权限' }).click()
  await roleRow.getByRole('button', { name: '绑定权限' }).click()
  await dialog.getByRole('checkbox', { name: /user:manage/ }).press('Space')
  await dialog.getByRole('button', { name: '保存' }).click()
  await result.expectVisible('空权限数组清空原绑定', roleRow.getByText('未绑定', { exact: true }))

  const team = (await api('POST', '/teams', { token: account.token, body: { teamName: '日志验收' + suffix } })).data
  const project = (await api('POST', '/projects', { token: account.token, body: { teamId: team.id, projectName: '日志验收项目' } })).data
  await api('POST', '/tasks', {
    token: account.token, body: { projectId: project.id, title: '日志验收任务', assigneeId: account.id, priority: 2 },
  })
  await page.getByRole('menuitem', { name: '操作日志' }).click()
  await page.getByRole('spinbutton', { name: '用户 ID' }).fill(String(account.id))
  await page.getByRole('button', { name: '筛选' }).click()
  const row = page.getByRole('row').filter({ hasText: 'TASK_ASSIGNED' }).first()
  for (let attempt = 0; attempt < 5 && !(await row.isVisible()); attempt++) {
    await page.waitForTimeout(500)
    await page.getByRole('button', { name: '筛选' }).click()
  }
  await result.expectVisible('按用户筛出真实 Kafka 操作日志', row)
  await row.getByRole('button', { name: '查看详情' }).click()
  const event = JSON.parse(await dialog.locator('pre').innerText())
  result.check('日志可查看格式化事件 JSON', event.eventType === 'TASK_ASSIGNED' && event.userId === account.id)
  result.check('无浏览器运行错误', page.errors.length === 0, page.errors.join(' | '))
} catch (error) {
  result.check('管理后台验收流程', false, String(error))
} finally {
  await browser.close()
  result.finish()
}
