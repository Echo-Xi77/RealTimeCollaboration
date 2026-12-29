<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import { ArrowDown, ArrowUp, DataAnalysis, FolderOpened, List, Right, Timer, TopRight } from '@element-plus/icons-vue'
import { RouterLink } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)')
const sections = [
  { id: 'home', title: '首页' },
  { id: 'features', title: '协作方式' },
  { id: 'workflow', title: '工作流程' },
]
const tools = [
  { title: '团队与项目', icon: FolderOpened, to: '/teams', detail: '邀请成员加入团队，在团队里创建和管理项目。' },
  { title: '我的任务', icon: List, to: '/my-tasks', detail: '集中查看分配给你的任务，按状态筛选，更新进度。' },
  { title: '番茄钟', icon: Timer, to: '/focus', detail: '选择一项任务开始计时，记录每一段专注时间。' },
  { title: '团队统计', icon: DataAnalysis, to: '/stats', detail: '按项目和日期查看任务完成情况与成员专注时长。' },
]
const currentSection = ref('home')
const features = ref<HTMLElement>()
const workflow = ref<HTMLElement>()

function syncNavigation() {
  if (booting.value) {
    currentSection.value = 'home'
    return
  }

  const threshold = window.innerHeight * 0.4
  const atBottom = window.scrollY + window.innerHeight >= document.documentElement.scrollHeight - 2
  if (atBottom || (workflow.value && workflow.value.getBoundingClientRect().top <= threshold)) {
    currentSection.value = 'workflow'
  } else if (features.value && features.value.getBoundingClientRect().top <= threshold) {
    currentSection.value = 'features'
  } else {
    currentSection.value = 'home'
  }
}

function scrollToSection(id: string) {
  document.getElementById(id)?.scrollIntoView({ behavior: reduceMotion.matches ? 'instant' : 'smooth' })
}

const booting = ref(true)
const bootDurationMs = 4000
const bootProgress = ref(0)
const bootAssetUrl = import.meta.env.VITE_BOOT_ASSET_URL || '/api/public/boot-background.webp'
let bootFrame = 0
let elapsedMs = 0
let lastFrameTime: number | undefined

function skipBoot(): void {
  cancelAnimationFrame(bootFrame)
  document.removeEventListener('visibilitychange', syncBootVisibility)
  booting.value = false
}

function updateBoot(time: number): void {
  if (bootProgress.value === 100) return skipBoot()
  if (lastFrameTime !== undefined) elapsedMs += time - lastFrameTime
  lastFrameTime = time
  bootProgress.value = Math.min(100, Math.floor(elapsedMs / bootDurationMs * 100))
  bootFrame = requestAnimationFrame(updateBoot)
}

function syncBootVisibility(): void {
  cancelAnimationFrame(bootFrame)
  lastFrameTime = undefined
  if (!document.hidden) bootFrame = requestAnimationFrame(updateBoot)
}

onMounted(() => {
  window.addEventListener('scroll', syncNavigation, { passive: true })
  window.addEventListener('resize', syncNavigation)
  syncNavigation()
  document.addEventListener('visibilitychange', syncBootVisibility)
  syncBootVisibility()
})

onUnmounted(() => {
  window.removeEventListener('scroll', syncNavigation)
  window.removeEventListener('resize', syncNavigation)
  skipBoot()
})
</script>

