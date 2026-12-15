<script setup lang="ts">
defineProps<{ title: string; subtitle: string }>()
</script>

<template>
  <main class="auth">
    <aside class="auth__cover" aria-hidden="true">
      <p class="rtc-label auth__cover-label">REAL TIME COLLABORATION</p>
      <h1 class="auth__brand">RTC</h1>
      <p class="auth__tagline">团队任务、实时通知、番茄钟专注，归档在同一份档案里。</p>
      <dl class="auth__facts mono">
        <div><dt>FILE NO.</dt><dd>RTC-0001</dd></div>
        <div><dt>CLASS</dt><dd>TEAM / TASK / FOCUS</dd></div>
        <div><dt>STATUS</dt><dd>OPEN</dd></div>
      </dl>
    </aside>

    <section class="auth__panel">
      <div class="rtc-card auth__card">
        <p class="rtc-label">{{ subtitle }}</p>
        <h2>{{ title }}</h2>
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
  grid-template-columns: minmax(280px, 5fr) minmax(360px, 6fr);

  &__cover {
    background: var(--rtc-ink);
    color: var(--rtc-paper);
    padding: 56px 48px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    border-right: 4px solid var(--rtc-amber);
  }

  &__cover-label {
    color: var(--rtc-amber);
  }

  &__brand {
    margin: 24px 0 12px;
    font-family: var(--rtc-font-mono);
    font-size: 96px;
    line-height: 1;
    letter-spacing: 0.08em;
  }

  &__tagline {
    max-width: 320px;
    margin: 0;
    color: var(--rtc-rule);
  }

  &__facts {
    margin: 48px 0 0;
    display: grid;
    gap: 8px;
    font-size: 12px;
    letter-spacing: 0.08em;

    div {
      display: flex;
      justify-content: space-between;
      border-top: 1px solid var(--rtc-steel);
      padding-top: 8px;
    }
    dt {
      color: var(--rtc-steel);
    }
    dd {
      margin: 0;
    }
  }

  &__panel {
    display: grid;
    place-items: center;
    padding: 32px 24px;
  }

  &__card {
    width: 100%;
    max-width: 400px;
    padding: 32px;

    h2 {
      margin: 6px 0 24px;
      font-size: 24px;
    }
  }

  &__footer {
    margin-top: 16px;
    font-size: 13px;
    color: var(--rtc-steel);
  }
}

@media (max-width: 820px) {
  .auth {
    grid-template-columns: 1fr;

    &__cover {
      display: none;
    }
  }
}
</style>
