<!-- 任务状态标签：方舟式直角描边 -->
<script setup lang="ts">
import { TASK_STATUS_LABEL, type TaskStatus } from '@/types'

defineProps<{ status: TaskStatus }>()
</script>

<template>
  <span class="status" :class="`status--${status.toLowerCase()}`">
    <i aria-hidden="true" />{{ TASK_STATUS_LABEL[status] }}
  </span>
</template>

<style scoped lang="scss">
.status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 1px 8px 1px 6px;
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

  i {
    width: 5px;
    height: 5px;
    border-radius: 0;
    background: var(--rtc-text-dim);
    transform: rotate(45deg);
  }

  // 进行中：珊瑚色
  &--doing {
    border-color: var(--rtc-coral);
    color: var(--rtc-coral);
    background: var(--rtc-coral-soft);

    i {
      background: var(--rtc-coral);
    }
  }

  // 已完成：冰蓝绿
  &--done {
    border-color: var(--rtc-olive);
    color: var(--rtc-olive);
    background: var(--rtc-olive-soft);

    i {
      background: var(--rtc-olive);
    }
  }
}
</style>
