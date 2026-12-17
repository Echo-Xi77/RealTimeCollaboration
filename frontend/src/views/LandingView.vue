<script setup lang="ts">
import { ArrowRight } from '@element-plus/icons-vue'
import { RouterLink } from 'vue-router'
import focusCharacter from '@/assets/focus-character.jpg'
</script>

<template>
  <main class="landing">
    <div class="landing__grain" aria-hidden="true" />
    <header class="landing__nav">
      <RouterLink class="landing__brand" to="/">
        <span class="landing__brand-mark">RTC</span>
        <span class="landing__brand-copy">REAL TIME<br />COLLABORATION</span>
      </RouterLink>

      <nav class="landing__links" aria-label="产品导航">
        <a href="#product">产品能力</a>
        <a href="#workflow">协作流程</a>
        <a href="#focus">专注模式</a>
      </nav>

      <div class="landing__actions">
        <RouterLink class="landing__login" to="/login">登录</RouterLink>
        <RouterLink class="landing__signup" to="/register">开始使用 <ArrowRight :size="14" /></RouterLink>
      </div>
    </header>

    <section class="landing__hero" aria-labelledby="landing-title">
      <div class="landing__hero-copy">
        <p class="landing__eyebrow"><span /> TEAM OPERATING SYSTEM · 01</p>
        <h1 id="landing-title">让团队的每一步<br /><em>都被看见。</em></h1>
        <p class="landing__intro">
          从组建团队到交付任务，把项目进度、实时提醒和专注时间放进同一个协作工作台。
        </p>
        <div class="landing__hero-actions">
          <RouterLink class="landing__primary" to="/register">创建我的工作台 <ArrowRight :size="16" /></RouterLink>
          <RouterLink class="landing__secondary" to="/login">已有账号，直接进入</RouterLink>
        </div>
        <div class="landing__signals">
          <span><Check :size="14" /> 团队与项目一体化</span>
          <span><Check :size="14" /> 任务状态实时同步</span>
        </div>
      </div>

      <div class="landing__visual" aria-label="团队协作工作台预览">
        <div class="landing__visual-orbit landing__visual-orbit--one" />
        <div class="landing__visual-orbit landing__visual-orbit--two" />
        <div class="landing__visual-label landing__visual-label--top"><i /> COLLABORATION WORLD</div>
        <div class="landing__portrait">
          <img :src="focusCharacter" alt="专注工作的 RTC 角色插画" />
        </div>
        <div class="landing__panel landing__panel--task">
          <div class="landing__panel-kicker">从想法到交付</div>
          <strong>目标 · 项目 · 任务</strong>
          <div class="landing__route"><i /><span /><i /><span /><i /></div>
          <div class="landing__panel-meta"><span>每一步，都有清晰去向</span></div>
        </div>
        <div class="landing__panel landing__panel--focus">
          <span class="landing__focus-symbol">◌</span>
          <div><small>个人节奏</small><strong>专注时间</strong></div>
        </div>
        <div class="landing__panel landing__panel--notice">
          <span class="landing__notice-symbol">✦</span> <span>任务变化 · 即时通知</span>
        </div>
        <div class="landing__visual-index">一起规划 <span>·</span> 一起推进</div>
      </div>
    </section>

    <a class="landing__scroll" href="#product"><span>继续探索</span><i /></a>

    <section id="product" class="landing__product landing__section">
      <div class="landing__section-heading">
        <p class="landing__eyebrow"><span /> ONE PLACE FOR THE WHOLE TEAM</p>
        <h2>工作从一句话开始，<br /><em>交付以清晰结束。</em></h2>
      </div>
      <div class="landing__feature-grid">
        <article class="landing__feature landing__feature--wide">
          <div class="landing__feature-number">01</div>
          <h3>团队与项目</h3>
          <p>邀请成员、分配职务、建立项目，让每个人知道自己正在和谁一起完成什么。</p>
          <div class="landing__mini-team"><span /><span /><span /><b>一起协作 · 共同交付</b></div>
        </article>
        <article class="landing__feature landing__feature--dark">
          <div class="landing__feature-number">02</div>
          <h3>任务流转</h3>
          <p>从待处理到进行中，再到完成，每一次变化都会同步给相关成员。</p>
          <div class="landing__kanban"><span>待处理</span><span>进行中</span><span>已完成</span></div>
        </article>
        <article id="focus" class="landing__feature landing__feature--focus">
          <div class="landing__feature-number">03</div>
          <h3>番茄钟专注</h3>
          <p>用一段可见的专注时间，把个人节奏接入团队进度。</p>
          <div class="landing__timer-ring"><i /><i /><i /></div>
        </article>
        <article class="landing__feature landing__feature--stats">
          <div class="landing__feature-number">04</div>
          <h3>团队统计</h3>
          <p>用完成率、任务趋势和专注排行，看见团队真实的工作节奏。</p>
          <div class="landing__insight-map"><i /><i /><i /><i /><span /><span /></div>
        </article>
      </div>
    </section>

    <section id="workflow" class="landing__workflow landing__section">
      <div>
        <p class="landing__eyebrow"><span /> THE DAILY LOOP</p>
        <h2>把协作变成<br /><em>清楚的下一步。</em></h2>
      </div>
      <ol class="landing__steps">
        <li><b>01</b><span>建立团队</span><small>邀请伙伴，设置成员职责</small></li>
        <li><b>02</b><span>拆解项目</span><small>把目标变成可执行的任务</small></li>
        <li><b>03</b><span>实时推进</span><small>通知、状态与专注保持同步</small></li>
        <li><b>04</b><span>复盘交付</span><small>用数据确认下一次行动</small></li>
      </ol>
    </section>

    <footer class="landing__footer">
      <span class="landing__brand-mark">RTC</span>
      <span>TEAM / TASK / FOCUS</span>
      <RouterLink to="/login">进入工作台 <ArrowRight :size="14" /></RouterLink>
    </footer>
  </main>
