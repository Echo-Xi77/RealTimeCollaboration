<script setup lang="ts">
defineProps<{ title: string; subtitle: string }>()
</script>

<template>
  <main class="auth">
    <aside class="auth__cover" aria-hidden="true">
      <span class="auth__logo">RTC</span>

      <div class="auth__pitch">
        <p class="auth__headline">把今天要做的事，一件件做完。</p>
        <ul>
          <li>给同事分配任务，对方马上收到提醒</li>
          <li>开一个番茄钟，团队都能看到你在专注</li>
          <li>完成的任务自动进入团队统计</li>
        </ul>
      </div>
    </aside>

    <section class="auth__panel">
      <div class="auth__card">
        <h2>{{ title }}</h2>
        <p class="auth__sub">{{ subtitle }}</p>
        <slot />
        <div class="auth__footer"><slot name="footer" /></div>
      </div>
    </section>
  </main>
</template>

<style scoped lang="scss">
.auth {
  min-height: 100%;
  display: grid;
  grid-template-columns: minmax(300px, 5fr) minmax(360px, 6fr);
  background: var(--rtc-bg);

  &__cover {
    position: relative;
    display: grid;
    align-content: center;
    gap: 44px;
    padding: 64px clamp(40px, 6vw, 110px);
    background: radial-gradient(ellipse at 70% 40%, #292821, #111210 75%);
    border-right: var(--rtc-border);

    &::before {
      content: '';
      position: absolute;
      inset: 0;
      background: var(--rtc-contours) center;
      opacity: .42;
      pointer-events: none;
    }
  }

  &__logo {
    font: 400 clamp(90px, 10vw, 156px)/.8 var(--rtc-font-display);
    letter-spacing: -.125em;
    transform: scaleX(.76);
    transform-origin: left;
  }

  &__pitch {
    max-width: 380px;
    position: relative;
    z-index: 1;
  }

  &__headline {
    margin: 0 0 28px;
    font-family: var(--rtc-font-display);
    font-size: clamp(23px, 2vw, 32px);
    font-weight: 500;
    line-height: 1.4;
    letter-spacing: -0.01em;
    color: var(--rtc-text);
    text-wrap: balance;
  }

  ul {
    margin: 0;
    padding: 0;
    list-style: none;
    display: grid;
    gap: 14px;
    color: var(--rtc-text-dim);
    font-family: var(--rtc-font-sans);
    font-size: 14px;
    letter-spacing: 0.04em;
  }

  li {
    position: relative;
    padding-left: 20px;

    &::before {
      content: '—';
      position: absolute;
      left: 0;
      top: 0;
      color: var(--rtc-primary);
      font-weight: 700;
    }
  }

  :deep(.el-input__wrapper), :deep(.submit) { min-height: 44px; }

  &__panel {
    display: grid;
    place-items: center;
    padding: 32px 24px;
  }

  &__card {
    width: 100%;
    max-width: 380px;

    h2 {
      font-family: var(--rtc-font-display);
      font-size: 34px;
      font-weight: 500;
      letter-spacing: 0.08em;
      text-transform: uppercase;
      color: var(--rtc-primary);
    }
  }

  &__sub {
    margin: 8px 0 28px;
    font-family: var(--rtc-font-sans);
    font-size: 14px;
    letter-spacing: 0.06em;
    color: var(--rtc-text-dim);
  }

  &__footer {
    margin-top: 20px;
    font-family: var(--rtc-font-sans);
    font-size: 14px;
    letter-spacing: 0.04em;
    color: var(--rtc-text-dim);

    a {
      color: var(--rtc-primary);
    }
  }
}

@media (max-width: 820px) {
  .auth {
    grid-template-columns: 1fr;
    padding: env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left);

    &__cover {
      display: none;
    }
  }
}
</style>
