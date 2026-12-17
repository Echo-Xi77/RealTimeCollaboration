<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import { ArrowRight } from '@element-plus/icons-vue'
import { RouterLink } from 'vue-router'

const booting = ref(true)
const bootProgress = ref(0)
const localBootAsset = ref<string | null>(null)
let bootTimer: number | undefined

function skipBoot(): void {
  booting.value = false
  if (bootTimer !== undefined) window.clearInterval(bootTimer)
}

onMounted(() => {
  void fetch('/local-assets/boot-background.webp')
    .then((response) => {
      const contentType = response.headers.get('content-type') ?? ''
      if (response.ok && contentType.startsWith('image/')) localBootAsset.value = '/local-assets/boot-background.webp'
    })
    .catch(() => undefined)
  bootTimer = window.setInterval(() => {
    bootProgress.value = Math.min(100, bootProgress.value + 2)
    if (bootProgress.value >= 100) skipBoot()
  }, 70)
})

onUnmounted(() => {
  if (bootTimer !== undefined) window.clearInterval(bootTimer)
})
</script>

<template>
  <main class="landing">
    <Transition name="boot-fade">
      <section v-if="booting" class="boot-screen" :class="{ 'boot-screen--local': localBootAsset }" :style="localBootAsset ? { '--local-boot-image': `url(${localBootAsset})` } : undefined" aria-label="RTC 启动界面">
        <div class="boot-screen__backdrop" aria-hidden="true" />
        <div class="boot-screen__grid" aria-hidden="true" />
        <div class="boot-screen__scan" aria-hidden="true" />
        <div class="boot-screen__header"><span>RTC / ARCHIVE 001</span><span>REALTIME COLLABORATION</span></div>
        <div class="boot-screen__monogram" aria-hidden="true"><span>R</span><span>T</span><span>C</span></div>
        <div class="boot-screen__core" aria-hidden="true">
          <span class="boot-screen__core-ring boot-screen__core-ring--outer" />
          <span class="boot-screen__core-ring boot-screen__core-ring--middle" />
          <span class="boot-screen__core-ring boot-screen__core-ring--inner" />
          <span class="boot-screen__core-cross boot-screen__core-cross--horizontal" />
          <span class="boot-screen__core-cross boot-screen__core-cross--vertical" />
          <span class="boot-screen__core-dot" />
        </div>
        <div class="boot-screen__copy">
          <p class="boot-screen__eyebrow">COMMAND CENTER / INITIALIZING</p>
          <h1>ENTER<br /><em>RTC WORLD</em></h1>
          <p class="boot-screen__status">Synchronizing teams, projects and focus.</p>
        </div>
        <div class="boot-screen__footer"><span>CONNECTION / STABLE</span><span>NODE 00{{ Math.min(9, Math.ceil(bootProgress / 12) || 1) }}</span></div>
        <div class="boot-screen__progress" role="progressbar" :aria-valuenow="bootProgress" aria-valuemin="0" aria-valuemax="100"><span :style="{ width: `${bootProgress}%` }" /></div>
        <div class="boot-screen__meta"><span>CALIBRATING SHARED SPACE</span><span>{{ String(bootProgress).padStart(3, '0') }}%</span></div>
        <button class="boot-screen__skip" type="button" @click="skipBoot">SKIP INTRO <ArrowRight :size="15" /></button>
      </section>
    </Transition>

    <div class="landing__atmosphere" aria-hidden="true"><span class="landing__atmosphere-core" /><span class="landing__atmosphere-ring landing__atmosphere-ring--one" /><span class="landing__atmosphere-ring landing__atmosphere-ring--two" /><span class="landing__atmosphere-beam landing__atmosphere-beam--one" /><span class="landing__atmosphere-beam landing__atmosphere-beam--two" /></div>
    <div class="landing__grain" aria-hidden="true" />

    <header class="landing__nav">
      <RouterLink class="landing__brand" to="/"><span class="landing__brand-mark">RTC</span><span class="landing__brand-copy">REALTIME<br />COLLABORATION</span></RouterLink>
      <div class="landing__nav-status"><i /> SYSTEM ONLINE / 01</div>
      <div class="landing__actions"><RouterLink class="landing__login" to="/login">登录</RouterLink><RouterLink class="landing__signup" to="/register">进入工作台 <ArrowRight :size="14" /></RouterLink></div>
    </header>

    <section class="landing__hero" aria-labelledby="landing-title">
      <div class="landing__hero-copy">
        <p class="landing__eyebrow"><span /> TEAM OPERATING SYSTEM / 01</p>
        <h1 id="landing-title">让团队的每一步<br /><em>都被看见。</em></h1>
        <p class="landing__intro">从建立团队到完成任务，把项目进度、实时提醒和个人专注时间，放进同一个协作指挥台。</p>
        <div class="landing__hero-actions"><RouterLink class="landing__primary" to="/register">创建我的工作台 <ArrowRight :size="16" /></RouterLink><RouterLink class="landing__secondary" to="/login">已有账号，直接进入</RouterLink></div>
        <div class="landing__signals"><span><b>01</b> 团队与项目</span><span><b>02</b> 任务与通知</span><span><b>03</b> 专注与统计</span></div>
      </div>

      <div class="landing__hero-visual" aria-label="RTC 协作指挥中心视觉">
        <div class="landing__hero-visual-label">COORDINATION CORE / 00A</div>
        <div class="landing__hero-visual-core"><span /><span /><span /></div>
        <div class="landing__hero-visual-line landing__hero-visual-line--one" /><div class="landing__hero-visual-line landing__hero-visual-line--two" /><div class="landing__hero-visual-line landing__hero-visual-line--three" />
        <div class="landing__hero-card landing__hero-card--task"><small>MISSION FLOW</small><strong>目标 / 项目 / 任务</strong><i /><span>每一步都有清晰去向</span></div>
        <div class="landing__hero-card landing__hero-card--status"><i /> LIVE / TEAM SIGNAL</div>
        <div class="landing__hero-index">RTC-0001 <span>/</span> OPEN SYSTEM</div>
      </div>
    </section>

    <a class="landing__scroll" href="#product"><span>向下探索协作系统</span><i /></a>

    <section id="product" class="landing__product landing__section">
      <div class="landing__section-heading"><p class="landing__eyebrow"><span /> ONE PLACE FOR THE WHOLE TEAM</p><h2>把分散的工作<br /><em>重新连成一条线。</em></h2></div>
      <div class="landing__feature-grid">
        <article class="landing__feature landing__feature--wide"><span class="landing__feature-number">01</span><h3>团队与项目</h3><p>邀请成员、分配职务、建立项目，让每个人知道自己正在和谁一起完成什么。</p><div class="landing__node-map"><i /><i /><i /><span /><span /></div></article>
        <article class="landing__feature landing__feature--dark"><span class="landing__feature-number">02</span><h3>任务流转</h3><p>从待处理到进行中，再到完成，每一次变化都会同步给相关成员。</p><div class="landing__kanban"><span>待处理</span><span>进行中</span><span>已完成</span></div></article>
        <article class="landing__feature landing__feature--focus"><span class="landing__feature-number">03</span><h3>番茄钟专注</h3><p>用一段可见的专注时间，把个人节奏接入团队进度。</p><div class="landing__timer-ring"><i /><i /><i /></div></article>
        <article class="landing__feature landing__feature--stats"><span class="landing__feature-number">04</span><h3>团队统计</h3><p>用完成率、任务趋势和专注排行，看见团队真实的工作节奏。</p><div class="landing__signal-bars"><i /><i /><i /><i /><i /></div></article>
      </div>
    </section>

    <section id="workflow" class="landing__workflow landing__section"><div><p class="landing__eyebrow"><span /> THE DAILY LOOP</p><h2>把协作变成<br /><em>清楚的下一步。</em></h2></div><ol class="landing__steps"><li><b>01</b><span>建立团队</span><small>邀请伙伴，设置成员职责</small></li><li><b>02</b><span>拆解项目</span><small>把目标变成可执行的任务</small></li><li><b>03</b><span>实时推进</span><small>通知、状态与专注保持同步</small></li><li><b>04</b><span>复盘交付</span><small>用数据确认下一次行动</small></li></ol></section>
    <footer class="landing__footer"><span class="landing__brand-mark">RTC</span><span>TEAM / TASK / FOCUS</span><RouterLink to="/login">进入工作台 <ArrowRight :size="14" /></RouterLink></footer>
  </main>
