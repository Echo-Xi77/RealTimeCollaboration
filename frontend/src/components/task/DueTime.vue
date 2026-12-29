<!-- 截止时间：超期时高亮 -->
<script setup lang="ts">
import { computed } from 'vue'
import type { LocalDateTimeString, TaskStatus } from '@/types'
import { formatDateTime, isOverdue } from '@/utils/datetime'

const props = defineProps<{ dueTime: LocalDateTimeString | null; status: TaskStatus }>()
const overdue = computed(() => props.status !== 'DONE' && isOverdue(props.dueTime))
</script>

<template>
  <span class="due" :class="{ 'due--overdue': overdue, 'due--none': !dueTime }">
    {{ dueTime ? formatDateTime(dueTime) : '未设置' }}<b v-if="overdue">已超期</b>
  </span>
</template>

<style scoped lang="scss">
.due {
  font-family: var(--rtc-font-mono);
  font-size: 11px;
  white-space: nowrap;
  color: var(--rtc-text-dim);

  &--none {
    color: var(--rtc-text-dim);
  }

  &--overdue {
    color: var(--rtc-stamp);
    font-weight: 700;
  }

  b {
    margin-left: 6px;
    font-size: 10px;
    letter-spacing: 0.08em;
    font-weight: 900;
  }
}
</style>