</template>

<style scoped lang="scss">
.landing {
  --sand: #e9e1d0;
  --paper: #f6f2e8;
  --orange: #e65a32;
  --orange-dark: #b83e25;
  --navy: #202d38;
  --muted: #777268;
  min-height: 100%;
  overflow: hidden;
  color: var(--navy);
  background: var(--paper);
  font-family: var(--rtc-font-sans);
  position: relative;

  &__grain { position: absolute; inset: 0; pointer-events: none; opacity: .07; background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 180 180' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='.8' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)' opacity='.35'/%3E%3C/svg%3E"); }
  &__nav, &__hero, &__section, &__footer, &__scroll { position: relative; z-index: 1; }
  &__nav { max-width: 1440px; margin: 0 auto; padding: 24px 5vw; display: flex; align-items: center; justify-content: space-between; gap: 24px; }
  &__brand { display: flex; align-items: center; gap: 12px; color: inherit; text-decoration: none; }
  &__brand-mark { font-family: var(--rtc-font-mono); font-size: 25px; font-weight: 800; letter-spacing: .1em; }
  &__brand-copy { font-size: 9px; line-height: 1.18; letter-spacing: .16em; color: var(--muted); }
  &__links { display: flex; gap: 32px; margin-left: auto; margin-right: 24px; a { color: var(--muted); font-size: 12px; letter-spacing: .04em; text-decoration: none; &:hover { color: var(--navy); } } }
  &__actions { display: flex; align-items: center; gap: 18px; font-size: 12px; }
  &__login { color: var(--navy); text-decoration: none; }
  &__signup, &__primary { display: inline-flex; align-items: center; gap: 9px; background: var(--orange); color: #fff8ef; padding: 12px 17px; text-decoration: none; font-weight: 700; transition: transform .2s ease, background .2s ease; &:hover { transform: translateY(-2px); background: var(--orange-dark); } }
  &__hero { max-width: 1440px; min-height: min(715px, calc(100vh - 88px)); margin: 0 auto; padding: 76px 8vw 80px; display: grid; grid-template-columns: minmax(330px, .9fr) minmax(440px, 1.1fr); align-items: center; gap: 4vw; }
  &__hero-copy { max-width: 610px; padding-bottom: 18px; }
  &__eyebrow { display: flex; align-items: center; gap: 10px; color: var(--orange); font-family: var(--rtc-font-mono); font-size: 10px; letter-spacing: .14em; margin: 0 0 25px; span { width: 30px; height: 1px; background: currentColor; } }
  h1, h2 { font-family: 'Baskervville', 'STIX Two Text', Georgia, serif; font-weight: 400; letter-spacing: -.045em; line-height: .98; }
  h1 { font-size: clamp(54px, 7vw, 104px); margin: 0; }
  h1 em, h2 em { color: var(--orange); font-style: italic; }
  &__intro { max-width: 440px; margin: 32px 0 28px; color: var(--muted); font-size: 16px; line-height: 1.8; }
  &__hero-actions { display: flex; align-items: center; gap: 18px; flex-wrap: wrap; }
  &__secondary { color: var(--navy); font-size: 12px; text-decoration: none; border-bottom: 1px solid var(--navy); padding-bottom: 4px; }
  &__signals { display: flex; gap: 18px; flex-wrap: wrap; margin-top: 30px; color: var(--muted); font-size: 11px; span { display: inline-flex; gap: 6px; align-items: center; } svg { color: var(--orange); } }
  &__visual { height: 560px; min-width: 0; position: relative; isolation: isolate; &:before { content: ''; position: absolute; z-index: -1; width: 64%; aspect-ratio: 1; top: 9%; left: 21%; border-radius: 50%; background: radial-gradient(circle at 38% 35%, #f8d8ad 0 10%, #edb084 48%, rgba(230, 90, 50, .12) 70%, transparent 71%); opacity: .82; } &:after { content: ''; position: absolute; z-index: -1; left: 7%; right: 0; bottom: 4%; height: 22%; background: linear-gradient(165deg, transparent 0 24%, rgba(102, 125, 102, .16) 25% 48%, transparent 49%), linear-gradient(15deg, transparent 0 30%, rgba(230, 90, 50, .1) 31% 62%, transparent 63%); clip-path: polygon(0 53%, 18% 14%, 35% 44%, 55% 3%, 74% 43%, 91% 17%, 100% 42%, 100% 100%, 0 100%); } }
  &__visual-orbit { position: absolute; border: 1px solid rgba(230, 90, 50, .26); border-radius: 50%; transform: rotate(-25deg); &--one { width: 90%; height: 60%; left: 3%; top: 18%; box-shadow: 0 0 70px rgba(230, 90, 50, .08); } &--two { width: 68%; height: 48%; left: 16%; top: 25%; border-color: rgba(32, 45, 56, .16); } }
  &__visual-label { position: absolute; z-index: 3; font-family: var(--rtc-font-mono); font-size: 9px; letter-spacing: .12em; color: var(--muted); &--top { top: 12px; right: 9%; display: flex; align-items: center; gap: 7px; i { width: 7px; height: 7px; border-radius: 50%; background: #54a25c; box-shadow: 0 0 0 4px rgba(84, 162, 92, .14); } } }
  &__portrait { position: absolute; width: 65%; height: 92%; right: 13%; top: 4%; overflow: hidden; clip-path: polygon(17% 0, 100% 8%, 86% 100%, 0 90%); filter: saturate(.87) contrast(1.03); background: #edb2a6; img { width: 100%; height: 100%; object-fit: cover; object-position: 52% center; mix-blend-mode: multiply; } &:after { content: ''; position: absolute; inset: 0; background: linear-gradient(145deg, rgba(235, 193, 161, .12), rgba(230, 90, 50, .35)); mix-blend-mode: multiply; } }
  &__panel { position: absolute; z-index: 3; background: rgba(246, 242, 232, .93); border: 1px solid rgba(32, 45, 56, .15); box-shadow: 8px 10px 0 rgba(32, 45, 56, .09); backdrop-filter: blur(8px); }
  &__panel--task { width: 250px; left: 0; bottom: 48px; padding: 17px; transform: rotate(-3deg); strong { display: block; margin: 8px 0 16px; font-family: 'Baskervville', Georgia, serif; font-size: 20px; font-weight: 400; } }
  &__panel-kicker, &__panel-meta, &__panel--focus small { color: var(--muted); font-family: var(--rtc-font-mono); font-size: 9px; letter-spacing: .1em; }
  &__panel-meta { margin-top: 10px; font-size: 9px; letter-spacing: 0; }
  &__route { display: flex; align-items: center; i { width: 8px; height: 8px; border: 1px solid var(--orange); border-radius: 50%; background: var(--paper); &:last-child { background: var(--orange); } } span { height: 1px; flex: 1; background: linear-gradient(90deg, var(--orange), #c9bba5); } }
  &__panel--focus { right: 0; top: 115px; display: flex; align-items: center; gap: 10px; padding: 12px 14px; transform: rotate(4deg); strong { display: block; margin-top: 3px; font-family: 'Baskervville', Georgia, serif; font-size: 18px; font-weight: 400; } }
  &__focus-symbol { color: var(--orange); font-size: 30px; line-height: 1; }
  &__panel--notice { right: 3%; bottom: 104px; display: flex; align-items: center; gap: 8px; padding: 10px 12px; font-size: 10px; transform: rotate(2deg); }
  &__notice-symbol { color: var(--orange); font-size: 17px; }
  &__visual-index { position: absolute; right: 8%; bottom: 14px; color: var(--muted); font-family: var(--rtc-font-mono); font-size: 10px; letter-spacing: .08em; span { margin: 0 8px; color: var(--orange); } }
  &__scroll { display: flex; align-items: center; gap: 12px; width: fit-content; margin: -12px auto 0; color: var(--muted); font-size: 11px; letter-spacing: .08em; text-decoration: none; i { width: 34px; height: 1px; background: var(--orange); } }
  &__section { max-width: 1200px; margin: 0 auto; padding: 150px 6vw; }
  &__section-heading h2, &__workflow h2 { font-size: clamp(44px, 5.5vw, 76px); margin: 0; }
  &__feature-grid { display: grid; grid-template-columns: 1.2fr 1fr; gap: 14px; margin-top: 70px; }
  &__feature { min-height: 255px; position: relative; overflow: hidden; padding: 30px; background: #e8dfcc; border: 1px solid rgba(32, 45, 56, .12); transition: transform .24s ease, box-shadow .24s ease; &:hover { transform: translateY(-4px); box-shadow: 0 16px 32px rgba(32, 45, 56, .1); } h3 { margin: 48px 0 10px; font-family: 'Baskervville', Georgia, serif; font-size: 29px; font-weight: 400; } p { max-width: 300px; margin: 0; color: var(--muted); font-size: 13px; line-height: 1.7; } }
  &__feature-number { position: absolute; top: 26px; right: 28px; color: var(--orange); font-family: var(--rtc-font-mono); font-size: 11px; }
  &__feature--wide { min-height: 330px; background: linear-gradient(140deg, #eee7d8, #d6c6a9); }
  &__feature--dark { background: var(--navy); color: #f6f2e8; p { color: #abb4b7; } }
  &__feature--focus { background: #f0baa9; }
  &__feature--stats { background: #cad3c1; }
  &__mini-team { position: absolute; right: 28px; bottom: 28px; display: flex; align-items: center; span { width: 26px; height: 26px; display: block; margin-left: -7px; border: 2px solid #eee7d8; border-radius: 50%; background: var(--orange); &:first-child { margin-left: 0; } &:nth-child(2) { background: #798d9c; } &:nth-child(3) { background: #78906a; } } b { margin-left: 12px; font-family: var(--rtc-font-mono); font-size: 9px; letter-spacing: .06em; } }
  &__kanban { display: flex; gap: 5px; position: absolute; left: 30px; right: 30px; bottom: 28px; span { flex: 1; padding: 8px 4px; border-top: 2px solid var(--orange); color: #aab3b5; font-family: var(--rtc-font-mono); font-size: 8px; text-align: center; } span:nth-child(2) { border-color: #e8b64b; } span:nth-child(3) { border-color: #79a77a; } }
  &__timer-ring { position: absolute; right: 35px; bottom: 28px; width: 74px; height: 74px; display: flex; align-items: center; justify-content: center; gap: 5px; border: 1px solid rgba(32, 45, 56, .35); border-radius: 50%; i { width: 7px; height: 7px; border-radius: 50%; background: var(--orange); &:nth-child(2) { opacity: .55; } &:nth-child(3) { opacity: .25; } } }
  &__insight-map { position: absolute; right: 30px; bottom: 28px; width: 100px; height: 75px; i { position: absolute; width: 12px; height: 12px; border: 1px solid var(--navy); border-radius: 50%; background: #cad3c1; &:nth-child(1) { left: 8px; top: 31px; } &:nth-child(2) { left: 44px; top: 8px; background: var(--orange); } &:nth-child(3) { left: 54px; top: 50px; } &:nth-child(4) { right: 5px; top: 27px; } } span { position: absolute; height: 1px; width: 42px; left: 17px; top: 28px; background: var(--navy); transform: rotate(-32deg); &:last-child { left: 53px; top: 42px; transform: rotate(31deg); } } }
  &__workflow { display: grid; grid-template-columns: .85fr 1.15fr; gap: 10vw; align-items: start; background: #e6ddca; max-width: none; padding-left: max(6vw, calc((100vw - 1200px) / 2)); padding-right: max(6vw, calc((100vw - 1200px) / 2)); }
  &__steps { list-style: none; padding: 0; margin: 5px 0 0; border-top: 1px solid rgba(32, 45, 56, .2); li { display: grid; grid-template-columns: 44px 1fr auto; align-items: baseline; gap: 16px; padding: 20px 0; border-bottom: 1px solid rgba(32, 45, 56, .2); b { color: var(--orange); font-family: var(--rtc-font-mono); font-size: 11px; } span { font-family: 'Baskervville', Georgia, serif; font-size: 23px; } small { color: var(--muted); font-size: 11px; } } }
  &__footer { max-width: 1200px; margin: 0 auto; padding: 28px 6vw 34px; display: flex; align-items: center; gap: 18px; color: var(--muted); font-family: var(--rtc-font-mono); font-size: 9px; letter-spacing: .1em; & > a { display: inline-flex; align-items: center; gap: 8px; margin-left: auto; color: var(--navy); text-decoration: none; } }
}

@media (max-width: 900px) {
  .landing { &__links { display: none; } &__nav { padding: 18px 22px; } &__hero { grid-template-columns: 1fr; padding: 70px 8vw 40px; } &__hero-copy { max-width: 620px; } &__visual { width: min(100%, 620px); height: 460px; margin: 0 auto; } &__section { padding-top: 90px; padding-bottom: 90px; } &__workflow { grid-template-columns: 1fr; gap: 45px; } }
}

@media (max-width: 560px) {
  .landing { &__brand-copy, &__login { display: none; } &__signup { padding: 10px 12px; } &__hero { padding-inline: 22px; } h1 { font-size: clamp(49px, 15vw, 70px); } &__intro { font-size: 14px; } &__visual { height: 380px; margin-top: 20px; } &__portrait { width: 72%; right: 8%; } &__panel--task { left: -4px; bottom: 22px; width: 190px; } &__panel--focus { right: -3px; top: 62px; } &__panel--notice { right: -4px; bottom: 74px; font-size: 8px; } &__feature-grid { grid-template-columns: 1fr; margin-top: 45px; } &__feature { min-height: 230px; } &__section { padding-inline: 22px; } &__workflow { padding-inline: 22px; } &__steps li { grid-template-columns: 32px 1fr; gap: 10px; small { grid-column: 2; } } &__footer { padding-inline: 22px; } }
}
</style>
