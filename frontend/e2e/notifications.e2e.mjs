import { mkdir } from 'node:fs/promises'
import { WEB, SHOTS, suffix, api, launch, makeUser, openPage, reporter } from './lib.mjs'

const result = reporter()
const owner = await makeUser('noticeowner')
const member = await makeUser('noticemember')
const team = (await api('POST', '/teams', { token: owner.token, body: { teamName: '通知验收' + suffix } })).data
await api('POST', '/teams/join', { token: member.token, body: { inviteCode: team.inviteCode } })
const project = (await api('POST', '/projects', {
  token: owner.token,
  body: { teamId: team.id, projectName: '通知验收项目' },
})).data

async function assign(title) {
  const response = await api('POST', '/tasks', {
    token: owner.token,
    body: { projectId: project.id, title, assigneeId: member.id, priority: 2 },
  })
  if (response.status !== 200) throw new Error('创建验收任务失败：' + response.msg)
  return response.data
}

await mkdir(SHOTS, { recursive: true })
const browser = await launch()
try {
  const ownerPage = await openPage(browser, owner)
  const memberPage = await openPage(browser, member)
  await memberPage.addInitScript(() => {
    window.rtcTestSockets = []
    window.WebSocket = class extends WebSocket {
      constructor(...args) {
        super(...args)
        window.rtcTestSockets.push(this)
      }
    }
  })

  await Promise.all([ownerPage.goto(WEB + '/teams'), memberPage.goto(WEB + '/notifications')])
  const connected = (page) => page.getByRole('status', { name: '实时连接正常' })
  const bell = (count) => memberPage.getByRole('link', { name: `通知中心，${count} 条未读`, exact: true })
  const row = (title) => memberPage.getByRole('listitem').filter({ hasText: title })
  const filter = (label) => memberPage.locator('.el-radio-button').filter({ hasText: new RegExp('^' + label + '$') })
  await connected(ownerPage).waitFor()
  await connected(memberPage).waitFor()
  await result.expectVisible('新用户进入通知中心时显示空状态', memberPage.getByText('暂无通知', { exact: true }))
  await result.expectVisible('登录后铃铛显示未读数 0', bell(0))

  const firstTitle = '实时指派验收' + suffix
  const task = await assign(firstTitle)
  await result.expectVisible('成员即时收到任务指派弹窗', memberPage.locator('.rtc-task-notice').getByText(firstTitle))
  await result.expectVisible('通知中心无需刷新即可看到指派记录', row(firstTitle))
  await result.expectVisible('指派后铃铛显示 1 条未读', bell(1))
  await memberPage.screenshot({ path: SHOTS + '/p4-01-live-assignment.png' })

  await filter('未读').click()
  await row(firstTitle).getByRole('button', { name: '标为已读', exact: true }).click()
  await result.expectVisible('单条已读后从未读列表移除', memberPage.getByText('没有未读通知', { exact: true }))
  await result.expectVisible('单条已读后铃铛清零', bell(0))
  await filter('已读').click()
  await result.expectVisible('已读筛选能找到原指派记录', row(firstTitle))

  const updated = await api('PUT', `/tasks/${task.id}/status`, { token: owner.token, body: { status: 'DOING' } })
  result.check('任务更新为进行中成功', updated.status === 200)
  await result.expectVisible('指派人实时收到状态变更提示', memberPage.locator('.rtc-task-notice').getByText(/更新为进行中/))
  await result.expectVisible('创建者也收到状态变更提示', ownerPage.locator('.rtc-task-notice').getByText(/更新为进行中/))
  await result.expectVisible('状态变更写入指派人未读数', bell(1))
  await result.expectVisible('创建者的铃铛仍为 0', ownerPage.getByRole('link', { name: '通知中心，0 条未读', exact: true }))

  await filter('未读').click()
  await result.expectVisible('未读筛选展示状态变更记录', row(firstTitle))
  const allRead = memberPage.getByRole('button', { name: '全部标为已读', exact: true })
  await allRead.click()
  await result.expectVisible('全部已读后未读数归零', bell(0))
  await result.expectVisible('全部已读后显示未读空状态', memberPage.getByText('没有未读通知', { exact: true }))

  const missedTitle = '断线指派验收' + suffix
  let holdReconnect
  const reconnectGate = new Promise((resolve) => { holdReconnect = resolve })
  const pauseAuthCheck = async (route) => {
    await reconnectGate
    await route.continue()
  }
  await memberPage.route('**/api/auth/info', pauseAuthCheck)
  try {
    await memberPage.evaluate(() => window.rtcTestSockets.at(-1).close())
    await memberPage.getByRole('status', { name: '实时连接中…' }).waitFor()
    await assign(missedTitle)
  } finally {
    holdReconnect()
  }
  await connected(memberPage).waitFor()
  await result.expectVisible('重连后补拉断线期间的通知', row(missedTitle))
  await result.expectVisible('重连后补拉未读数', bell(1))
  await memberPage.screenshot({ path: SHOTS + '/p4-02-reconnect-inbox.png' })

  const pagination = memberPage.locator('.inbox__pager')
  for (let index = 1; index <= 10; index++) await assign(`通知分页验收 ${index} ${suffix}`)
  await result.expectVisible('共 11 条未读时出现分页', pagination.getByText(/11/))
  await pagination.locator('.btn-next').click()
  await result.expectVisible('第二页显示最早的未读通知', row(missedTitle))
  await row(missedTitle).getByRole('button', { name: '标为已读', exact: true }).click()
  await result.expectVisible('最后一页读完后自动回到有效页', row(`通知分页验收 10 ${suffix}`))
  await result.expectVisible('分页操作后未读数为 10', bell(10))

  const errors = [...ownerPage.errors, ...memberPage.errors]
  result.check('无页面运行异常或未解析组件警告', errors.length === 0, errors.join(' | '))
} catch (error) {
  result.check('通知验收流程', false, String(error))
} finally {
  await browser.close()
  result.finish()
}
