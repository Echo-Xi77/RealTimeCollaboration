<!-- 优先级标记：方舟式小方块 -->
<script setup lang="ts">
import { PRIORITY_LABEL, type TaskPriority } from '@/types'

defineProps<{ priority: TaskPriority }>()
</script>

<template>
  <span class="priority" :class="`priority--${priority}`">
    <i aria-hidden="true" />{{ PRIORITY_LABEL[priority] }}
  </span>
</template>

<style scoped lang="scss">
.priority {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--rtc-font-mono);
  font-size: 11px;
  color: var(--rtc-text-dim);

  i {
    width: 7px;
    height: 7px;
    border-radius: 0;
    background: var(--rtc-priority-1);
  }

  &--2 {
    color: var(--rtc-amber);

    i {
      background: var(--rtc-priority-2);
    }
  }

  &--3 {
    color: var(--rtc-stamp);
    font-weight: 700;

    i {
      background: var(--rtc-priority-3);
    }
  }
}
</style>
