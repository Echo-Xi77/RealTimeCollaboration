import { mkdir } from 'node:fs/promises'
import { WEB, SHOTS, suffix, api, launch, makeUser, reporter } from './lib.mjs'

const result = reporter()
const user = await makeUser('touch')
const team = (await api('POST', '/teams', {
  token: user.token, body: { teamName: '设计与开发 ' + suffix },
})).data
const project = (await api('POST', '/projects', {
  token: user.token, body: { teamId: team.id, projectName: '移动端上线' },
})).data
const browser = await launch()
const errors = []
try {
  await mkdir(SHOTS, { recursive: true })
  const page = await browser.newPage({
    viewport: { width: 375, height: 812 }, hasTouch: true, isMobile: true, reducedMotion: 'reduce',
  })
  page.setDefaultTimeout(10000)
  page.on('pageerror', error => errors.push(error.message))
  await page.addInitScript(token => localStorage.setItem('rtc.token', token), user.token)
  const nav = page.getByRole('navigation', { name: '工作台' })
  const button = name => page.getByRole('button', { name, exact: true })
  const card = page.locator('.rtc-records .el-table__row').first()
  const fits = () => page.evaluate(() => [document.documentElement,
    ...document.querySelectorAll('.shell__content,.el-dialog,.rtc-records .el-scrollbar__wrap,.mobile-nav'),
  ].every(el => el.scrollWidth <= el.clientWidth + 1))
  await page.goto(WEB + '/teams')
  await button('查看项目').tap()
  await button('查看任务').tap()
  await button('创建第一个任务').tap()
  await page.getByPlaceholder('任务标题').fill('检查移动端交互与服务器部署配置')
  await page.locator('input[type=datetime-local]').fill('2032-10-05T16:30')
  result.check('手机任务表单适配视口', await fits())
  await button('创建').tap()
  await card.waitFor()
  result.check('手机端保存截止时间', (await card.innerText()).includes('16:30'))
  for (const [width, height] of [[320, 740], [375, 812], [430, 932], [768, 1024], [844, 390]]) {
    await page.setViewportSize({ width, height })
    await page.evaluate(() => new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve))))
    result.check(width + 'px 任务卡片和底栏完整可见', await fits() && await nav.isVisible())
    if (width === 375) {
      await page.locator('.el-notification').first().waitFor({ state: 'hidden' })
      await page.screenshot({ path: SHOTS + '/mobile-project.png' })
    }
  }
  await page.setViewportSize({ width: 375, height: 812 })
  await nav.getByText('任务', { exact: true }).tap()
  await page.waitForURL('**/my-tasks')
  await card.getByRole('button', { name: '开始' }).tap()
  await card.getByRole('button', { name: '完成' }).tap()
  await page.locator('.el-message-box').getByRole('button', { name: '完成' }).tap()
  await result.expectVisible('手机端完成任务', card.getByText('已完成'))
  for (const [label, path] of [['专注', 'focus'], ['通知', 'notifications'], ['统计', 'stats'], ['团队', 'teams']]) {
    await nav.getByText(label, { exact: true }).tap()
    await page.waitForURL('**/' + path)
    result.check('底部导航进入' + label, await nav.locator('.selected').innerText().then(text => text.includes(label)))
  }
  await button('成员与设置').tap()
  await card.waitFor()
  result.check('成员卡片无横向溢出', await fits())
  await page.locator('.el-notification,.el-message').first().waitFor({ state: 'hidden' })
  await page.screenshot({ path: SHOTS + '/mobile-members.png' })
  result.check('触屏流程无脚本错误', !errors.length, errors.join(' | '))
} catch (error) {
  result.check('触屏流程', false, String(error))
} finally {
  await browser.close()
  result.finish()
}
