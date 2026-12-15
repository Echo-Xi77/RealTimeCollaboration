<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const title = computed(() => route.meta.title ?? '未命名页面')
const phase = computed(() => route.meta.phase ?? '—')
</script>

<template>
  <main class="placeholder">
    <div class="rtc-card placeholder__card">
      <p class="rtc-label">RTC / {{ String(route.name ?? 'unknown') }}</p>
      <h1>{{ title }}</h1>
      <p class="placeholder__note">该页面将在 {{ phase }} 阶段实现，当前为路由占位。</p>
    </div>
  </main>
</template>

<style scoped lang="scss">
.placeholder {
  min-height: 100%;
  display: grid;
  place-items: center;
  padding: 32px;

  &__card {
    min-width: 320px;
    padding: 28px 32px;
  }

  h1 {
    margin: 6px 0 12px;
    font-size: 24px;
  }

  &__note {
    margin: 0;
    color: var(--rtc-steel);
  }
}
</style>
