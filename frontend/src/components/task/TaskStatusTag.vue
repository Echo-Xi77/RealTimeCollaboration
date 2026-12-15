<script setup lang="ts">
import { TASK_STATUS_LABEL, type TaskStatus } from '@/types'

defineProps<{ status: TaskStatus }>()
</script>

<template>
  <span class="status" :class="`status--${status.toLowerCase()}`">{{ TASK_STATUS_LABEL[status] }}</span>
</template>

<style scoped lang="scss">
.status {
  display: inline-block;
  padding: 0 8px;
  line-height: 20px;
  font-size: 12px;
  font-family: var(--rtc-font-mono);
  letter-spacing: 0.06em;
  border: 1px solid var(--rtc-status-todo);
  color: var(--rtc-status-todo);
  white-space: nowrap;

  &--doing {
    background: var(--rtc-status-doing);
    border-color: var(--rtc-status-doing);
    color: var(--rtc-paper);
  }

  &--done {
    background: var(--rtc-status-done);
    border-color: var(--rtc-status-done);
    color: var(--rtc-paper);
  }
}
</style>
