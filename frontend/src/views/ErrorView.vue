<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const code = computed(() => route.meta.errorCode ?? 404)
const text = computed(() =>
  code.value === 403 ? '当前账号没有访问该页面的权限。' : '你访问的页面不存在或已被移除。',
)
</script>

<template>
  <main class="error-view">
    <div class="rtc-card error-view__card">
      <p class="error-view__code mono">{{ code }}</p>
      <h1>{{ route.meta.title }}</h1>
      <p class="error-view__text">{{ text }}</p>
      <el-button type="primary" @click="$router.replace('/')">返回首页</el-button>
    </div>
  </main>
</template>

<style scoped lang="scss">
.error-view {
  min-height: 100%;
  display: grid;
  place-items: center;
  padding: clamp(12px, 6vw, 32px);

  &__card {
    width: min(100%, 360px);
    padding: 28px clamp(16px, 5vw, 32px);
  }

  &__code {
    margin: 0;
    font-family: var(--rtc-font-mono);
    font-size: 56px;
    line-height: 1;
    font-weight: 900;
    letter-spacing: -0.04em;
    color: var(--rtc-primary);
  }

  h1 {
    margin: 8px 0;
    font-size: 22px;
  }

  &__text {
    margin: 0 0 20px;
    color: var(--rtc-steel);
  }
}
</style>
