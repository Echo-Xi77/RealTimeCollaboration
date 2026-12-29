// 契约核对：对真实后端跑一遍主要接口与 WebSocket，验证字段与 docs/BACKEND_AUDIT.md、src/types 一致。
// 用法：先启动后端与 `npm run dev`，再执行 `npm run check:api`（可用 RTC_API / RTC_WS 覆盖地址）。
// 会在数据库里创建带随机后缀的用户、团队、项目和任务。
const web = process.env.RTC_WEB
const BASE = process.env.RTC_API ?? new URL('/api', web ?? 'http://localhost:5173').href
const WS = process.env.RTC_WS ?? new URL('/api/ws', web ?? 'http://localhost:8080').href.replace(/^http/, 'ws')
let pass = 0
let fail = 0
const ok = (name, cond, detail = '') => {
  cond ? pass++ : fail++
  console.log(`${cond ? 'PASS' : 'FAIL'}  ${name}${detail !== '' ? '  -> ' + detail : ''}`)
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

async function call(method, path, { token, body, query } = {}) {
  const url = BASE + path + (query ? '?' + new URLSearchParams(query) : '')
  const res = await fetch(url, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  })
  const json = await res.json().catch(() => null)
  return { status: res.status, body: json, data: json?.data }
}

function openWs(token) {
  const messages = []
  const ws = new WebSocket(`${WS}?token=${encodeURIComponent(token)}`)
  const opened = new Promise((resolve, reject) => {
    ws.onopen = () => resolve()
    ws.onerror = () => reject(new Error('ws error'))
  })
  ws.onmessage = (e) => messages.push(JSON.parse(e.data))
  return { ws, messages, opened }
}

const sfx = String(Date.now()).slice(-7)
async function newUser(tag) {
  const username = `${tag}${sfx}`
  const r = await call('POST', '/auth/register', { body: { username, password: 'pass1234', nickname: `${tag.toUpperCase()}${sfx}` } })
  const l = await call('POST', '/auth/login', { body: { username, password: 'pass1234' } })
  return { username, id: l.data.userId, token: l.data.token, regStatus: r.status }
}

const a = await newUser('owner')
const b = await newUser('member')
ok('注册+登录', a.token && b.token, `${a.id}/${b.id}`)

// 团队与邀请码（G1）
const team = (await call('POST', '/teams', { token: a.token, body: { teamName: 'E2E团队' + sfx } })).data
ok('创建团队返回邀请码', /^\d{6}$/.test(team.inviteCode), team.inviteCode)
const myA = (await call('GET', '/teams/my', { token: a.token })).data
ok('OWNER 的 /teams/my 含邀请码（G1）', myA.find((t) => t.id === team.id)?.inviteCode === team.inviteCode)
const join = await call('POST', '/teams/join', { token: b.token, body: { inviteCode: team.inviteCode } })
ok('凭码加入', join.status === 200 && join.data.level === 'MEMBER')
const myB = (await call('GET', '/teams/my', { token: b.token })).data
ok('MEMBER 的 /teams/my 邀请码为 null', myB.find((t) => t.id === team.id)?.inviteCode === null)

// WebSocket（G10）
const wsA = openWs(a.token)
await wsA.opened
const wsB = openWs(b.token)
await wsB.opened
await sleep(500)
const online = wsA.messages.find((m) => m.type === 'ONLINE_STATUS' && m.data.userId === b.id)
ok('ONLINE_STATUS 带 teamId', online?.data.teamId === team.id && online.data.online === true, JSON.stringify(online))

// 项目与任务
const project = (await call('POST', '/projects', { token: a.token, body: { teamId: team.id, projectName: 'P' + sfx, description: 'd' } })).data
const due = '2027-01-01T10:30:00'
const task = (await call('POST', '/tasks', { token: a.token, body: { projectId: project.id, title: 'T1', assigneeId: b.id, priority: 2, dueTime: due } })).data
ok('TaskVO 字段与时间格式', task.status === 'TODO' && task.dueTime === due && task.doneTime === null && task.description === null, JSON.stringify(task))
await sleep(500)
const assigned = wsB.messages.find((m) => m.type === 'TASK_ASSIGNED')
ok('B 收到 TASK_ASSIGNED', assigned?.data.taskId === task.id && assigned.data.dueTime === due, JSON.stringify(assigned))

