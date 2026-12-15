<script setup lang="ts">
import { computed } from 'vue'
import type { LocalDateTimeString, TaskStatus } from '@/types'
import { formatDateTime, isOverdue } from '@/utils/datetime'

const props = defineProps<{ dueTime: LocalDateTimeString | null; status: TaskStatus }>()

// 已完成的任务不再算超期
const overdue = computed(() => props.status !== 'DONE' && isOverdue(props.dueTime))
</script>

<template>
  <span class="due mono" :class="{ 'due--overdue': overdue }">
    {{ formatDateTime(dueTime) }}<b v-if="overdue">已超期</b>
  </span>
</template>

<style scoped lang="scss">
.due {
  font-size: 12px;
  white-space: nowrap;

  &--overdue {
    color: var(--rtc-stamp);
  }

  b {
    margin-left: 6px;
    padding: 0 4px;
    border: 1px solid var(--rtc-stamp);
    font-weight: 600;
  }
}
</style>
