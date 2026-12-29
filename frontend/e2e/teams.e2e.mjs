import { fileURLToPath } from 'node:url'
import { chromium } from 'playwright-core'

const BASE = process.env.RTC_WEB ?? 'http://localhost:5173'
const OUT = fileURLToPath(new URL('./.screenshots', import.meta.url))
const results = []
const check = (name, ok, detail = '') => {
  results.push(ok)
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  -> ' + detail : ''}`)
}

const browser = await chromium.launch({
  executablePath: process.env.RTC_BROWSER ?? 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
  headless: true,
})
const newPage = async () => {
  const ctx = await browser.newContext({ viewport: { width: 1280, height: 860 } })
  const page = await ctx.newPage()
  page.errors = []
  page.on('pageerror', (e) => page.errors.push(e.message))
  page.on('console', (m) => m.type() === 'warning' && m.text().includes('Failed to resolve') && page.errors.push(m.text()))
  return page
}
const sfx = String(Date.now()).slice(-7)

async function register(page, tag) {
  const username = tag + sfx
  await page.goto(BASE + '/register')
  await page.getByPlaceholder('登录用的用户名').fill(username)
  await page.getByPlaceholder('显示给团队成员的名字').fill(tag.toUpperCase() + sfx)
  await page.getByPlaceholder('至少 6 位').fill('pass1234')
  await page.getByPlaceholder('再次输入密码').fill('pass1234')
  await page.getByRole('button', { name: '注册并登录' }).click()
  await page.waitForURL((u) => u.pathname === '/teams')
  return tag.toUpperCase() + sfx
}
const toast = async (page) => {
  const el = page.locator('.el-message').last()
  await el.waitFor({ timeout: 5000 })
  return (await el.innerText()).trim()
}
const row = (page, text) => page.locator('.el-table__row', { hasText: text })

