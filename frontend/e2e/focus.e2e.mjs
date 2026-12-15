import { mkdir } from 'node:fs/promises'
import { WEB, SHOTS, suffix, api, launch, makeUser, openPage, reporter } from './lib.mjs'

const result = reporter()
const owner = await makeUser('focusowner')
const member = await makeUser('focusmember')
const team = (await api('POST', '/teams', { token: owner.token, body: { teamName: '专注验收' + suffix } })).data
await api('POST', '/teams/join', { token: member.token, body: { inviteCode: team.inviteCode } })
const project = (await api('POST', '/projects', {
  token: owner.token,
  body: { teamId: team.id, projectName: '专注验收项目' },
})).data
const task = (await api('POST', '/tasks', {
  token: owner.token,
  body: { projectId: project.id, title: '专注验收任务' + suffix, assigneeId: member.id, priority: 2 },
})).data

await mkdir(SHOTS, { recursive: true })
const browser = await launch()
try {
  const ownerPage = await openPage(browser, owner)
  const memberPage = await openPage(browser, member)
  const participant = ownerPage.getByRole('listitem').filter({ hasText: task.title })
  const float = memberPage.getByRole('link', { name: '打开专注计时器' })
  const timer = memberPage.getByRole('timer')
  const minutes = memberPage.getByRole('spinbutton', { name: '计划时长（分钟）' })
  const connected = (page) => page.getByRole('status', { name: '实时连接正常' })
  const updates = []
  ownerPage.on('websocket', (socket) => {
    if (!new URL(socket.url()).pathname.endsWith('/api/ws')) return
    socket.on('framereceived', ({ payload }) => {
      const message = JSON.parse(String(payload))
      if (message.type === 'FOCUS_UPDATED' && message.data.userId === member.id && message.data.teamId === team.id) {
        updates.push(message.data.remainMinutes)
      }
    })
  })
  await Promise.all([ownerPage.goto(WEB + '/focus'), memberPage.goto(WEB + '/my-tasks')])
  await connected(ownerPage).waitFor()
  await connected(memberPage).waitFor()
  await result.expectVisible('团队专注室初始为空', ownerPage.getByText('当前没有成员在专注。'))
  await memberPage.getByRole('row').filter({ hasText: task.title }).getByRole('link', { name: '专注', exact: true }).click()
  await result.expectVisible('任务入口预选了当前任务', memberPage.getByText(task.title, { exact: true }))
  await result.expectVisible('显示计划时长输入框', minutes)
  result.check('默认计划 25 分钟', await minutes.inputValue() === '25')

  await minutes.fill('0')
  result.check('低于 1 分钟时禁用开始', await memberPage.getByRole('button', { name: '开始专注' }).isDisabled())
  await minutes.fill('1')
  await memberPage.getByRole('button', { name: '开始专注' }).click()
  await result.expectVisible('启动专注后显示倒计时', timer)
  await result.expectVisible('队友无需刷新即可看到成员与任务', participant.getByText(task.title))
  await result.expectVisible('队友看到服务端计划分钟', participant.getByText('约 1 分钟', { exact: true }))
  const state = await api('GET', '/focus/my', { token: member.token })
  result.check('后端记录是所选任务，计划为 1 分钟', state.data.ongoing.taskId === task.id && state.data.ongoing.planMinutes === 1)
  await memberPage.screenshot({ path: SHOTS + '/p5-01-focus-world.png' })

  await memberPage.getByRole('menuitem', { name: '我的任务' }).click()
  await result.expectVisible('切换页面后悬浮计时器继续显示', float)
  await memberPage.reload()
  await result.expectVisible('刷新后从服务端恢复悬浮计时器', float)
  await float.click()
  await result.expectVisible('从悬浮计时器继续原会话', timer)
  await ownerPage.reload()
  await connected(ownerPage).waitFor()
  await result.expectVisible('队友刷新后通过在线接口恢复场景', participant.getByText(task.title))

  await result.expectVisible('团队实时倒计时归零后显示待确认', participant.getByText('待确认', { exact: true }), 125000)
  result.check('真实 WebSocket 收到了该成员的每分钟更新时间', updates.includes(0))
  await result.expectVisible('本人倒计时归零后提示确认结果', memberPage.getByText('时间到，确认本次专注结果。'))
  const atZero = await api('GET', '/focus/my', { token: member.token })
  result.check('归零后会话仍在，等待明确结束', atZero.data.ongoing?.id === state.data.ongoing.id)
  await memberPage.getByRole('button', { name: '完成专注', exact: true }).click()
  await memberPage.getByRole('button', { name: '确认完成', exact: true }).click()
  await result.expectVisible('队友看到完成反馈', ownerPage.getByText(member.nickname + '完成了本次专注'))
  await result.expectVisible('完成后移出团队场景', ownerPage.getByText('当前没有成员在专注。'))
  result.check('完成后服务端无进行中会话', (await api('GET', '/focus/my', { token: member.token })).data.ongoing === null)

  await memberPage.getByRole('link', { name: '前往我的任务' }).click()
  await memberPage.getByRole('row').filter({ hasText: task.title }).getByRole('link', { name: '专注', exact: true }).click()
  await memberPage.getByRole('button', { name: '开始专注' }).click()
  await participant.getByText(task.title).waitFor()
  await memberPage.getByRole('button', { name: '中断', exact: true }).click()
  await memberPage.getByRole('button', { name: '确认中断', exact: true }).click()
  await result.expectVisible('队友看到中断反馈', ownerPage.getByText(member.nickname + '中断了本次专注'))
  result.check('中断后服务端无进行中会话', (await api('GET', '/focus/my', { token: member.token })).data.ongoing === null)
  const errors = [...ownerPage.errors, ...memberPage.errors]
  result.check('无页面运行异常或未解析组件警告', errors.length === 0, errors.join(' | '))
} catch (error) {
  result.check('专注验收流程', false, String(error))
} finally {
  await browser.close()
  result.finish()
}
