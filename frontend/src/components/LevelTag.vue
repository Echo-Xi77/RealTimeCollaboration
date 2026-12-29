<!-- 职务标签：方舟式直角，单线描边，对应配色 -->
<script setup lang="ts">
import { LEVEL_LABEL, type TeamLevel } from '@/types'

defineProps<{ level: TeamLevel }>()
</script>

<template>
  <span class="level-tag" :class="`level-tag--${level.toLowerCase()}`">
    {{ LEVEL_LABEL[level] }}
  </span>
</template>

<style scoped lang="scss">
.level-tag {
  display: inline-block;
  padding: 1px 8px;
  line-height: 18px;
  font-family: var(--rtc-font-mono);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  border-radius: 0;
  white-space: nowrap;
  border: 1px solid var(--rtc-text-dim);
  color: var(--rtc-text-dim);
  background: transparent;

  &--owner {
    border-color: var(--rtc-primary);
    color: var(--rtc-primary);
    background: var(--rtc-primary-soft);
  }

  &--manager {
    border-color: var(--rtc-amber);
    color: var(--rtc-amber);
    background: rgba(232, 184, 75, 0.08);
  }
}
</style>