// 通知与未读数（G2）
const unread = await call('GET', '/notifications/unread-count', { token: b.token })
ok('unread-count 为数字且 ≥1（G2）', typeof unread.data === 'number' && unread.data >= 1, String(unread.data))
const list = (await call('GET', '/notifications', { token: b.token, query: { unread: 'true', pageSize: '5' } })).data
ok('通知列表结构', list.total >= 1 && list.records[0].isRead === 0 && list.records[0].type === 'TASK_ASSIGNED', JSON.stringify(list.records[0]))
await call('PUT', '/notifications/read-all', { token: b.token })
ok('read-all 后未读为 0', (await call('GET', '/notifications/unread-count', { token: b.token })).data === 0)

// 后端新增：单个项目、我的任务（跨项目）
const projGet = await call('GET', `/projects/${project.id}`, { token: b.token })
ok('GET /projects/{id} 成员可查，含 teamId 与统计', projGet.data?.id === project.id && projGet.data.teamId === team.id && projGet.data.total === 1, JSON.stringify(projGet.data))
const projStranger = await call('GET', `/projects/${project.id}`, { token: (await newUser('outsider')).token })
ok('GET /projects/{id} 非成员 403', projStranger.status === 403, projStranger.body.msg)
const projMissing = await call('GET', '/projects/99999999', { token: a.token })
ok('GET /projects/{id} 不存在 404', projMissing.status === 404, projMissing.body.msg)
const mine = (await call('GET', '/tasks/mine', { token: b.token, query: { pageSize: '5' } })).data
const mineTask = mine.records.find((t) => t.id === task.id)
ok('GET /tasks/mine 返回指派给我的任务并带项目与团队名', mineTask?.projectName === project.projectName && mineTask.teamId === team.id && mineTask.teamName === team.teamName, JSON.stringify(mineTask))
ok('GET /tasks/mine 创建者看不到指派给别人的任务', !(await call('GET', '/tasks/mine', { token: a.token })).data.records.some((t) => t.id === task.id))
const mineBadStatus = await call('GET', '/tasks/mine', { token: b.token, query: { status: 'NOPE' } })
ok('GET /tasks/mine 非法状态 400', mineBadStatus.status === 400, mineBadStatus.body.msg)
const mineDone = (await call('GET', '/tasks/mine', { token: b.token, query: { status: 'DONE' } })).data
ok('GET /tasks/mine 状态筛选', mineDone.records.every((t) => t.status === 'DONE'))

// 状态机
const bad = await call('PUT', `/tasks/${task.id}/status`, { token: b.token, body: { status: 'DONE' } })
ok('TODO→DONE 返回 HTTP 400', bad.status === 400 && bad.body.code === 400, bad.body.msg)
const doing = await call('PUT', `/tasks/${task.id}/status`, { token: b.token, body: { status: 'DOING' } })
ok('TODO→DOING 成功', doing.data?.status === 'DOING')
await sleep(400)
const changed = wsA.messages.find((m) => m.type === 'TASK_STATUS_CHANGED')
ok('创建者 A 收到 TASK_STATUS_CHANGED', changed?.data.taskId === task.id && changed.data.status === 'DOING', JSON.stringify(changed))

// 专注（G10）
const focus = (await call('POST', '/focus/start', { token: b.token, body: { taskId: task.id, planMinutes: 2 } })).data
ok('FocusVO 字段', focus.planMinutes === 2 && focus.remainMinutes === 2 && focus.endTime === null && focus.isCompleted === null, JSON.stringify(focus))
await sleep(500)
const started = wsA.messages.find((m) => m.type === 'FOCUS_STARTED')
ok('FOCUS_STARTED 带 focusId/teamId/startTime', started?.data.focusId === focus.id && started.data.teamId === team.id && started.data.startTime === focus.startTime, JSON.stringify(started))
const onlineList = (await call('GET', '/stats/online', { token: a.token, query: { teamId: String(team.id) } })).data
const me = onlineList.find((m) => m.userId === b.id)
ok('stats/online 返回专注中的成员', me?.taskTitle === 'T1' && me.remainMinutes === 2, JSON.stringify(me))
const dupe = await call('POST', '/focus/start', { token: b.token, body: { taskId: task.id, planMinutes: 2 } })
ok('重复开始专注 400', dupe.status === 400, dupe.body.msg)
const fin = (await call('POST', '/focus/finish', { token: b.token, body: { focusId: focus.id, isCompleted: 0 } })).data
ok('结束专注', fin.isCompleted === 0 && typeof fin.durationSec === 'number')
await sleep(500)
const ended = wsA.messages.find((m) => m.type === 'FOCUS_ENDED')
ok('FOCUS_ENDED 带 focusId/teamId/isCompleted', ended?.data.focusId === focus.id && ended.data.teamId === team.id && ended.data.isCompleted === 0, JSON.stringify(ended))
const my = (await call('GET', '/focus/my', { token: b.token })).data
ok('/focus/my 结构', my.ongoing === null && typeof my.todayTotalSec === 'number')