</template>

<style scoped lang="scss">
.landing { --ink: #eef2f1; --muted: #9ba8a9; --amber: #f0b75a; --coral: #e06d52; --graphite: #10191d; --panel: rgba(18, 29, 34, .78); min-height: 100%; overflow: hidden; color: var(--ink); background: var(--graphite); font-family: var(--rtc-font-sans); position: relative; }
.landing__grain { position: absolute; inset: 0; pointer-events: none; opacity: .1; background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 180 180' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='.8' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)' opacity='.35'/%3E%3C/svg%3E"); z-index: 2; }
.landing__atmosphere { position: absolute; inset: 0 0 auto 38%; height: 900px; overflow: hidden; pointer-events: none; background: radial-gradient(circle at 60% 38%, rgba(72, 132, 135, .2), transparent 25%), linear-gradient(120deg, transparent 20%, rgba(240, 183, 90, .08) 45%, transparent 70%); }
.landing__atmosphere-core { position: absolute; width: 420px; height: 420px; top: 170px; left: 30%; border-radius: 50%; background: radial-gradient(circle, rgba(240,183,90,.8) 0 1%, rgba(240,183,90,.2) 2% 15%, rgba(69,130,135,.12) 38%, transparent 69%); animation: pulse 5s ease-in-out infinite; }
.landing__atmosphere-ring { position: absolute; border: 1px solid rgba(240,183,90,.24); border-radius: 50%; transform: rotate(-24deg); animation: orbit 18s linear infinite; &--one { width: 690px; height: 270px; top: 250px; left: 14%; } &--two { width: 520px; height: 190px; top: 295px; left: 25%; border-color: rgba(152,210,211,.2); animation-direction: reverse; animation-duration: 24s; } }
.landing__atmosphere-beam { position: absolute; width: 1px; height: 760px; top: -90px; background: linear-gradient(180deg, transparent, rgba(240,183,90,.3), transparent); transform: rotate(38deg); &--one { left: 45%; } &--two { left: 75%; opacity: .5; transform: rotate(-48deg); } }
.landing__nav, .landing__hero, .landing__section, .landing__footer, .landing__scroll { position: relative; z-index: 3; }.landing__nav { max-width: 1440px; margin: 0 auto; padding: 28px 5vw; display: flex; align-items: center; gap: 24px; }.landing__brand { display: flex; align-items: center; gap: 12px; color: var(--ink); text-decoration: none; }.landing__brand-mark { font-family: var(--rtc-font-mono); font-size: 25px; font-weight: 800; letter-spacing: .1em; }.landing__brand-copy { color: #839293; font-size: 9px; line-height: 1.18; letter-spacing: .16em; }.landing__nav-status { display: flex; align-items: center; gap: 8px; margin-left: auto; color: #839293; font: 9px var(--rtc-font-mono); letter-spacing: .13em; }.landing__nav-status i { width: 6px; height: 6px; border-radius: 50%; background: #86d27f; box-shadow: 0 0 0 4px rgba(134,210,127,.12); }.landing__actions { display: flex; gap: 18px; align-items: center; margin-left: 22px; font-size: 12px; }.landing__login { color: var(--ink); text-decoration: none; }.landing__signup, .landing__primary { display: inline-flex; align-items: center; gap: 9px; padding: 13px 17px; color: #132025; background: var(--amber); text-decoration: none; font-weight: 800; transition: transform .2s ease, background .2s ease; &:hover { transform: translateY(-2px); background: #ffd17d; } }
.landing__hero { max-width: 1440px; min-height: min(720px, calc(100vh - 90px)); margin: 0 auto; padding: 90px 8vw 100px; display: grid; grid-template-columns: minmax(340px, .9fr) minmax(460px, 1.1fr); align-items: center; gap: 3vw; }.landing__hero-copy { max-width: 590px; }.landing__eyebrow { display: flex; align-items: center; gap: 10px; color: var(--amber); font: 10px var(--rtc-font-mono); letter-spacing: .14em; margin: 0 0 25px; }.landing__eyebrow span { width: 30px; height: 1px; background: currentColor; }.landing h1, .landing h2 { font-family: 'Baskervville', 'STIX Two Text', Georgia, serif; font-weight: 400; letter-spacing: -.045em; line-height: .98; }.landing h1 { margin: 0; font-size: clamp(56px, 7vw, 108px); }.landing h1 em, .landing h2 em { color: var(--amber); font-style: italic; }.landing__intro { max-width: 430px; margin: 30px 0; color: #a8b3b3; font-size: 16px; line-height: 1.85; }.landing__hero-actions { display: flex; flex-wrap: wrap; align-items: center; gap: 18px; }.landing__secondary { color: var(--ink); border-bottom: 1px solid rgba(238,242,241,.6); padding-bottom: 5px; font-size: 12px; text-decoration: none; }.landing__signals { display: flex; flex-wrap: wrap; gap: 20px; margin-top: 32px; color: #7f9091; font: 10px var(--rtc-font-mono); }.landing__signals span { display: inline-flex; align-items: center; gap: 7px; }.landing__signals b { color: var(--amber); font-weight: 400; }
.landing__hero-visual { height: 560px; position: relative; }.landing__hero-visual-label { position: absolute; top: 16px; right: 7%; color: #90a2a2; font: 9px var(--rtc-font-mono); letter-spacing: .14em; }.landing__hero-visual-core { position: absolute; top: 150px; left: 24%; width: 310px; height: 310px; border: 1px solid rgba(240,183,90,.36); border-radius: 50%; box-shadow: 0 0 100px rgba(240,183,90,.12), inset 0 0 70px rgba(66,145,148,.13); animation: float 7s ease-in-out infinite; }.landing__hero-visual-core:before, .landing__hero-visual-core:after { content: ''; position: absolute; inset: 24px; border: 1px solid rgba(151,220,216,.22); border-radius: 50%; }.landing__hero-visual-core:after { inset: 80px; border-color: rgba(240,183,90,.46); }.landing__hero-visual-core span { position: absolute; inset: 50%; width: 7px; height: 7px; margin: -3px; border-radius: 50%; background: var(--amber); box-shadow: 0 0 24px 8px rgba(240,183,90,.4); }.landing__hero-visual-core span:nth-child(2) { transform: translate(-92px, -20px); opacity: .45; }.landing__hero-visual-core span:nth-child(3) { transform: translate(110px, 74px); opacity: .65; }.landing__hero-visual-line { position: absolute; height: 1px; background: linear-gradient(90deg, transparent, rgba(240,183,90,.6), transparent); transform-origin: left; &--one { width: 540px; left: 10%; top: 55%; transform: rotate(-18deg); } &--two { width: 460px; left: 24%; top: 40%; transform: rotate(26deg); } &--three { width: 380px; left: 33%; top: 70%; transform: rotate(-4deg); } }.landing__hero-card { position: absolute; z-index: 2; padding: 14px 16px; border: 1px solid rgba(157,199,198,.27); background: var(--panel); box-shadow: 0 16px 40px rgba(0,0,0,.24); backdrop-filter: blur(10px); }.landing__hero-card--task { left: 0; bottom: 66px; width: 228px; transform: rotate(-3deg); }.landing__hero-card--task small, .landing__hero-card--task span { color: #8fa0a0; font: 9px var(--rtc-font-mono); }.landing__hero-card--task strong { display: block; margin: 9px 0 14px; font: 20px 'Baskervville', Georgia, serif; }.landing__hero-card--task i { display: block; height: 1px; background: linear-gradient(90deg, var(--amber) 68%, rgba(240,183,90,.2) 68%); }.landing__hero-card--task span { display: block; margin-top: 10px; font-family: var(--rtc-font-sans); }.landing__hero-card--status { top: 113px; right: 0; color: #aad8c7; font: 9px var(--rtc-font-mono); letter-spacing: .08em; transform: rotate(3deg); }.landing__hero-card--status i { display: inline-block; width: 7px; height: 7px; margin-right: 8px; border-radius: 50%; background: #87d78b; }.landing__hero-index { position: absolute; right: 8%; bottom: 20px; color: #829293; font: 10px var(--rtc-font-mono); letter-spacing: .08em; }.landing__hero-index span { margin: 0 8px; color: var(--amber); }.landing__scroll { display: flex; align-items: center; gap: 12px; width: fit-content; margin: -15px auto 0; color: #879797; font: 10px var(--rtc-font-mono); letter-spacing: .1em; text-decoration: none; }.landing__scroll i { width: 36px; height: 1px; background: var(--amber); }
.landing__section { max-width: 1200px; margin: 0 auto; padding: 160px 6vw; }.landing__section-heading h2, .landing__workflow h2 { margin: 0; font-size: clamp(46px, 5.6vw, 78px); }.landing__feature-grid { display: grid; grid-template-columns: 1.2fr 1fr; gap: 14px; margin-top: 75px; }.landing__feature { min-height: 255px; position: relative; overflow: hidden; padding: 30px; border: 1px solid rgba(164,191,190,.16); background: rgba(37,55,60,.72); transition: transform .24s ease, border-color .24s ease; &:hover { transform: translateY(-4px); border-color: rgba(240,183,90,.55); } }.landing__feature-number { position: absolute; top: 27px; right: 28px; color: var(--amber); font: 11px var(--rtc-font-mono); }.landing__feature h3 { margin: 48px 0 10px; font: 30px 'Baskervville', Georgia, serif; }.landing__feature p { max-width: 300px; margin: 0; color: #a2b0b0; font-size: 13px; line-height: 1.75; }.landing__feature--wide { min-height: 330px; background: linear-gradient(135deg, rgba(63,91,93,.75), rgba(24,39,43,.88)); }.landing__feature--dark { background: rgba(10,20,25,.9); }.landing__feature--focus { background: linear-gradient(135deg, rgba(116,74,61,.78), rgba(47,35,37,.9)); }.landing__feature--stats { background: linear-gradient(135deg, rgba(59,89,83,.8), rgba(25,46,47,.9)); }.landing__node-map { position: absolute; right: 36px; bottom: 34px; width: 130px; height: 90px; }.landing__node-map i { position: absolute; width: 12px; height: 12px; border: 1px solid var(--amber); border-radius: 50%; background: var(--graphite); &:nth-child(1) { left: 4px; top: 42px; } &:nth-child(2) { left: 59px; top: 5px; background: var(--amber); } &:nth-child(3) { right: 8px; top: 52px; } }.landing__node-map span { position: absolute; width: 62px; height: 1px; left: 13px; top: 42px; background: rgba(240,183,90,.6); transform: rotate(-32deg); &:last-child { left: 67px; top: 34px; transform: rotate(28deg); } }.landing__kanban { position: absolute; left: 30px; right: 30px; bottom: 30px; display: flex; gap: 5px; }.landing__kanban span { flex: 1; padding-top: 8px; border-top: 2px solid var(--coral); color: #8fa0a0; text-align: center; font: 8px var(--rtc-font-mono); }.landing__kanban span:nth-child(2) { border-color: var(--amber); }.landing__kanban span:nth-child(3) { border-color: #85c593; }.landing__timer-ring { position: absolute; right: 35px; bottom: 28px; width: 76px; height: 76px; display: flex; align-items: center; justify-content: center; gap: 5px; border: 1px solid rgba(240,183,90,.52); border-radius: 50%; }.landing__timer-ring i { width: 7px; height: 7px; border-radius: 50%; background: var(--amber); &:nth-child(2) { opacity: .55; } &:nth-child(3) { opacity: .25; } }.landing__signal-bars { position: absolute; right: 32px; bottom: 30px; height: 75px; display: flex; align-items: end; gap: 7px; }.landing__signal-bars i { width: 10px; background: var(--amber); opacity: .65; &:nth-child(1) { height: 30%; } &:nth-child(2) { height: 55%; } &:nth-child(3) { height: 42%; } &:nth-child(4) { height: 78%; } &:nth-child(5) { height: 92%; background: #8bd0c2; } }
.landing__workflow { display: grid; grid-template-columns: .85fr 1.15fr; gap: 10vw; align-items: start; max-width: none; padding-left: max(6vw, calc((100vw - 1200px) / 2)); padding-right: max(6vw, calc((100vw - 1200px) / 2)); background: #17262a; }.landing__steps { list-style: none; padding: 0; margin: 5px 0 0; border-top: 1px solid rgba(163,193,192,.2); }.landing__steps li { display: grid; grid-template-columns: 44px 1fr auto; align-items: baseline; gap: 16px; padding: 20px 0; border-bottom: 1px solid rgba(163,193,192,.2); }.landing__steps b { color: var(--amber); font: 11px var(--rtc-font-mono); }.landing__steps span { font: 24px 'Baskervville', Georgia, serif; }.landing__steps small { color: #8fa0a0; font-size: 11px; }.landing__footer { max-width: 1200px; margin: 0 auto; padding: 28px 6vw 34px; display: flex; align-items: center; gap: 18px; color: #7f9192; font: 9px var(--rtc-font-mono); letter-spacing: .1em; }.landing__footer > a { display: inline-flex; align-items: center; gap: 8px; margin-left: auto; color: var(--ink); text-decoration: none; }
.boot-screen { position: fixed; inset: 0; z-index: 20; overflow: hidden; color: #edf2ef; background: #060c10; isolation: isolate; }
.boot-screen__backdrop { position: absolute; inset: 0; background: radial-gradient(ellipse at 73% 51%, rgba(92,149,148,.29) 0 7%, rgba(35,70,73,.15) 19%, transparent 43%), radial-gradient(ellipse at 23% 80%, rgba(230,135,76,.15), transparent 32%), linear-gradient(120deg, #070d10 0%, #0b171b 48%, #101d20 100%); }
.boot-screen--local .boot-screen__backdrop { background-image: linear-gradient(90deg, rgba(4,10,13,.9) 0%, rgba(4,10,13,.45) 46%, rgba(4,10,13,.58) 100%), var(--local-boot-image); background-position: center; background-size: cover; }
.boot-screen__backdrop::before { content: ''; position: absolute; inset: 35% -10% -12%; background: linear-gradient(170deg, transparent 0 33%, rgba(216,228,216,.1) 34% 35%, transparent 36%), linear-gradient(8deg, transparent 0 43%, rgba(220,230,220,.08) 44% 45%, transparent 46%); clip-path: polygon(0 38%, 12% 25%, 22% 44%, 34% 18%, 46% 40%, 60% 16%, 72% 39%, 83% 23%, 100% 46%, 100% 100%, 0 100%); opacity: .65; }
.boot-screen__backdrop::after { content: ''; position: absolute; top: 18%; right: 8%; width: 43vw; height: 1px; background: linear-gradient(90deg, transparent, rgba(240,183,90,.8), transparent); transform: rotate(-21deg); box-shadow: 0 170px 0 rgba(145,202,199,.26), 0 310px 0 rgba(145,202,199,.16); }
.boot-screen__grid { position: absolute; inset: -20% -10% 0; opacity: .34; background-image: linear-gradient(rgba(149,204,199,.08) 1px, transparent 1px), linear-gradient(90deg, rgba(149,204,199,.08) 1px, transparent 1px); background-size: 76px 76px; transform: perspective(560px) rotateX(62deg) scale(1.35) translateY(28%); transform-origin: center bottom; }
.boot-screen__scan { position: absolute; inset: 0; opacity: .22; background: repeating-linear-gradient(180deg, transparent 0 5px, rgba(240,183,90,.08) 6px 7px); mix-blend-mode: screen; pointer-events: none; }
.boot-screen__header { position: absolute; top: 30px; left: 5vw; right: 5vw; display: flex; justify-content: space-between; color: #829495; font: 10px var(--rtc-font-mono); letter-spacing: .16em; }
.boot-screen__monogram { position: absolute; top: 44%; right: 8%; display: flex; align-items: baseline; color: rgba(225,235,228,.07); font: 900 clamp(150px, 28vw, 460px)/.7 var(--rtc-font-mono); letter-spacing: -.22em; transform: translateY(-50%); user-select: none; }
.boot-screen__monogram span:nth-child(2) { color: rgba(240,183,90,.08); }
.boot-screen__core { position: absolute; top: 49%; right: 18%; width: min(500px, 44vw); aspect-ratio: 1; transform: translate(50%, -50%); }
.boot-screen__core-ring { position: absolute; inset: 0; border: 1px solid rgba(240,183,90,.34); border-radius: 50%; animation: orbit 16s linear infinite; }
.boot-screen__core-ring--outer { border-style: dashed; opacity: .65; }
.boot-screen__core-ring--middle { inset: 14%; border-color: rgba(146,213,208,.28); animation-direction: reverse; animation-duration: 22s; }
.boot-screen__core-ring--inner { inset: 33%; border-color: rgba(240,183,90,.58); box-shadow: 0 0 55px rgba(240,183,90,.16); animation-duration: 9s; }
.boot-screen__core-cross { position: absolute; top: 50%; left: 50%; background: rgba(240,183,90,.55); transform: translate(-50%, -50%); }
.boot-screen__core-cross--horizontal { width: 100%; height: 1px; }
.boot-screen__core-cross--vertical { width: 1px; height: 100%; }
.boot-screen__core-dot { position: absolute; top: 50%; left: 50%; width: 6px; height: 6px; border-radius: 50%; background: var(--amber); box-shadow: 0 0 0 8px rgba(240,183,90,.08), 0 0 36px 12px rgba(240,183,90,.55); transform: translate(-50%, -50%); }
.boot-screen__copy { position: absolute; left: 10vw; top: 53%; width: min(600px, 60vw); transform: translateY(-50%); }
.boot-screen__eyebrow { margin: 0; color: var(--amber); font: 10px var(--rtc-font-mono); letter-spacing: .2em; }
.boot-screen h1 { margin: 24px 0 19px; color: #edf2ef; font: 400 clamp(56px, 8vw, 124px)/.84 'Baskervville', Georgia, serif; letter-spacing: -.055em; }
.boot-screen h1 em { color: var(--amber); font-style: italic; }
.boot-screen__status { margin: 0; color: #91a3a3; font-size: 13px; letter-spacing: .08em; }
.boot-screen__footer { position: absolute; left: 5vw; bottom: 8vh; display: flex; gap: 30px; color: #829495; font: 9px var(--rtc-font-mono); letter-spacing: .13em; }
.boot-screen__progress { position: absolute; left: 50%; bottom: 8vh; width: min(330px, 34vw); height: 2px; background: rgba(141,183,179,.24); transform: translateX(-50%); }
.boot-screen__progress span { display: block; height: 100%; background: var(--amber); box-shadow: 0 0 18px rgba(240,183,90,.72); transition: width .08s linear; }
.boot-screen__meta { position: absolute; left: 50%; bottom: calc(8vh - 17px); display: flex; justify-content: space-between; width: min(330px, 34vw); color: #77898a; font: 8px var(--rtc-font-mono); letter-spacing: .11em; transform: translateX(-50%); }
.boot-screen__skip { position: absolute; right: 5vw; bottom: 7.3vh; display: inline-flex; align-items: center; gap: 8px; padding: 9px 0; border: 0; border-bottom: 1px solid rgba(240,183,90,.65); color: #dce6e3; background: transparent; cursor: pointer; font: 10px var(--rtc-font-mono); letter-spacing: .1em; }
.boot-fade-enter-active, .boot-fade-leave-active { transition: opacity .8s ease; }
.boot-fade-enter-from, .boot-fade-leave-to { opacity: 0; }
@keyframes orbit { from { transform: rotate(0deg); } to { transform: rotate(360deg); } } @keyframes pulse { 0%, 100% { opacity: .7; transform: scale(.96); } 50% { opacity: 1; transform: scale(1.05); } } @keyframes float { 0%, 100% { transform: translateY(0) rotate(0deg); } 50% { transform: translateY(-12px) rotate(2deg); } }
@media (max-width: 900px) { .landing__nav { padding: 20px 22px; }.landing__nav-status { display: none; }.landing__hero { grid-template-columns: 1fr; padding: 80px 8vw 60px; }.landing__hero-visual { width: min(100%, 620px); height: 460px; margin: 0 auto; }.landing__section { padding-top: 100px; padding-bottom: 100px; }.landing__workflow { grid-template-columns: 1fr; gap: 50px; } .boot-screen__core { left: 78%; opacity: .55; } }
@media (max-width: 560px) { .landing__brand-copy, .landing__login { display: none; }.landing__signup { padding: 10px 12px; }.landing__hero { padding-inline: 22px; }.landing h1 { font-size: clamp(52px, 16vw, 72px); }.landing__intro { font-size: 14px; }.landing__hero-visual { height: 370px; }.landing__hero-visual-core { left: 17%; top: 105px; width: 245px; height: 245px; }.landing__hero-card--task { left: -4px; bottom: 20px; width: 190px; }.landing__hero-card--status { right: -4px; top: 44px; font-size: 8px; }.landing__feature-grid { grid-template-columns: 1fr; margin-top: 48px; }.landing__feature { min-height: 230px; }.landing__section { padding-inline: 22px; }.landing__workflow { padding-inline: 22px; }.landing__steps li { grid-template-columns: 32px 1fr; gap: 10px; }.landing__steps small { grid-column: 2; }.landing__footer { padding-inline: 22px; }.boot-screen__copy { left: 22px; width: calc(100vw - 44px); }.boot-screen__core { top: 25%; left: 76%; width: 280px; }.boot-screen h1 { font-size: clamp(48px, 14vw, 68px); }.boot-screen__skip { right: 22px; bottom: 34px; } }
@media (max-width: 900px) { .boot-screen__core { left: auto; right: 2%; transform: translate(24%, -50%); } .boot-screen__copy { width: 58vw; } .boot-screen__progress, .boot-screen__meta { left: 10vw; transform: none; } }
@media (max-width: 560px) { .boot-screen__header { left: 22px; right: 22px; font-size: 8px; }.boot-screen__monogram { top: 27%; right: -8%; font-size: 170px; }.boot-screen__core { top: 25%; right: -4%; width: 280px; transform: translate(20%, -50%); }.boot-screen__copy { top: 58%; left: 22px; width: calc(100vw - 44px); }.boot-screen h1 { font-size: clamp(54px, 16vw, 78px); }.boot-screen__footer { left: 22px; bottom: 26px; gap: 14px; font-size: 7px; }.boot-screen__progress { left: 22px; right: 22px; bottom: 76px; width: auto; }.boot-screen__meta { left: 22px; right: 22px; bottom: 58px; width: auto; font-size: 7px; }.boot-screen__skip { right: 22px; bottom: 26px; } }
</style>
