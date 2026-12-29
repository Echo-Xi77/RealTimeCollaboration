// 设计评审用截图：造一份有代表性的数据，把主要页面按桌面和手机两种宽度截图。
// 用法：SHOT_TAG=before node e2e/capture.mjs  →  e2e/.screenshots/<tag>/*.png
import { mkdirSync } from 'node:fs'
import { SHOTS, WEB, api, launch, makeUser, openPage, suffix } from './lib.mjs'

const tag = process.env.SHOT_TAG ?? 'current'
const dir = `${SHOTS}/${tag}`
mkdirSync(dir, { recursive: true })

const A = await makeUser('lead')
const B = await makeUser('dev')
const C = await makeUser('design')
const team = (await api('POST', '/teams', { token: A.token, body: { teamName: '晨光产品组' } })).data
for (const user of [B, C]) await api('POST', '/teams/join', { token: user.token, body: { inviteCode: team.inviteCode } })
const p1 = (await api('POST', '/projects', { token: A.token, body: { teamId: team.id, projectName: '官网改版', description: '首页、定价页和下载页的视觉与结构调整，十二月底上线。' } })).data
const p2 = (await api('POST', '/projects', { token: A.token, body: { teamId: team.id, projectName: '移动端适配', description: '核心流程在 390 宽度下可用。' } })).data

const mk = async (projectId, title, assignee, priority, dueTime, description) =>
  (await api('POST', '/tasks', { token: A.token, body: { projectId, title, assigneeId: assignee.id, priority, dueTime, description } })).data
const t1 = await mk(p1.id, '确定首页首屏的信息层级', B, 3, '2026-12-30T18:00:00', '先写文案再出图，避免来回返工。')
const t2 = await mk(p1.id, '整理定价页的对比表', C, 2, '2026-12-22T12:00:00')
const t3 = await mk(p1.id, '补齐下载页的系统要求说明', B, 1, null)
const t4 = await mk(p1.id, '修复导航在窄屏下的溢出', B, 3, '2026-12-01T09:00:00', '已超期，需要优先处理。')
const t5 = await mk(p1.id, '确认品牌色在深色背景上的对比度', A, 2, '2026-12-25T10:00:00')
await mk(p2.id, '登录页适配 390 宽度', B, 2, '2026-12-28T10:00:00')
await mk(p2.id, '任务列表改为卡片布局', C, 2, null)
await api('PUT', `/tasks/${t2.id}/status`, { token: C.token, body: { status: 'DOING' } })
await api('PUT', `/tasks/${t3.id}/status`, { token: B.token, body: { status: 'DOING' } })
await api('PUT', `/tasks/${t3.id}/status`, { token: B.token, body: { status: 'DONE' } })
await api('PUT', `/tasks/${t1.id}/status`, { token: B.token, body: { status: 'DOING' } })
await api('POST', '/focus/start', { token: B.token, body: { taskId: t1.id, planMinutes: 25 } })
await api('POST', '/focus/start', { token: A.token, body: { taskId: t5.id, planMinutes: 40 } })
const admin = (await api('POST', '/auth/login', { body: { username: 'admin', password: '123456' } })).data

const browser = await launch()
const shot = async (page, name, wait) => {
  await page.waitForLoadState('networkidle').catch(() => undefined)
  if (wait) await wait(page).catch(() => undefined)
  await page.waitForTimeout(1200)
  await page.screenshot({ path: `${dir}/${name}.png`, fullPage: false })
}
const sizes = { d: { width: 1280, height: 860 }, m: { width: 390, height: 844 } }

for (const [key, viewport] of Object.entries(sizes)) {
  const anon = await openPage(browser, { token: '' }, viewport)
  await anon.evaluate(() => localStorage.clear()).catch(() => undefined)
  for (const [name, path] of [['landing', '/'], ['login', '/login'], ['register', '/register']]) {
    await anon.goto(WEB + path)
    await shot(anon, `${key}-${name}`)
  }
  await anon.context().close()

  const page = await openPage(browser, A, viewport)
  const pages = [
    ['teams', '/teams'],
    ['team-detail', `/teams/${team.id}`],
    ['projects', `/teams/${team.id}/projects`],
    ['tasks', `/projects/${p1.id}/tasks`],
    ['my-tasks', '/my-tasks'],
    ['notifications', '/notifications'],
    ['focus', '/focus'],
    ['stats', '/stats'],
  ]
  for (const [name, path] of pages) {
    await page.goto(WEB + path)
    await shot(page, `${key}-${name}`)
  }
  if (key === 'd') {
    await page.goto(WEB + `/projects/${p1.id}/tasks`)
    await page.getByRole('button', { name: '新建任务' }).click()
    await shot(page, 'd-task-dialog')
  }
  await page.context().close()

  const adminPage = await openPage(browser, admin, viewport)
  for (const [name, path] of [['admin-users', '/admin/users'], ['admin-roles', '/admin/roles'], ['admin-logs', '/admin/logs']]) {
    await adminPage.goto(WEB + path)
    await shot(adminPage, `${key}-${name}`)
  }
  await adminPage.context().close()
}
await browser.close()
console.log('screenshots saved to', dir, 'suffix', suffix)
