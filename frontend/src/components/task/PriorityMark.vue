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
  font-size: 13px;

  i {
    width: 4px;
    height: 14px;
    background: var(--rtc-priority-1);
  }

  &--2 i {
    background: var(--rtc-priority-2);
  }

  &--3 {
    font-weight: 600;

    i {
      background: var(--rtc-priority-3);
    }
  }
}
</style>
