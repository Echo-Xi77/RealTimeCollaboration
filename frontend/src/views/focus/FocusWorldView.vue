<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ArrowRight, Timer, User } from '@element-plus/icons-vue'
import FocusMascot from '@/components/focus/FocusMascot.vue'
import { useFocusScene } from '@/composables/useFocusScene'
import { useAuthStore } from '@/stores/auth'
import { useFocusStore } from '@/stores/focus'
import { useTeamStore } from '@/stores/team'
import { formatClock, formatDuration } from '@/utils/datetime'

const auth = useAuthStore()
const focus = useFocusStore()
const teams = useTeamStore()
const { participants, loading, failed, lastOutcome, reload } = useFocusScene()
const minutes = ref<number | undefined>(25)
const validMinutes = computed(() =>
  minutes.value !== undefined && Number.isInteger(minutes.value) && minutes.value >= 1 && minutes.value <= 1440,
)
const confirmation = ref<0 | 1 | null>(null)
const currentTask = computed(() => focus.active?.taskTitle || focus.selectedTask?.title)
const currentFocusId = computed(() => focus.active?.id)
const clockText = computed(() => {
  if (focus.active) return formatClock(focus.remainingSec)
  if (!focus.selectedTask) return '25:00'
  return validMinutes.value ? formatClock((minutes.value ?? 25) * 60) : '—:—'
})
const progress = computed(() => {
  const plannedSeconds = (focus.active?.planMinutes ?? 0) * 60
  return plannedSeconds > 0 ? Math.min(1, focus.remainingSec / plannedSeconds) : 1
})
watch(currentFocusId, () => { confirmation.value = null })
watch(() => focus.selectedTask?.id, () => { minutes.value = 25 })

async function start(): Promise<void> {
  if (validMinutes.value && minutes.value !== undefined) await focus.start(minutes.value)
}

async function finish(): Promise<void> {
  const choice = confirmation.value
  if (choice !== null && await focus.finish(choice)) confirmation.value = null
}
</script>

