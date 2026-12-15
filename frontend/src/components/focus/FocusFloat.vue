<script setup lang="ts">
import FocusMascot from '@/components/focus/FocusMascot.vue'
import { useFocusStore } from '@/stores/focus'
import { formatClock } from '@/utils/datetime'

const focus = useFocusStore()
</script>

<template>
  <RouterLink
    v-if="focus.active"
    :to="{ name: 'focus-world' }"
    class="focus-float"
    aria-label="打开专注计时器"
  >
    <FocusMascot class="focus-float__image" />
    <span class="focus-float__copy">
      <span class="focus-float__task">{{ focus.active.taskTitle || '当前专注' }}</span>
      <span class="focus-float__state" :class="{ 'is-due': !focus.remainingSec }">
        {{ focus.remainingSec ? '专注中' : '时间到 · 待确认' }}
      </span>
    </span>
    <span class="focus-float__time">{{ formatClock(focus.remainingSec) }}</span>
  </RouterLink>
</template>

<style scoped lang="scss">
.focus-float {
  position: fixed;
  z-index: 20;
  inset: auto max(16px, env(safe-area-inset-right)) max(16px, env(safe-area-inset-bottom)) auto;
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 10px;
  width: max-content;
  max-width: min(350px, calc(100vw - 32px));
  padding: 7px 9px 7px 7px;
  color: var(--fw-ink);
  background: var(--fw-surface);
  border: 1px solid var(--fw-line);
  border-radius: 16px;
  box-shadow: 0 6px 27px -8px #50324d50;
  transition: box-shadow 150ms ease, transform 150ms ease;

  &:hover {
    color: var(--fw-ink);
    box-shadow: 0 10px 30px -8px #50324d6b;
    text-decoration: none;
    transform: translateY(-2px);
  }

  &:focus-visible { outline: 2px solid var(--fw-accent); outline-offset: 3px; }

  &__image {
    font-size: 44px;
    border: 1px solid var(--fw-line);
    border-radius: 10px;
  }

  &__copy {
    display: grid;
    min-width: 0;
    gap: 2px;
  }

  &__state {
    display: flex;
    align-items: center;
    gap: 5px;
    color: var(--fw-muted);
    font-size: 11px;

    &::before {
      content: '';
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background: var(--fw-green);
    }

    &.is-due::before { background: #a86c1e; }
  }

  &__task {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-weight: 700;
    font-size: 13px;
  }

  &__time {
    min-width: 64px;
    padding: 6px 7px;
    border-radius: 8px;
    background: var(--fw-blush);
    text-align: center;
    color: var(--fw-accent);
    font: 700 18px/1.2 var(--rtc-font-mono);
    font-variant-numeric: tabular-nums;
  }
}
</style>