// 心跳
wsB.ws.send(JSON.stringify({ type: 'PING' }))
await sleep(300)
ok('PING→PONG', wsB.messages.some((m) => m.type === 'PONG'))

// 统计
const stats = (await call('GET', '/stats/team', { token: a.token, query: { teamId: String(team.id) } })).data
ok('stats/team 结构', stats.completionTrend.length === 7 && /^\d{4}-\d{2}-\d{2}$/.test(stats.completionTrend[0].date) && typeof stats.completionRate === 'number', JSON.stringify(stats).slice(0, 200))
const lb = (await call('GET', '/stats/leaderboard', { token: a.token, query: { projectId: String(project.id) } })).data
ok('leaderboard 结构', Array.isArray(lb))

// 校验与错误文案（审计 §9.1-2 未实测项）
const v1 = await call('POST', '/tasks', { token: a.token, body: { projectId: project.id, title: '', assigneeId: b.id, priority: 2 } })
console.log('INFO  空标题校验 msg =', JSON.stringify(v1.body.msg), 'HTTP', v1.status)
const v2 = await call('GET', '/projects', { token: a.token })
console.log('INFO  缺少 teamId msg =', JSON.stringify(v2.body.msg), 'HTTP', v2.status)
const v3 = await call('GET', '/tasks', { token: a.token, query: { projectId: String(project.id), pageSize: '1000' } })
console.log('INFO  pageSize=1000 msg =', JSON.stringify(v3.body.msg), 'HTTP', v3.status)
const v4 = await call('POST', '/auth/register', { body: { username: 'x'.repeat(60), password: 'pass1234', nickname: 'n' } })
console.log('INFO  用户名过长 msg =', JSON.stringify(v4.body.msg), 'HTTP', v4.status)
ok('校验失败均为 HTTP 400', [v1, v2, v3, v4].every((r) => r.status === 400))

// 权限
const forbidden = await call('GET', '/users', { token: a.token, query: { pageNum: '1', pageSize: '5' } })
ok('普通用户访问 /users 为 403', forbidden.status === 403 && forbidden.body.code === 403, forbidden.body.msg)
const noMember = await call('GET', `/teams/${team.id}/members`, { token: (await newUser('stranger')).token })
ok('非成员查成员列表 403', noMember.status === 403, noMember.body.msg)

// 管理员接口
const admin = (await call('POST', '/auth/login', { body: {
  username: process.env.RTC_ADMIN_USER ?? 'admin',
  password: process.env.RTC_ADMIN_PASSWORD ?? '123456',
} })).data
const info = (await call('GET', '/auth/info', { token: admin.token })).data
ok('admin 18 个权限码', info.permCodes.length === 18 && info.avatar === null, String(info.permCodes.length))
const users = (await call('GET', '/users', { token: admin.token, query: { pageNum: '1', pageSize: '3', keyword: 'owner' + sfx } })).data
ok('用户分页结构', users.total >= 1 && users.records[0].roles.includes('USER') && typeof users.records[0].createTime === 'string')
const roles = (await call('GET', '/roles', { token: admin.token })).data
ok('角色列表含 USER 且无权限码', roles.find((r) => r.roleCode === 'USER')?.permCodes.length === 0)
await sleep(1500)
const logs = (await call('GET', '/logs', { token: admin.token, query: { pageNum: '1', pageSize: '5', userId: String(a.id) } })).data
ok('操作日志（Kafka 消费）可查询', logs.total >= 1 && logs.records[0].ip === null, `total=${logs.total} action=${logs.records[0]?.action}`)

wsA.ws.close()
wsB.ws.close()
console.log(`--- ${pass} passed, ${fail} failed`)
process.exitCode = fail ? 1 : 0