<template>
  <div class="focus-world">
    <div class="world">
      <section class="timer" aria-label="我的专注">
        <div class="timer__content">
          <div class="timer__heading">
            <span class="timer__icon" aria-hidden="true"><Timer /></span>
            <h2>我的专注</h2>
          </div>
          <p class="timer__task">{{ currentTask || '选择一个任务开始专注' }}</p>
          <div
            v-if="focus.active || focus.status === 'ready'"
            class="timer__display"
            :class="{ 'is-active': focus.active }"
          >
            <div
              class="timer__clock"
              :role="focus.active ? 'timer' : undefined"
              :aria-label="focus.active ? '剩余专注时间' : '计划时长'"
            >{{ clockText }}</div>
            <div class="timer__track" aria-hidden="true">
              <span :style="{ '--focus-remaining': progress }" />
            </div>
          </div>
          <template v-if="focus.active">
            <p class="timer__state" :class="{ 'is-due': !focus.remainingSec }">{{ focus.remainingSec ? '专注进行中' : '时间到，确认本次专注结果。' }}</p>
            <div v-if="confirmation === null" class="timer__actions">
              <button class="world-button" type="button" :disabled="focus.busy" @click="confirmation = 1">完成专注</button>
              <button class="world-button world-button--quiet" type="button" :disabled="focus.busy" @click="confirmation = 0">中断</button>
            </div>
            <div v-else class="timer__confirm">
              <p>{{ confirmation === 1 ? '将本次专注记为完成？' : '中断本次专注并保存已用时长？' }}</p>
              <div class="timer__actions">
                <button class="world-button" type="button" :disabled="focus.busy" @click="finish">
                  {{ confirmation === 1 ? '确认完成' : '确认中断' }}
                </button>
                <button class="world-button world-button--quiet" type="button" :disabled="focus.busy" @click="confirmation = null">取消</button>
              </div>
            </div>
          </template>
          <template v-else-if="focus.status === 'error'">
            <p role="status">专注状态加载失败。</p>
            <button class="world-button" type="button" @click="focus.refresh">重试</button>
          </template>
          <template v-else-if="focus.status !== 'ready'">
            <p role="status">正在恢复专注状态…</p>
          </template>
          <template v-else-if="focus.selectedTask">
            <form class="timer__form" @submit.prevent="start">
              <label for="focus-minutes">计划时长（分钟）</label>
              <div class="timer__actions">
                <input id="focus-minutes" v-model.number="minutes" type="number" min="1" max="1440" required />
                <button class="world-button" type="submit" :disabled="!validMinutes || focus.busy">开始专注</button>
              </div>
            </form>
          </template>
          <RouterLink v-else :to="{ name: 'my-tasks' }" class="world-button">
            前往我的任务 <ArrowRight />
          </RouterLink>
          <p v-if="focus.status === 'ready'" class="timer__today">
            <span><Timer /> 今日累计</span><strong>{{ formatDuration(focus.todayTotalSec) }}</strong>
          </p>
        </div>
        <div class="timer__art" aria-hidden="true">
          <div class="timer__portrait"><FocusMascot /></div>
        </div>
      </section>

      <section class="room" aria-labelledby="focus-room-title">
        <header class="room__header">
          <div>
            <h2 id="focus-room-title">团队专注室</h2>
            <p v-if="teams.currentTeam">{{ teams.currentTeam.teamName }}</p>
          </div>
          <span v-if="teams.currentTeam" class="room__count">{{ participants.length }} 人专注</span>
        </header>
        <p v-if="!teams.loaded" class="room__empty">正在加载团队…</p>
        <div v-else-if="!teams.currentTeam" class="room__empty">
          <p>加入团队后即可查看成员专注状态。</p>
          <RouterLink :to="{ name: 'teams' }">前往团队</RouterLink>
        </div>
        <div v-else-if="failed" class="room__empty">
          <p role="status">团队专注状态加载失败。</p>
          <button type="button" class="world-button world-button--quiet" @click="reload">重试</button>
        </div>
        <div v-else-if="!participants.length" class="room__empty">
          <User aria-hidden="true" />
          <p>{{ loading ? '正在同步专注状态…' : '当前没有成员在专注。' }}</p>
        </div>
        <TransitionGroup v-else name="participant" tag="ul" class="room__list" aria-label="正在专注的成员">
          <li v-for="person in participants" :key="person.userId" class="room__person">
            <span class="room__initial" aria-hidden="true">{{ Array.from(person.nickname.trim())[0] || '·' }}</span>
            <div class="room__person-info">
              <h3>{{ person.nickname }}<span v-if="person.userId === auth.info?.userId">（我）</span></h3>
              <p>{{ person.taskTitle }}</p>
            </div>
            <strong class="room__time">{{ person.remainMinutes ? `约 ${person.remainMinutes} 分钟` : '待确认' }}</strong>
          </li>
        </TransitionGroup>
        <Transition name="outcome">
          <p v-if="lastOutcome" class="room__outcome" :class="{ 'is-completed': lastOutcome.completed }" role="status">
            {{ lastOutcome.name }}{{ lastOutcome.completed ? '完成了本次专注' : '中断了本次专注' }}
          </p>
        </Transition>
      </section>
    </div>
  </div>
</template>