<template>
  <main class="landing">
    <Transition name="boot-fade">
      <section
        v-if="booting"
        class="boot-screen"
        :style="{ '--local-boot-image': `url(${bootAssetUrl})` }"
        aria-label="RTC 启动界面"
      >
        <div class="boot-screen__backdrop" aria-hidden="true" />
        <div class="boot-screen__terrain" aria-hidden="true" />
        <div class="boot-screen__brand">
          <span class="boot-screen__brand-cn">RTC / TEAM WORKSPACE</span>
          <span class="boot-screen__brand-mark">RTC</span>
          <span class="boot-screen__brand-en">REALTIME COLLABORATION</span>
        </div>
        <div class="boot-screen__loading" aria-live="polite">
          <span class="boot-screen__loading-symbol" aria-hidden="true"><i /><i /><i /></span>
          <span>正在进入协作工作台</span>
        </div>
        <div class="boot-screen__progress" role="progressbar" aria-label="启动进度" :aria-valuenow="bootProgress" aria-valuemin="0" aria-valuemax="100">
          <span :style="{ transform: `scaleY(${bootProgress / 100})` }" />
        </div>
        <div class="boot-screen__meta">
          <span class="boot-screen__percent">{{ bootProgress }}<small>%</small></span>
          <span class="boot-screen__status">LOADING</span>
        </div>
        <button class="boot-screen__skip" type="button" @click="skipBoot">跳过 <Right /></button>
      </section>
    </Transition>

    <div :inert="booting">
      <header class="site-header">
        <a class="brand" href="#home" aria-label="RTC 首页" @click.prevent="scrollToSection('home')">
          <span class="brand__symbol">RTC</span>
          <span class="brand__name">REALTIME<br />COLLABORATION</span>
        </a>
        <nav class="site-nav" aria-label="主导航">
          <a
            v-for="section in sections"
            :key="section.id"
            :href="`#${section.id}`"
            :aria-current="currentSection === section.id ? 'location' : undefined"
            @click.prevent="scrollToSection(section.id)"
          >{{ section.title }}</a>
        </nav>
        <div class="site-header__actions">
          <template v-if="!auth.isLoggedIn">
            <RouterLink to="/login">登录</RouterLink>
            <RouterLink class="header-entry" to="/register">注册账号 <TopRight /></RouterLink>
          </template>
          <RouterLink v-else class="header-entry" to="/teams">我的团队 <TopRight /></RouterLink>
        </div>
      </header>

      <section id="home" class="hero" aria-labelledby="hero-title">
        <img class="hero__scene" src="@/assets/eclipse.webp" alt="" fetchpriority="high" />
        <div class="hero__intro">
          <h1 id="hero-title">
            <span class="wordmark">RTC</span>
            <span class="hero__title">团队协作工作台</span>
          </h1>
          <p>管理团队项目，分配任务，实时跟进每个人的进度。</p>
          <RouterLink class="hero__enter" to="/teams">进入工作区 <Right /></RouterLink>
        </div>
        <div class="hero__bottom">
          <nav class="quick" aria-label="工作区快捷入口">
            <RouterLink v-for="tool in tools.slice(1)" :key="tool.to" :to="tool.to">
              <component :is="tool.icon" />{{ tool.title }}<TopRight />
            </RouterLink>
          </nav>
          <a href="#features" class="hero__scroll" @click.prevent="scrollToSection('features')">
            了解协作方式 <ArrowDown />
          </a>
        </div>
      </section>

      <section id="features" ref="features" class="features" aria-labelledby="features-title">
        <h2 id="features-title">协作方式</h2>
        <div class="feature-list">
          <RouterLink v-for="tool in tools" :key="tool.to" :to="tool.to" class="feature-row">
            <component :is="tool.icon" />
            <h3>{{ tool.title }}</h3>
            <p>{{ tool.detail }}</p>
            <TopRight />
          </RouterLink>
        </div>
      </section>

      <section id="workflow" ref="workflow" class="workflow" aria-labelledby="workflow-title">
        <h2 id="workflow-title">工作流程</h2>
        <ol>
          <li><strong>组建团队</strong><p>创建团队，邀请协作成员。</p></li>
          <li><strong>新建项目</strong><p>在团队中建立项目，把工作拆成任务。</p></li>
          <li><strong>分配任务</strong><p>指定负责人，设置优先级和截止时间。</p></li>
          <li><strong>跟进进度</strong><p>更新任务状态，在团队统计中查看完成情况。</p></li>
        </ol>
        <RouterLink class="workflow__entry" :to="auth.isLoggedIn ? '/teams' : '/register'">
          {{ auth.isLoggedIn ? '打开我的团队' : '注册账号' }} <Right />
        </RouterLink>
      </section>

      <footer class="site-footer">
        <span class="brand__symbol">RTC</span>
        <a href="#home" @click.prevent="scrollToSection('home')">回到首页 <ArrowUp /></a>
      </footer>
    </div>
  </main>
