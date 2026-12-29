<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useFocusStore } from '@/stores/focus'
import { formatClock } from '@/utils/datetime'
import type { FocusPosition } from '@/utils/storage'

defineProps<{ docked?: boolean }>()
const focus = useFocusStore()
const panel = ref<HTMLElement>()
const moving = ref<FocusPosition | null>(null)
const point = computed(() => moving.value ?? focus.position)
let drag: { pointer: number; x: number; y: number; left: number; top: number } | undefined
let suppressClick = false

function constrain(x: number, y: number): FocusPosition {
  const rect = panel.value!.getBoundingClientRect()
  return {
    x: Math.max(8, Math.min(x, window.innerWidth - rect.width - 8)),
    y: Math.max(8, Math.min(y, window.innerHeight - rect.height - 8)),
  }
}

function begin(event: PointerEvent) {
  if (!event.isPrimary || event.button !== 0 || !panel.value) return
  const { left, top } = panel.value.getBoundingClientRect()
  drag = { pointer: event.pointerId, x: event.clientX, y: event.clientY, left, top }
  suppressClick = false
  const link = event.currentTarget as HTMLElement
  link.setPointerCapture(event.pointerId)
}

function move(event: PointerEvent) {
  if (!drag || event.pointerId !== drag.pointer) return
  const dx = event.clientX - drag.x
  const dy = event.clientY - drag.y
  if (!moving.value && Math.hypot(dx, dy) < 5) return
  suppressClick = true
  moving.value = constrain(drag.left + dx, drag.top + dy)
}

function release(event: PointerEvent) {
  if (drag?.pointer !== event.pointerId) return
  drag = undefined
  if (moving.value && event.type === 'pointerup') focus.moveWindow(moving.value)
  moving.value = null
}

function click(event: MouseEvent) {
  if (suppressClick && event.detail) event.preventDefault()
  suppressClick = false
}

function keyboard(event: KeyboardEvent) {
  if (event.key === 'Home') {
    event.preventDefault()
    focus.moveWindow(null)
    return
  }
  const steps: Record<string, number[]> = {
    ArrowLeft: [-16, 0], ArrowRight: [16, 0], ArrowUp: [0, -16], ArrowDown: [0, 16],
  }
  const step = steps[event.key]
  if (!step || !panel.value) return
  event.preventDefault()
  const { left, top } = panel.value.getBoundingClientRect()
  focus.moveWindow(constrain(left + step[0], top + step[1]))
}

function resize() {
  if (!focus.position || !panel.value) return
  const { x, y } = focus.position
  const next = constrain(x, y)
  if (next.x !== x || next.y !== y) focus.moveWindow(next)
}

const observer = new ResizeObserver(resize)
onMounted(() => {
  observer.observe(panel.value!)
  window.addEventListener('resize', resize)
})
onBeforeUnmount(() => {
  observer.disconnect()
  window.removeEventListener('resize', resize)
})
</script>

<template>
  <div
    ref="panel"
    class="focus-float"
    :class="{ docked: docked && !point, moving }"
    :style="point ? { left: point.x + 'px', top: point.y + 'px', right: 'auto', bottom: 'auto' } : undefined"
    @pointermove="move"
    @pointerup="release"
    @pointercancel="release"
    @lostpointercapture="release"
    @click.capture="click"
    @keydown="keyboard"
  >
    <RouterLink
      :to="{ name: 'focus-world' }"
      class="focus-float__link"
      draggable="false"
      @pointerdown="begin"
      aria-label="打开专注计时器"
      title="拖动调整位置，点击返回番茄钟。方向键移动，Home 复位"
    >
      <span class="grip" aria-hidden="true"></span>
      <span class="focus-float__indicator" aria-hidden="true"><span></span></span>
      <span class="focus-float__copy">
        <span class="focus-float__task">{{ focus.active?.taskTitle || '当前专注' }}</span>
        <span class="focus-float__state" :class="{ 'is-due': !focus.remainingSec }">
          {{ focus.remainingSec ? '专注中' : '时间到 · 待确认' }}
        </span>
      </span>
      <span class="focus-float__time">{{ formatClock(focus.remainingSec) }}</span>
    </RouterLink>
  </div>
</template>

<style scoped lang="scss">
.focus-float {
  position: fixed;
  z-index: 20;
  right: max(16px, env(safe-area-inset-right));
  bottom: max(16px, env(safe-area-inset-bottom));
  width: min(268px, calc(100vw - 24px));
  touch-action: none;
  user-select: none;
  -webkit-user-select: none;

  &.docked {
    position: static;
    max-width: 100%;
  }

  &.moving .focus-float__link {
    cursor: grabbing;
    border-color: var(--fw-accent);
  }

  .grip {
    width: 9px;
    height: 16px;
    background: radial-gradient(circle, currentColor 1px, transparent 1.5px) 0 0 / 5px 5px;
    color: var(--fw-muted);
  }

  &__link {
    cursor: grab;
    display: grid;
    grid-template-columns: auto auto minmax(0, 1fr) auto;
    align-items: center;
    gap: 10px;
    width: 100%;
    padding: 9px 11px 9px 10px;
    color: var(--fw-ink);
    background: var(--fw-surface);
    border: 1px solid var(--fw-line);
    border-radius: 16px;
    box-shadow: 0 16px 40px -18px rgba(0, 0, 0, 0.92);
    transition: box-shadow 150ms ease;

    &:hover {
      color: var(--fw-ink);
      box-shadow: 0 18px 42px -16px rgba(0, 0, 0, 0.95);
      text-decoration: none;
    }

    &:focus-visible { outline: 2px solid var(--fw-accent); outline-offset: 3px; }
  }

  &__indicator {
    display: grid;
    place-items: center;
    width: 30px;
    height: 30px;
    border: 1px solid rgba(223, 195, 145, 0.35);
    border-radius: 50%;
    background: rgba(223, 195, 145, 0.08);

    span {
      width: 7px;
      height: 7px;
      border-radius: 50%;
      background: var(--fw-green);
      box-shadow: 0 0 0 5px rgba(128, 181, 156, 0.1);
    }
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

    &::before { display: none; }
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
    border: 1px solid rgba(223, 195, 145, 0.17);
    background: rgba(223, 195, 145, 0.08);
    text-align: center;
    color: var(--fw-accent);
    font: 700 18px/1.2 var(--rtc-font-mono);
    font-variant-numeric: tabular-nums;
  }
}
</style>