const A = await newPage()
const B = await newPage()
try {
  // ---------- A：创建团队 ----------
  const nickA = await register(A, 'owner')
  await A.getByText('你还没有加入任何团队').waitFor({ timeout: 5000 }).then(() => check('新用户的团队页显示空状态', true), () => check('新用户的团队页显示空状态', false))
  await A.getByRole('button', { name: '创建团队' }).click()
  await A.getByPlaceholder('团队名称').fill('档案组' + sfx)
  await A.locator('.el-dialog').getByRole('button', { name: '创建' }).click()
  await A.waitForURL((u) => /^\/teams\/\d+\/projects$/.test(u.pathname))
  await A.getByText('团队还没有进行中的项目').waitFor()
  check('创建团队后直接进入项目页并提示下一步', true)
  check('所有者可从空项目页直接创建项目', await A.getByRole('button', { name: '创建项目' }).isVisible())
  await A.goto(BASE + '/teams/' + (await A.evaluate(() => location.pathname.split('/')[2])))
  await A.locator('.invite__code').waitFor()
  const code = (await A.locator('.invite__code').innerText()).trim()
  check('进入成员设置后显示 6 位邀请码', /^\d{6}$/.test(code), code)
  await A.locator('.el-table__row').first().waitFor()
  check('成员表只有我，职务为所有者并带"我"标记', (await A.locator('.el-table__row').count()) === 1 && (await row(A, nickA).innerText()).includes('所有者') && (await row(A, nickA).innerText()).includes('我'))
  await A.screenshot({ path: OUT + '/p2-01-detail-owner.png' })

  // 刷新页面：邀请码（G1）与成员仍在
  await A.reload()
  await A.locator('.invite__code').waitFor()
  check('刷新后邀请码仍显示（来自 /teams/my）', (await A.locator('.invite__code').innerText()).trim() === code)
  await A.locator('.el-table__row').first().waitFor()
  check('刷新后成员列表恢复', (await A.locator('.el-table__row').count()) === 1)

  // 重命名
  await A.getByRole('button', { name: '重命名' }).click()
  const input = A.locator('.el-message-box input')
  await input.fill('')
  await input.fill('改名团队' + sfx)
  await A.locator('.el-message-box').getByRole('button', { name: '保存' }).click()
  await A.locator('.team-header__title h2', { hasText: '改名团队' }).waitFor()
  check('重命名后页头标题更新', true)

  // ---------- A：项目 ----------
  await A.locator('.team-header__tabs').getByText('项目').click()
  await A.getByRole('button', { name: '创建项目' }).click()
  await A.getByPlaceholder('项目名称').fill('项目一' + sfx)
  await A.getByPlaceholder('项目描述（可选）').fill('第一个项目')
  await A.locator('.el-dialog').getByRole('button', { name: '创建' }).click()
  await A.locator('.project h3', { hasText: '项目一' }).waitFor()
  check('创建项目后出现卡片，进度 0/0', (await A.locator('.project').first().innerText()).includes('0/0'))
  await A.getByRole('button', { name: '编辑' }).click()
  await A.getByPlaceholder('项目名称').fill('项目一改' + sfx)
  await A.locator('.el-dialog').getByRole('button', { name: '保存' }).click()
  await A.locator('.project h3', { hasText: '项目一改' }).waitFor()
  check('编辑项目后卡片名称更新', true)
  await A.screenshot({ path: OUT + '/p2-02-projects-owner.png' })

  // ---------- B：加入团队 ----------
  const nickB = await register(B, 'member')
  await B.getByRole('button', { name: '凭邀请码加入' }).click()
  await B.getByPlaceholder('6 位数字邀请码').fill('000000')
  await B.locator('.el-dialog').getByRole('button', { name: '加入' }).click()
  await B.locator('.el-message', { hasText: '邀请码不存在' }).waitFor({ timeout: 5000 }).then(() => check('错误邀请码提示后端文案', true), () => check('错误邀请码提示后端文案', false))
  await B.getByPlaceholder('6 位数字邀请码').fill(code)
  await B.locator('.el-dialog').getByRole('button', { name: '加入' }).click()
  await B.waitForURL((u) => /^\/teams\/\d+\/projects$/.test(u.pathname))
  await B.locator('.project h3').first().waitFor()
  check('B 加入团队后直接进入项目页', new URL(B.url()).pathname.endsWith('/projects'))
  await B.goto(BASE + '/teams/' + (await A.evaluate(() => location.pathname.split('/')[2])))
  await B.locator('.el-table__row').first().waitFor()
  check('B 凭码加入后进入团队详情', (await B.locator('.el-table__row').count()) === 2)
  check('MEMBER 看不到邀请码、重命名和操作列', (await B.locator('.invite').count()) === 0 && (await B.getByRole('button', { name: '重命名' }).count()) === 0 && (await B.getByText('转让所有权').count()) === 0)
  check('MEMBER 看到权限说明', await B.getByText('只有团队所有者可以操作').isVisible())
  await B.locator('.team-header__tabs').getByText('项目').click()
  await B.locator('.project h3').first().waitFor()
  check('MEMBER 能看到项目但没有创建/编辑/归档按钮', (await B.getByRole('button', { name: '创建项目' }).count()) === 0 && (await B.getByRole('button', { name: '编辑' }).count()) === 0 && (await B.getByRole('button', { name: '归档' }).count()) === 0)
  await B.screenshot({ path: OUT + '/p2-03-projects-member.png' })
  await B.goto(BASE + '/teams/' + (await A.evaluate(() => location.pathname.split('/')[2])))
  await B.locator('.el-table__row').first().waitFor()

  // ---------- A：成员管理与实时在线 ----------
  await A.goto(BASE + '/teams/' + (await A.evaluate(() => location.pathname.split('/')[2])))
  await A.locator('.el-table__row').nth(1).waitFor()
  await A.waitForFunction((n) => [...document.querySelectorAll('.el-table__row')].some((r) => r.textContent.includes(n) && r.textContent.includes('在线')), nickB, { timeout: 8000 })
  check('A 看到 B 在线（成员接口的 online 字段）', true)
  check('成员按职务排序：所有者在前', (await A.locator('.el-table__row').first().innerText()).includes(nickA))
  await A.screenshot({ path: OUT + '/p2-04-members-owner.png' })

  // B 关闭页面 -> A 实时看到离线（ONLINE_STATUS 的 teamId 起作用）
  const teamPath = new URL(A.url()).pathname
  await B.context().close()
  await A.waitForFunction((n) => [...document.querySelectorAll('.el-table__row')].some((r) => r.textContent.includes(n) && r.textContent.includes('离线')), nickB, { timeout: 8000 })
  check('B 断开后 A 不刷新即看到离线（WebSocket 实时更新）', true)

  // 调整职务
  await row(A, nickB).locator('.el-select').click()
  await A.getByRole('option', { name: '管理员' }).click()
  await row(A, nickB).locator('.level-tag, .el-tag', { hasText: '管理员' }).or(row(A, nickB).locator('.el-select__selected-item', { hasText: '管理员' })).first().waitFor({ timeout: 5000 })
  check('把 B 设为管理员后下拉显示管理员', true)

  // 归档项目
  await A.locator('.team-header__tabs').getByText('项目').click()
  await A.getByRole('button', { name: '归档' }).click()
  await A.locator('.el-message-box').getByRole('button', { name: '归档' }).click()
  await A.getByText('团队还没有进行中的项目').waitFor()
  check('归档项目后列表为空', true)

  // 转让所有权
  await A.goto(BASE + teamPath)
  await A.locator('.el-table__row').nth(1).waitFor()
  await row(A, nickB).getByRole('button', { name: '转让所有权' }).click()
  await A.locator('.el-message-box').getByRole('button', { name: '转让' }).click()
  await A.locator('.invite').waitFor({ state: 'detached', timeout: 8000 })
  check('转让后 A 不再是所有者：邀请码面板消失', (await A.locator('.invite').count()) === 0)
  check('转让后成员表中 B 为所有者、A 为管理员', (await row(A, nickB).innerText()).includes('所有者') && (await row(A, nickA).innerText()).includes('管理员'))
  await A.screenshot({ path: OUT + '/p2-05-after-transfer.png' })

  // B 重新登录后是所有者，并移除 A
  const B2 = await newPage()
  await B2.goto(BASE + '/login')
  await B2.getByPlaceholder('用户名').fill('member' + sfx)
  await B2.getByPlaceholder('密码').fill('pass1234')
  await B2.getByRole('button', { name: '登录' }).click()
  await B2.waitForURL((u) => u.pathname === '/teams')
  await B2.goto(BASE + teamPath)
  await B2.locator('.invite__code').waitFor()
  check('B 现在是所有者，能看到邀请码', true)
  await row(B2, nickA).getByRole('button', { name: '移除' }).click()
  await B2.locator('.el-message-box').getByRole('button', { name: '移除' }).click()
  await B2.waitForFunction((n) => ![...document.querySelectorAll('.el-table__row')].some((r) => r.textContent.includes(n)), nickA, { timeout: 8000 })
  check('B 移除 A 后成员表只剩 B', (await B2.locator('.el-table__row').count()) === 1)

  // A 被移除后
  await A.goto(BASE + teamPath)
  await A.getByText('你不是该团队的成员').waitFor()
  check('被移除的 A 访问团队页显示"不是成员"', true)
  await A.goto(BASE + '/teams')
  await A.getByText('你还没有加入任何团队').waitFor()
  check('被移除的 A 团队列表为空', true)

  const errs = [...A.errors, ...B.errors, ...B2.errors]
  check('页面无未处理异常和未解析组件/指令警告', errs.length === 0, errs.join(' | '))
} catch (error) {
  check('脚本异常中断', false, String(error).split('\n').slice(0, 3).join(' / '))
  await A.screenshot({ path: OUT + '/p2-99-failure-A.png' }).catch(() => undefined)
} finally {
  await browser.close()
  const failed = results.filter((r) => !r).length
  console.log(`--- ${results.length - failed}/${results.length} passed`)
  process.exitCode = failed ? 1 : 0
}
