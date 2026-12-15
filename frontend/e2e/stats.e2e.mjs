import { WEB, suffix, api, launch, makeUser, openPage, reporter } from './lib.mjs'

const result = reporter()
const owner = await makeUser('statowner')
const member = await makeUser('statmember')
const observer = await makeUser('statobserver')
const team = (await api('POST', '/teams', { token: owner.token, body: { teamName: '统计验收' + suffix } })).data
for (const user of [member, observer]) await api('POST', '/teams/join', { token: user.token, body: { inviteCode: team.inviteCode } })
const project = (await api('POST', '/projects', {
  token: owner.token, body: { teamId: team.id, projectName: '统计验收项目' },
})).data
const task = (await api('POST', '/tasks', {
  token: owner.token, body: { projectId: project.id, title: '统计验收任务', assigneeId: member.id, priority: 2 },
})).data
const other = (await api('POST', '/teams', { token: observer.token, body: { teamName: '空统计团队' + suffix } })).data

const browser = await launch()
try {
  const page = await openPage(browser, observer)
  await page.addInitScript((id) => localStorage.setItem('rtc.currentTeamId', String(id)), team.id)
  await page.goto(WEB + '/stats')
  const trend = page.getByRole('region', { name: '任务完成趋势' })
  const presence = page.getByRole('region', { name: /在线成员/ })
  const ranking = page.getByRole('region', { name: '项目专注排行' })
  const done = page.locator('dl').filter({ has: page.getByText('完成率', { exact: true }) }).getByText('100%', { exact: true })
  await result.expectVisible('统计使用当前团队', page.getByRole('heading', { name: team.teamName, exact: true }))
  await result.expectVisible('生成趋势图', trend.locator('canvas'))
  await trend.getByText('查看趋势数据').click()
  result.check('默认最近 7 天', await trend.locator('dl div').count() === 7)
  await result.expectVisible('项目排行有空状态', ranking.getByText('该项目暂无已结束的专注'))
  await result.expectVisible('本人的连接进入在线名单', presence.getByText(observer.nickname))

  const memberPage = await openPage(browser, member)
  await memberPage.goto(WEB + '/my-tasks')
  await result.expectVisible('在线名单随队友连接刷新', presence.getByText(member.nickname))
  const start = await api('POST', '/focus/start', { token: member.token, body: { taskId: task.id, planMinutes: 25 } })
  if (!start.data) throw new Error(`专注准备失败 (${start.status}) ${start.msg}`)
  const focus = start.data
  await result.expectVisible('在线名单实时显示专注任务', presence.getByText(/专注中 · 统计验收任务/))
  await api('POST', '/focus/finish', { token: member.token, body: { focusId: focus.id, isCompleted: 1 } })
  await result.expectVisible('专注结束后刷新项目排行', ranking.getByText('查看完整排行'))
  await ranking.getByText('查看完整排行').click()
  await result.expectVisible('排行文字包含队友昵称', ranking.getByText(new RegExp(member.nickname)))

  for (const status of ['DOING', 'DONE']) {
    const changed = await api('PUT', '/tasks/' + task.id + '/status', { token: member.token, body: { status } })
    result.check('后端已变更任务为 ' + status, changed.status === 200, changed.msg)
  }
  await result.expectVisible('观察者无需刷新即可看到趋势增加 1 次', trend.getByText('1 次', { exact: true }), 15000)
  await result.expectVisible('完成率同步更新', done)
  const firstDate = await trend.locator('dl dt').first().innerText()
  await trend.getByLabel('开始日期').fill(firstDate)
  await trend.getByLabel('结束日期').fill(firstDate)
  await trend.getByRole('button', { name: '应用' }).click()
  await trend.locator('summary').waitFor()
  await trend.getByText('查看趋势数据').click()
  result.check('日期范围只保留所选日期', await trend.locator('dl dt').allTextContents().then((dates) => dates.join() === firstDate))
  await trend.getByRole('button', { name: '恢复默认' }).click()
  await page.getByRole('combobox', { name: '当前团队' }).press('ArrowDown')
  await page.getByRole('option', { name: other.teamName, exact: true }).click()
  await result.expectVisible('切换团队清空上一团队的项目排行', ranking.getByText('团队暂无进行中的项目'))
  result.check('无浏览器运行错误', page.errors.length === 0, page.errors.join(' | '))
} catch (error) {
  result.check('统计验收流程', false, String(error))
} finally {
  await browser.close()
  result.finish()
}