<style scoped lang="scss">
.focus-world {
  min-height: 100%;
  padding: clamp(20px, 4vw, 54px);
  color: var(--fw-ink);
  background:
    radial-gradient(ellipse at 100% 0%, #f7e2e1 0%, transparent 56%),
    var(--fw-canvas);
}

.world {
  max-width: 1056px;
  margin: auto;
}

.timer {
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(0, 1fr);
  overflow: hidden;
  border: 1px solid var(--fw-line);
  border-radius: 28px;
  background: var(--fw-surface);
  box-shadow: var(--fw-shadow);

  &__content {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    min-width: 0;
    padding: clamp(24px, 4vw, 46px);
  }

  &__heading {
    display: flex;
    align-items: center;
    gap: 11px;

    h2 {
      font-size: clamp(21px, 2.1vw, 30px);
      font-weight: 750;
      letter-spacing: 0.01em;
      line-height: 1.25;
    }
  }

  &__icon {
    display: grid;
    place-items: center;
    width: 36px;
    height: 36px;
    border-radius: 12px;
    color: var(--fw-accent);
    background: var(--fw-blush);

    svg { width: 19px; }
  }

  :where(p) { margin: 0; }

  &__task {
    margin-top: 9px;
    overflow-wrap: anywhere;
    color: var(--fw-muted);
  }

  &__display {
    width: min(100%, 340px);
    margin-block: clamp(18px, 3vw, 31px) 14px;
  }

  &__clock {
    color: var(--fw-ink);
    font: 700 clamp(44px, 6.3vw, 90px)/0.99 var(--rtc-font-mono);
    letter-spacing: -0.075em;
    font-variant-numeric: tabular-nums;
  }

  &__track {
    overflow: hidden;
    height: 5px;
    margin-top: 16px;
    border-radius: 5px;
    background: var(--fw-blush);

    span {
      display: block;
      width: 100%;
      height: 100%;
      border-radius: inherit;
      background: linear-gradient(90deg, #da8895, var(--fw-gold));
      transform: scaleX(var(--focus-remaining));
      transform-origin: left;
      transition: transform 260ms ease;
    }
  }

  &__display:not(.is-active) &__track span { opacity: 0.62; }

  &__state {
    display: flex;
    align-items: center;
    gap: 7px;
    color: var(--fw-muted);
    font-size: 13px;
    font-weight: 650;

    &::before {
      content: '';
      width: 7px;
      height: 7px;
      border-radius: 50%;
      background: var(--fw-green);
      box-shadow: 0 0 0 3px #e8efe8;
    }

    &.is-due::before {
      background: #a86c1e;
      box-shadow: 0 0 0 3px #faedd3;
    }
  }

  &__actions { display: flex; flex-wrap: wrap; align-items: center; gap: 9px; margin-top: 12px; }
  &__form { width: 100%; }
  &__form label { color: var(--fw-muted); font-size: 13px; font-weight: 650; }
  &__form &__actions { margin-top: 6px; }
  &__confirm { margin-top: 10px; }
  &__content > [role='status'] { margin-block: 20px 12px; color: var(--fw-muted); }

  input {
    width: 86px;
    min-height: 42px;
    padding: 7px 11px;
    border: 1px solid var(--fw-line);
    border-radius: 11px;
    background: #fff;
    color: inherit;
    font: 600 14px var(--rtc-font-mono);
  }

  &__today {
    display: flex;
    justify-content: space-between;
    align-items: center;
    width: 100%;
    margin-top: auto;
    padding-top: 26px;
    color: var(--fw-muted);
    font-size: 13px;

    span { display: flex; align-items: center; gap: 7px; }
    strong { color: var(--fw-ink); font-family: var(--rtc-font-mono); font-size: 14px; }
  }

  &__today svg, a svg { width: 16px; height: 16px; }

  &__art {
    position: relative;
    display: grid;
    place-items: center;
    overflow: hidden;
    min-width: 0;
    padding: clamp(18px, 3vw, 38px);
    background: radial-gradient(ellipse at 80% 12%, #faf0c8, transparent 65%), #f6dadd;

    &::before,
    &::after {
      content: '';
      position: absolute;
      width: 84%;
      aspect-ratio: 1;
      border: 1px solid #fff7e6;
      border-radius: 50%;
      pointer-events: none;
    }

    &::after { width: 99%; }
  }

  &__portrait {
    position: relative;
    z-index: 1;
    width: min(100%, 354px);
    aspect-ratio: 1256 / 1255;
    padding: 6px;
    border: 1px solid #fff7e8;
    border-radius: 27px;
    background: #fff8ed;
    box-shadow: 0 20px 40px -22px #855165a0;

    .mascot {
      inline-size: 100%;
      block-size: 100%;
      border-radius: 20px;
    }
  }
}

.world-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 42px;
  padding: 7px 15px;
  border: 1px solid var(--fw-accent);
  border-radius: 11px;
  color: #fffafa;
  background: var(--fw-accent);
  font: inherit;
  font-weight: 650;
  cursor: pointer;

  &:hover:not(:disabled) { background: var(--fw-accent-hover); text-decoration: none; }
  &--quiet { color: var(--fw-accent); background: transparent; border-color: var(--fw-line); }
  &--quiet:hover:not(:disabled) { background: var(--fw-blush); }
  &:disabled { opacity: 0.55; cursor: default; }
  &:focus-visible { outline: 2px solid var(--fw-accent); outline-offset: 3px; }
}

.room {
  margin-top: 24px;
  padding: clamp(16px, 2.8vw, 26px);
  border: 1px solid var(--fw-line);
  border-radius: 22px;
  background: var(--fw-surface);

  &__header { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 17px; }
  &__header h2 { font-size: 21px; font-weight: 750; }
  &__header p { margin: 2px 0 0; color: var(--fw-muted); overflow-wrap: anywhere; }
  &__count {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    flex: none;
    padding: 4px 10px;
    border-radius: 99px;
    background: #edf1e9;
    color: #375645;
    font-size: 12px;
    font-weight: 650;

    &::before { content: ''; width: 6px; height: 6px; border-radius: 50%; background: var(--fw-green); }
  }
  &__empty { padding: 19px 14px; text-align: center; border-radius: 13px; background: #faf3f1; color: var(--fw-muted); }
  &__empty svg { display: block; width: 22px; margin: 0 auto 6px; color: var(--fw-accent); }
  &__empty p { margin: 0; }
  &__empty .world-button { margin-top: 8px; }
  &__list { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr)); gap: 10px; padding: 0; margin: 0; list-style: none; }
  &__person { display: grid; grid-template-columns: auto minmax(0, 1fr) auto; align-items: center; gap: 11px; padding: 10px 12px; border: 1px solid var(--fw-line); border-radius: 13px; }
  &__person-info { overflow-wrap: anywhere; }
  &__person-info h3 { font-size: 14px; }
  &__person-info p { margin: 0; color: var(--fw-muted); font-size: 13px; }
  &__initial { display: grid; place-items: center; width: 38px; height: 38px; font-size: 16px; font-weight: 700; border-radius: 10px; color: var(--fw-accent); background: var(--fw-blush); }
  &__time { padding: 3px 7px; border-radius: 6px; background: #f7edf0; font-size: 12px; }
  &__outcome { margin: 12px 0 0; padding: 8px 12px; border-inline-start: 3px solid #936f9e; border-radius: 5px; background: #f3e5ec; }
  &__outcome.is-completed { border-color: #af771f; background: #ffebbc; }
}

.participant-enter-active, .participant-leave-active, .outcome-enter-active, .outcome-leave-active {
  transition: opacity 180ms, transform 180ms;
}
.participant-enter-from, .participant-leave-to, .outcome-enter-from, .outcome-leave-to {
  opacity: 0;
  transform: translateY(5px);
}
.outcome-enter-from.is-completed { transform: translateY(5px) scale(0.97); }

@media (max-width: 760px) {
  .focus-world { padding: 16px; }
  .timer { grid-template-columns: minmax(0, 1fr); border-radius: 21px; }
  .timer__art { padding: 15px; }
  .timer__portrait { width: min(100%, 210px); border-radius: 21px; }
  .timer__portrait .mascot { border-radius: 14px; }
  .room { margin-top: 16px; }
}
</style>
