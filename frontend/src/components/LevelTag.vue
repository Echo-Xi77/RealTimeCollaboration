<script setup lang="ts">
import { LEVEL_LABEL, type TeamLevel } from '@/types'

defineProps<{ level: TeamLevel }>()
</script>

<template>
  <span class="level-tag" :class="`level-tag--${level.toLowerCase()}`">{{ LEVEL_LABEL[level] }}</span>
</template>

<style scoped lang="scss">
// 自定义标签而不是 el-tag：浅色 el-tag 在纸张底色上对比度不够（所有者的琥珀色几乎看不见）
.level-tag {
  display: inline-block;
  padding: 0 8px;
  line-height: 20px;
  font-family: var(--rtc-font-mono);
  font-size: 12px;
  letter-spacing: 0.06em;
  border: 1px solid var(--rtc-ink);
  white-space: nowrap;

  &--owner {
    background: var(--rtc-amber);
    color: var(--rtc-ink);
  }

  &--manager {
    background: var(--rtc-primary);
    border-color: var(--rtc-primary);
    color: var(--rtc-paper);
  }

  &--member {
    background: transparent;
    border-color: var(--rtc-rule-strong);
    color: var(--rtc-ink-2);
  }
}
</style>
