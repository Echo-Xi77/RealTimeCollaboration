import { SHOTS, WEB, api, launch, makeUser, openPage, reporter, suffix } from './lib.mjs'

const t = reporter()
const browser = await launch()

// ---------- 数据准备（接口）：所有者 A、成员 B 和 C、一个项目 ----------
const A = await makeUser('owner')
const B = await makeUser('member')
const C = await makeUser('viewer')
const team = (await api('POST', '/teams', { token: A.token, body: { teamName: '任务组' + suffix } })).data
for (const user of [B, C]) await api('POST', '/teams/join', { token: user.token, body: { inviteCode: team.inviteCode } })
const project = (await api('POST', '/projects', { token: A.token, body: { teamId: team.id, projectName: '任务项目' + suffix } })).data
const url = `${WEB}/projects/${project.id}/tasks`
const row = (page, text) => page.locator('.el-table__row', { hasText: text })

const pageA = await openPage(browser, A)
const pageB = await openPage(browser, B)
const pageC = await openPage(browser, C)

try {
  // ---------- A 创建任务 ----------
  await pageA.goto(url)
  await t.expectVisible('A 进入项目页，空项目说明下一步', pageA.getByText('这个项目还没有任务'))
  await pageB.goto(url)
  await pageC.goto(url)
  await t.expectVisible('B 进入项目页', pageB.getByText('这个项目还没有任务'))
  t.check('MEMBER 看不到"新建任务"按钮', (await pageB.getByRole('button', { name: '新建任务' }).count()) === 0)

  await pageA.getByRole('button', { name: '新建任务' }).click()
  await pageA.locator('.el-dialog').getByRole('button', { name: '创建' }).click()
  await t.expectVisible('空标题时提示必填', pageA.getByText('请输入任务标题'))
  await pageA.getByPlaceholder('任务标题').fill('UI任务')
  await pageA.locator('.el-dialog .el-select').click()
  await pageA.getByRole('option', { name: new RegExp(B.nickname) }).click()
  await pageA.locator('.el-radio-button', { hasText: '高' }).click()
  await pageA.getByPlaceholder('截止时间（可选）').fill('2027-01-01 10:30:00')
  await pageA.locator('.el-dialog__title').click()
  await pageA.locator('.el-dialog').getByRole('button', { name: '创建' }).click()
  await t.expectVisible('A 创建后列表出现任务', row(pageA, 'UI任务'))
  const rowText = await row(pageA, 'UI任务').innerText()
  t.check('任务行显示指派人昵称、优先级高、截止时间', rowText.includes(B.nickname) && rowText.includes('高') && rowText.includes('2027-01-01 10:30'), rowText.replace(/\n/g, ' '))
  await pageA.screenshot({ path: SHOTS + '/p3-01-owner-list.png' })

  // B 不刷新页面就收到新任务（WebSocket TASK_ASSIGNED 触发刷新）
  await t.expectVisible('B 不刷新页面即看到新指派的任务（WS 触发刷新）', row(pageB, 'UI任务'))
  // C 与这条任务无关，不会收到 WebSocket 消息，需要手动刷新才能看到（后端没有面向全团队的任务事件）
  await pageC.reload()
  await t.expectVisible('C 刷新后也能看到任务（项目成员可见全部任务）', row(pageC, 'UI任务'))
  // ---------- 权限显隐 ----------
  const btn = (page, name) => row(page, 'UI任务').getByRole('button', { name })
  t.check('指派人 B：有"开始"和"编辑"，没有"完成"', (await btn(pageB, '开始').count()) === 1 && (await btn(pageB, '编辑').count()) === 1 && (await btn(pageB, '完成').count()) === 0)
  t.check('创建者 A（所有者）：有开始、编辑', (await btn(pageA, '开始').count()) === 1 && (await btn(pageA, '编辑').count()) === 1)
  t.check('非指派人 C：没有任何状态或编辑按钮', (await row(pageC, 'UI任务').getByRole('button').count()) === 0)

  // ---------- 状态机 ----------
  await btn(pageB, '开始').click()
  await t.expectVisible('B 开始后状态为进行中', row(pageB, 'UI任务').getByText('进行中'))
  await t.expectVisible('A 不刷新即看到进行中（TASK_STATUS_CHANGED 触发刷新）', row(pageA, 'UI任务').getByText('进行中'))
  t.check('进行中只能"完成"或"退回待办"', (await btn(pageB, '完成').count()) === 1 && (await btn(pageB, '退回待办').count()) === 1 && (await btn(pageB, '开始').count()) === 0)
  await btn(pageB, '退回待办').click()
  await t.expectVisible('退回待办后状态为待办', row(pageB, 'UI任务').getByText('待办'))
  await btn(pageB, '开始').click()
  await t.expectVisible('再次开始', row(pageB, 'UI任务').getByText('进行中'))
  await btn(pageB, '完成').click()
  await pageB.locator('.el-message-box').getByRole('button', { name: '完成' }).click()
  await t.expectVisible('确认后状态为已完成', row(pageB, 'UI任务').getByText('已完成'))
  t.check('已完成是终态：没有任何状态按钮', (await btn(pageB, '开始').count()) + (await btn(pageB, '完成').count()) + (await btn(pageB, '退回待办').count()) === 0)
  await pageB.screenshot({ path: SHOTS + '/p3-02-member-done.png' })

  // ---------- 编辑 ----------
  await btn(pageA, '编辑').click()
  await pageA.getByPlaceholder('任务标题').fill('UI任务已改')
  await pageA.getByPlaceholder('任务描述（可选）').fill('补充说明')
  await pageA.locator('.el-dialog').getByRole('button', { name: '保存' }).click()
  await t.expectVisible('A 编辑后标题和描述更新', row(pageA, '补充说明'))
  await t.expectVisible('编辑任务时保留原指派人', row(pageA, B.nickname))

  // ---------- 筛选 ----------
  await pageA.locator('.el-radio-button', { hasText: '待办' }).click()
  await t.expectVisible('筛选“待办”无结果', pageA.getByText('没有符合条件的任务'))
  await pageA.getByRole('button', { name: '清除筛选' }).click()
  await t.expectVisible('清除筛选后任务恢复显示', row(pageA, 'UI任务已改'))
  await pageA.locator('.el-radio-button', { hasText: '待办' }).click()
  await pageA.locator('.el-radio-button', { hasText: '已完成' }).click()
  await t.expectVisible('筛选"已完成"出现该任务', row(pageA, 'UI任务已改'))
  await t.expectVisible('筛选有结果时可一键清除', pageA.getByRole('button', { name: '清除筛选' }))
  await pageA.getByRole('button', { name: '清除筛选' }).click()
  await t.expectVisible('清除筛选后仍可查看全部任务', row(pageA, 'UI任务已改'))
  await pageA.locator('.el-radio-button', { hasText: '全部' }).click()
  await pageA.getByText('只看我的', { exact: true }).click()
  await t.expectVisible('A"只看我的"：没有指派给 A 的任务', pageA.getByText('没有符合条件的任务'))
  await pageA.getByText('只看我的', { exact: true }).click()
  await t.expectVisible('关闭"只看我的"后任务回来', row(pageA, 'UI任务已改'))
  // ---------- 分页、超期、我的任务 ----------
  for (let i = 1; i <= 10; i += 1) {
    await api('POST', '/tasks', { token: A.token, body: { projectId: project.id, title: `批量${i}`, assigneeId: B.id, priority: 1 } })
  }
  await api('POST', '/tasks', { token: A.token, body: { projectId: project.id, title: '逾期任务', assigneeId: B.id, priority: 3, dueTime: '2020-01-01T08:00:00' } })
  await pageA.reload()
  await t.expectVisible('12 个任务时出现分页', pageA.locator('.el-pagination__total'))
  t.check('分页总数为 12', (await pageA.locator('.el-pagination__total').innerText()).includes('12'))
  t.check('第一页 10 行', (await pageA.locator('.el-table__row').count()) === 10)
  t.check('过期未完成的任务显示"已超期"', (await row(pageA, '逾期任务').getByText('已超期').count()) === 1)
  await pageA.locator('.el-pager li', { hasText: '2' }).click()
  const secondPage = await pageA
    .waitForFunction(() => document.querySelectorAll('.el-table__row').length === 2, null, { timeout: 6000 })
    .then(() => true, () => false)
  t.check('第二页只剩 2 行', secondPage)

  await pageB.goto(WEB + '/my-tasks')
  await t.expectVisible('B 的"我的任务"页出现任务', pageB.locator('.el-table__row').first())
  t.check('未完成在前、按截止时间升序：第一行是逾期任务', (await pageB.locator('.el-table__row').first().innerText()).includes('逾期任务'))
  t.check('我的任务行带所属项目与团队名', (await pageB.locator('.el-table__row').first().innerText()).includes(project.projectName) && (await pageB.locator('.el-table__row').first().innerText()).includes(team.teamName))
  await pageB.locator('.el-table__row').first().getByRole('button', { name: '开始' }).click()
  await t.expectVisible('在"我的任务"里直接开始任务', pageB.locator('.el-table__row').first().getByText('进行中'))
  await pageB.locator('.el-radio-button', { hasText: '已完成' }).click()
  await t.expectVisible('我的任务按"已完成"筛选', row(pageB, 'UI任务已改'))
  await pageB.screenshot({ path: SHOTS + '/p3-03-my-tasks.png' })

  // ---------- 无权访问 ----------
  const other = (await api('POST', '/teams', { token: A.token, body: { teamName: '别组' + suffix } })).data
  const otherProject = (await api('POST', '/projects', { token: A.token, body: { teamId: other.id, projectName: '别组项目' } })).data
  await pageC.goto(`${WEB}/projects/${otherProject.id}/tasks`)
  await t.expectVisible('非成员访问项目任务页显示不可用提示', pageC.getByText('你不是该团队成员', { exact: false }))
  await api('PUT', `/projects/${project.id}/archive`, { token: A.token })
  await pageC.goto(url)
  await t.expectVisible('项目归档后任务页显示不可用提示', pageC.getByText('已归档', { exact: false }))

  const errors = [...pageA.errors, ...pageB.errors, ...pageC.errors]
  t.check('无未处理异常和未解析组件警告', errors.length === 0, errors.join(' | '))
} catch (error) {
  t.check('脚本异常中断', false, String(error).split('\n').slice(0, 3).join(' / '))
  await pageA.screenshot({ path: SHOTS + '/p3-99-failure-A.png' }).catch(() => undefined)
} finally {
  await browser.close()
  t.finish()
}