</template>

<style lang="scss" scoped>
.landing {
  --signal: var(--rtc-primary);
  --ink: #121311;
  --line: rgb(236 229 211 / 22%);
  --edge: clamp(28px, 4.2vw, 100px);
  --header: clamp(64px, 8svh, 84px);
  --display: var(--rtc-font-display);
  color: #f3f1e9;
  background: var(--ink);
  font-family: 'Barlow', 'Microsoft YaHei', sans-serif;

  a { color: inherit; text-decoration: none; }
  a:focus-visible, button:focus-visible { outline: 2px solid var(--signal); outline-offset: 3px; }
  svg { flex: none; width: 1.15em; height: 1.15em; }
  section[id] { scroll-margin-top: var(--header); }
  p { margin: 0; }
}

.landing:has(.boot-screen) { height: 100svh; overflow: hidden; }
.site-header {
  position: sticky;
  top: 0;
  z-index: 4;
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  height: var(--header);
  align-items: center;
  padding-inline: var(--edge);
  border-bottom: 1px solid rgb(255 255 255 / 12%);
  background: #0c0e10;
}
.brand, .site-header__actions, .header-entry, .site-nav, .site-footer a, .workflow__entry, .hero__scroll {
  display: flex;
  align-items: center;
  gap: 12px;
}
.brand { justify-self: start; }
.brand__symbol {
  display: inline-block;
  font: 400 40px/.85 var(--display);
  letter-spacing: -.105em;
  padding-right: .1em;
}
.brand__name { color: #c7c4b9; font: 700 9px/1.2 Arial, sans-serif; letter-spacing: .09em; }
.site-nav { height: 100%; gap: clamp(32px, 4vw, 80px); }
.site-nav a {
  position: relative;
  display: grid;
  height: 100%;
  place-items: center;
  color: #d7d3c8;
  letter-spacing: .05em;
}
.site-nav a::after {
  position: absolute;
  bottom: 0;
  width: 100%;
  height: 2px;
  background: var(--signal);
  content: '';
  transform: scaleX(0);
  transition: transform .2s;
}
.site-nav a[aria-current]::after { transform: scaleX(1); }
.site-nav a[aria-current], .site-header a:hover, .site-footer a:hover, .hero__scroll:hover { color: var(--signal); }
.site-header__actions { justify-self: end; gap: 28px; }
.header-entry { padding: 8px 15px; border: 1px solid #898679; }
.header-entry:hover { border-color: currentColor; }

.hero {
  position: relative;
  isolation: isolate;
  display: grid;
  grid-template-rows: 1fr auto;
  min-height: max(560px, 100svh - var(--header));
  overflow: hidden;
  background: #0b0d0f;
}
.hero__scene {
  position: absolute;
  inset: 0;
  z-index: -2;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: 65% 40%;
}
.hero::before {
  position: absolute;
  inset: 0;
  z-index: -1;
  background:
    linear-gradient(90deg, rgb(7 9 11 / 72%), rgb(9 11 13 / 47%) 28%, transparent 55%),
    linear-gradient(0deg, rgb(8 10 12 / 92%), transparent 24%);
  content: '';
}
@media (min-aspect-ratio: 19/10) {
  .hero__scene {
    max-width: 199svh;
    margin: auto;
    mask-image: linear-gradient(90deg, transparent, black 12% 91%, transparent);
  }
}
@media (prefers-reduced-motion: no-preference) {
  .landing:not(:has(.boot-screen)) .hero__scene { animation: settle 1.5s cubic-bezier(.15,.55,.3,1) both; }
  @keyframes settle { from { transform: scale(1.025); } to { transform: scale(1); } }
}
.hero__intro {
  align-self: center;
  margin-left: calc(var(--edge) * 1.65);
  padding: 40px 0;
}
.wordmark {
  display: block;
  margin-left: -.04em;
  font: 400 clamp(100px, min(12vw, 19svh), 218px)/.85 var(--display);
  letter-spacing: -.105em;
}
.hero__title {
  display: block;
  margin-top: clamp(18px, 3svh, 36px);
  font: 500 clamp(28px, 2.65vw, 52px)/1.3 var(--display);
  letter-spacing: .09em;
}
.hero__intro p {
  margin-top: 14px;
  color: #dbd7ce;
  font-size: clamp(14px, 1.08vw, 19px);
  line-height: 1.85;
  text-wrap: balance;
}
.hero__enter {
  display: inline-flex;
  align-items: center;
  justify-content: space-between;
  gap: 46px;
  margin-top: clamp(28px, 4.6svh, 56px);
  padding: 0 24px;
  min-height: clamp(50px, 6svh, 64px);
  background: linear-gradient(108deg, #f5e3bf, var(--signal));
  border-radius: 3px;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: .08em;
  transition: filter .2s;
}
.landing .hero__enter { color: #1b1711; }
.hero__enter svg { width: 24px; height: 24px; transition: transform .2s; }
.hero__enter:hover { filter: brightness(1.1); }
.hero__enter:hover svg { transform: translateX(4px); }
.hero__bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-inline: var(--edge);
  padding: clamp(14px, 2.6svh, 32px) 0;
  border-top: 1px solid var(--line);
}
.quick, .quick a { display: flex; align-items: center; }
.quick a {
  gap: 12px;
  min-height: 44px;
  padding-inline: clamp(22px, 3vw, 62px);
  letter-spacing: .06em;
  transition: color .18s;
}
.quick a:first-child { padding-left: 0; }
.quick a:last-child { padding-right: 0; }
.quick a + a { position: relative; }
.quick a + a::before {
  position: absolute;
  left: 0;
  height: 18px;
  border-left: 1px solid var(--line);
  content: '';
}
.quick svg { width: 19px; height: 19px; color: var(--signal); }
.quick svg:last-child { width: 14px; color: inherit; opacity: .55; transition: transform .2s; }
.quick a:hover { color: var(--signal); }
.quick a:hover svg:last-child { transform: translate(2px, -2px); opacity: 1; }
.hero__scroll { font-size: 13px; min-height: 44px; }
.hero__scroll svg { width: 18px; height: 18px; color: var(--signal); }

.features, .workflow {
  padding: clamp(72px, 8vw, 150px) 9vw;
  display: grid;
  grid-template-columns: 30% 1fr;
  align-content: center;
}
.features { background: #edeae1; color: var(--ink); min-height: 65svh; }
.landing h2, .feature-row h3 { color: inherit; font-family: var(--rtc-font-display); }
.landing .features a:focus-visible { outline-color: var(--ink); }
.landing h2 { font-size: clamp(32px, 3.25vw, 60px); line-height: 1.2; letter-spacing: -.03em; }
.landing h2::before { display: block; content: ''; width: 42px; height: 2px; background: var(--rtc-primary); margin-bottom: 22px; }
.feature-list { border-top: 1px solid #aea898; }
.feature-row {
  display: grid;
  grid-template-columns: 32px minmax(110px, .34fr) 1fr 26px;
  align-items: center;
  gap: 1.6vw;
  padding-block: clamp(28px, 2.6vw, 60px);
  border-bottom: 1px solid #ccc6b8;
}
.feature-row h3, .workflow strong { font-size: clamp(18px, 1.4vw, 25px); font-weight: 700; }
.feature-row svg { width: 24px; height: 24px; }
.feature-row svg:last-child { width: 20px; transition: transform .2s; }
.feature-row p { color: #585448; line-height: 1.85; }
.feature-row:hover { color: #745724; border-color: currentColor; }
.feature-row:hover svg:last-child { transform: translate(3px, -3px); }
.workflow { background: #1a1b18; }
.workflow ol {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 42px 5vw;
  margin: 0;
  padding: 0;
  list-style: decimal-leading-zero inside;
}
.workflow li { border-top: 1px solid var(--line); padding-top: 18px; }
.workflow li::marker { color: var(--signal); font: 15px 'IBM Plex Mono', monospace; }
.workflow strong { margin-left: 10px; }
.workflow p { color: #cfcabe; margin-top: 10px; line-height: 1.9; }
.workflow__entry { grid-column: 2; width: fit-content; margin-top: 46px; padding-bottom: 6px; border-bottom: 1px solid var(--signal); }
.workflow__entry:hover { color: var(--signal); }
.site-footer { display: flex; padding: 28px var(--edge); align-items: center; justify-content: space-between; }
.site-footer .brand__symbol { font-size: 22px; }
.site-footer a { font-size: 13px; }

.boot-screen { --signal: #edf21d; position: fixed; inset: 0; z-index: 20; overflow: hidden; color: #f1f0e9; background: #121311; isolation: isolate; }
.boot-screen__backdrop { position: absolute; inset: 0; z-index: -3; background: radial-gradient(ellipse at 68% 46%, #252623 0%, transparent 51%), linear-gradient(118deg, #10110f, #171815 56%, #10110f); }
.boot-screen__backdrop::after {
  content: '';
  position: absolute;
  inset: 0;
  background: var(--local-boot-image) center / cover;
  opacity: .08;
  filter: grayscale(1);
}
.boot-screen__terrain { position: absolute; inset: -18% -10%; z-index: -2; opacity: .24; background-image: var(--rtc-contours); background-size: 520px 420px; }
.boot-screen__brand { position: absolute; top: 50%; left: 69%; display: flex; flex-direction: column; transform: translateY(-50%); }
.boot-screen__brand-cn { margin-bottom: 11px; color: rgba(239, 241, 231, .62); font-size: clamp(11px, .9vw, 15px); font-weight: 600; letter-spacing: .12em; }
.boot-screen__brand-mark {
  color: #f1f0e9;
  font: 400 clamp(80px, 10.4vw, 152px)/.8 var(--display);
  -webkit-text-stroke: .012em;
  letter-spacing: -.125em;
  transform: scaleX(.77);
  transform-origin: left center;
}
.boot-screen__brand-en { margin-top: 13px; color: rgba(239, 241, 231, .75); font: 700 clamp(9px, .8vw, 12px) var(--display); letter-spacing: .035em; }
.boot-screen__loading { position: absolute; top: calc(50% + clamp(105px, 18vh, 195px)); left: 69%; display: flex; align-items: center; gap: 11px; color: rgba(228, 231, 220, .68); font: 10px 'Microsoft YaHei', sans-serif; }
.boot-screen__loading-symbol { display: flex; align-items: center; gap: 3px; }
.boot-screen__loading-symbol i { width: 4px; height: 4px; border-radius: 50%; background: var(--signal); animation: boot-pulse .6s infinite alternate; }
.boot-screen__loading-symbol i:nth-child(2) { animation-delay: .2s; }
.boot-screen__loading-symbol i:nth-child(3) { animation-delay: .4s; }
.boot-screen__progress { position: absolute; inset: 0 auto 11.3% .35rem; width: 4px; background: rgba(237, 239, 222, .08); }
.boot-screen__progress span { position: absolute; bottom: 0; left: 0; display: block; width: 100%; height: 100%; background: var(--signal); transform-origin: bottom; transition: transform .08s linear; }
.boot-screen__meta { position: absolute; bottom: 10.2%; left: 1.15rem; display: flex; flex-direction: column; gap: 5px; color: var(--signal); font-family: var(--display); }
.boot-screen__percent { font-size: clamp(38px, 4vw, 56px); font-weight: 400; line-height: .92; letter-spacing: -.09em; -webkit-text-stroke: .025em; }
.boot-screen__percent small { font-size: .48em; }
.boot-screen__status { color: rgba(229, 233, 217, .68); font-size: 9px; }
@media (max-height: 420px) {
  .boot-screen__brand { top: 42%; }
  .boot-screen__loading { top: auto; bottom: 22%; }
}
.boot-screen__skip:hover { color: var(--signal); }
.boot-screen__skip { min-height: 44px; position: absolute; right: 2rem; bottom: 2rem; display: inline-flex; align-items: center; gap: 8px; padding: 10px 0; border: 0; border-bottom: 1px solid rgba(237, 242, 29, .48); color: rgba(239, 241, 231, .75); background: transparent; cursor: pointer; font-size: 12px; }
.boot-fade-enter-active, .boot-fade-leave-active { transition: opacity .65s ease; }
.boot-fade-enter-from, .boot-fade-leave-to { opacity: 0; }
@media (prefers-reduced-motion: reduce) {
  .boot-screen__loading-symbol i { animation: none; }
  .boot-screen__progress span { transition: none; }
}
@keyframes boot-pulse { from { opacity: .25; } to { opacity: 1; } }

@media (max-width: 950px) {
  .brand__name { display: none; }
  .site-header__actions { gap: 15px; }
  .hero__intro { margin-left: var(--edge); }
  .hero__intro p { max-width: 20em; }
  .hero__scene { object-position: 61% center; }
  .features, .workflow { grid-template-columns: 1fr; gap: 34px; padding: 65px 6vw; }
  .workflow__entry { grid-column: 1; margin-top: 4px; }
}
@media (max-width: 720px) {
  .landing { --edge: 20px; --header: 60px; }
  .site-header { display: flex; justify-content: space-between; }
  .site-nav { display: none; }
  .brand__symbol { font-size: 24px; }
  .header-entry { padding: 5px 9px; }
  .hero { min-height: max(600px, 100svh - var(--header)); }
  .hero__scene { height: 68%; object-position: 75% center; }
  .hero::before {
    background: linear-gradient(0deg, #0b0d0f 32%, rgb(11 13 15 / 72%) 44%, transparent 63%);
  }
  .hero__intro { align-self: end; padding: 35svh 0 26px; margin-right: var(--edge); }
  .wordmark { font-size: clamp(62px, 15vw, 90px); }
  .hero__title { margin-top: 12px; font-size: 25px; }
  .hero__intro p { margin-top: 9px; max-width: none; }
  .hero__enter { margin-top: 22px; min-height: 46px; font-size: 15px; }
  .hero__bottom { padding: 10px 0; }
  .hero__scroll { width: 44px; justify-content: end; gap: 0; font-size: 0; }
  .quick { flex: 1; justify-content: space-between; }
  .quick a { font-size: 13px; gap: 6px; padding: 0; }
  .quick svg { width: 16px; height: 16px; }
  .quick svg:last-child, .quick a + a::before { display: none; }
  .feature-row { grid-template-columns: 26px 1fr 24px; gap: 5px 12px; padding: 22px 0; }
  .feature-row p { grid-column: 2; font-size: 13px; }
  .feature-row svg:last-child { grid-area: 1 / 3; }
  .workflow ol { grid-template-columns: 1fr; gap: 22px; }
  .boot-screen__brand { left: min(52%, 100% - 194px); }
  .boot-screen__brand-mark { font-size: clamp(92px, 25vw, 112px); }
  .boot-screen__loading { left: min(52%, 100% - 194px); font-size: 11px; }
  .boot-screen__progress { bottom: 18%; left: 4px; width: 3px; }
  .boot-screen__meta { bottom: calc(18% - 6px); left: 15px; }
  .boot-screen__percent { font-size: 43px; }
  .boot-screen__status { font-size: 8px; }
  .boot-screen__skip { right: 20px; bottom: 24px; }
}
</style>
