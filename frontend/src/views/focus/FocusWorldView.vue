<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { ArrowRight, Timer, User } from '@element-plus/icons-vue'
import { useNarrowScreen } from '@/composables/useNarrowScreen'
import FocusFloat from '@/components/focus/FocusFloat.vue'
import { useFocusScene } from '@/composables/useFocusScene'
import { useAuthStore } from '@/stores/auth'
import { useFocusStore } from '@/stores/focus'
import { useTeamStore } from '@/stores/team'
import { formatClock, formatDuration } from '@/utils/datetime'

const narrow = useNarrowScreen()
const auth = useAuthStore()
const focus = useFocusStore()
const teams = useTeamStore()
const { participants, loading, failed, lastOutcome, reload } = useFocusScene()
const reward = ref('')
let rewardTimer: number | undefined
watch(() => focus.progress, (next, previous) => {
  if (!next || !previous || next.totalXp <= previous.totalXp) return
  const promotion = next.level > previous.level ? '升级至 Lv.' + next.level + ' · ' : ''
  reward.value = promotion + '+' + (next.totalXp - previous.totalXp) + ' XP'
  window.clearTimeout(rewardTimer)
  rewardTimer = window.setTimeout(() => { reward.value = '' }, 5000)
})
onBeforeUnmount(() => window.clearTimeout(rewardTimer))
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
          <div v-if="!narrow && focus.active && !focus.position" class="timer__dock">
            <FocusFloat docked />
          </div>
          <section v-if="focus.progress" class="growth" aria-label="专注成长">
            <div class="growth__row">
              <strong :key="focus.progress.level">Lv. {{ focus.progress.level }}</strong>
              <span class="growth__label">专注等级</span>
              <span>{{ focus.progress.currentXp }} / {{ focus.progress.requiredXp }} XP</span>
            </div>
            <div class="growth__line" role="progressbar" aria-label="升级进度"
              :aria-valuenow="focus.progress.currentXp" :aria-valuemax="focus.progress.requiredXp">
              <div :style="{ width: (100 * focus.progress.currentXp / focus.progress.requiredXp) + '%' }"></div>
            </div>
            <div class="growth__row">
              <span>累计 {{ focus.progress.totalXp }} XP</span>
              <span role="status" :class="{ reward }">{{ reward || '距下一级还需 ' + (focus.progress.requiredXp - focus.progress.currentXp) + ' XP' }}</span>
            </div>
            <small>每分钟 1 XP，结束后结算，最多计入计划时长</small>
          </section>
          <p v-if="focus.status === 'ready'" class="timer__today">
            <span><Timer /> 今日累计</span><strong>{{ formatDuration(focus.todayTotalSec) }}</strong>
          </p>
        </div>
        <div class="timer__art" aria-hidden="true">
          <div class="timer__dial" :style="{ '--focus-progress': progress }">
            <div class="timer__dial-ring timer__dial-ring--outer"></div>
            <div class="timer__dial-ring timer__dial-ring--inner"></div>
            <div class="timer__dial-center">
              <strong>RTC</strong>
              <span>{{ focus.active ? 'ACTIVE' : 'READY' }}</span>
            </div>
          </div>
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
  background: radial-gradient(ellipse at 72% 8%, rgba(223, 195, 145, .055), transparent 55%), var(--fw-canvas);
}

.world {
  max-width: 1056px;
  margin: auto;
}

.timer {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(300px, 0.88fr);
  overflow: hidden;
  min-height: 420px;
  border: 1px solid var(--fw-line);
  border-radius: var(--rtc-radius-lg);
  background: var(--fw-surface);
  box-shadow: var(--fw-shadow);

  &__content {
    position: relative;
    z-index: 1;
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    min-width: 0;
    padding: clamp(26px, 4vw, 52px);
  }

  &__heading {
    display: flex;
    align-items: center;
    gap: 12px;

    h2 {
      color: var(--fw-ink);
      font: 500 clamp(24px, 2.1vw, 30px)/1.25 var(--rtc-font-display);
      letter-spacing: 0.04em;
    }
  }

  &__icon {
    display: grid;
    place-items: center;
    width: 38px;
    height: 38px;
    border: 1px solid var(--fw-line);
    border-radius: var(--rtc-radius);
    color: var(--fw-accent);
    background: var(--fw-blush);

    svg { width: 18px; }
  }

  :where(p) { margin: 0; }

  &__task {
    max-width: 48ch;
    margin-top: 12px;
    overflow-wrap: anywhere;
    color: var(--fw-muted);
  }

  &__display {
    width: min(100%, 360px);
    margin-block: clamp(24px, 4vw, 38px) 18px;
  }

  &__clock {
    color: #f4efe6;
    font: 400 clamp(48px, 6.3vw, 90px)/.99 var(--rtc-font-display);
    letter-spacing: -.035em;
    font-variant-numeric: tabular-nums;
  }

  &__track {
    overflow: hidden;
    height: 2px;
    margin-top: 18px;
    border-radius: 4px;
    background: rgba(255, 255, 255, 0.08);

    span {
      display: block;
      width: 100%;
      height: 100%;
      border-radius: inherit;
      background: linear-gradient(90deg, var(--rtc-primary-active), var(--fw-accent-hover));
      transform: scaleX(var(--focus-remaining));
      transform-origin: left;
      transition: transform 260ms ease;
    }
  }

  &__display:not(.is-active) &__track span { opacity: 0.55; }

  &__state {
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--fw-muted);
    font-size: 13px;
    font-weight: 600;

    &::before {
      width: 7px;
      height: 7px;
      content: '';
      border-radius: 50%;
      background: var(--fw-green);
      box-shadow: 0 0 0 4px rgba(128, 181, 156, 0.1);
    }

    &.is-due::before { background: var(--fw-gold); box-shadow: 0 0 0 4px rgba(223, 195, 145, 0.1); }
  }

  &__actions,
  &__form {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
    margin-top: 18px;
  }

  &__form {
    width: min(100%, 380px);
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;

    label { color: var(--fw-muted); font-size: 12px; }

    .timer__actions { width: 100%; margin-top: 0; }
    input { width: 116px; }
  }

  &__confirm {
    margin-top: 16px;
    padding: 14px 16px;
    border: 1px solid rgba(223, 195, 145, 0.24);
    border-radius: var(--rtc-radius);
    background: rgba(223, 195, 145, 0.07);

    p { color: var(--fw-muted); }
    .timer__actions { margin-top: 12px; }
  }

  &__dock {
    width: 100%;
    min-height: 56px;
    margin-top: 20px;
  }

  &__today {
    display: flex;
    align-items: center;
    justify-content: space-between;
    width: min(100%, 380px);
    gap: 20px;
    margin-top: auto !important;
    padding-top: 30px;
    color: var(--fw-muted);
    font-size: 12px;

    span { display: inline-flex; align-items: center; gap: 7px; }
    svg { width: 15px; color: var(--fw-accent); }
    strong { color: var(--fw-ink); font: 600 14px var(--rtc-font-mono); }
  }

  &__art {
    position: relative;
    display: grid;
    place-items: center;
    min-width: 0;
    overflow: hidden;
    border-inline-start: 1px solid var(--fw-line);
    background: radial-gradient(circle, #383329, #191916 72%);

    &::before {
      content: '';
      position: absolute;
      inset: 0;
      background: var(--rtc-contours) center;
      opacity: .35;
    }
  }

  &__dial {
    position: relative;
    display: grid;
    place-items: center;
    width: min(69%, 290px);
    aspect-ratio: 1;
    border-radius: 50%;
    background: conic-gradient(var(--fw-accent) calc(var(--focus-progress) * 1turn), var(--fw-line) 0);
    box-shadow: 0 14px 36px rgba(0, 0, 0, .35), 0 0 0 8px #21201c, 0 0 0 9px var(--fw-line);

    &::before {
      position: absolute;
      inset: 3px;
      content: '';
      border-radius: inherit;
      background: radial-gradient(ellipse at 36% 22%, #2d2c26, #151512 80%);
    }
  }

  &__dial-ring {
    position: absolute;
    inset: 6%;
    border-radius: 50%;
    background: repeating-conic-gradient(from -.25deg, var(--rtc-primary-active) 0 .5deg, transparent .5deg 6deg);
    mask-image: radial-gradient(closest-side, transparent 94%, black 95%);

    &--inner {
      background: repeating-conic-gradient(from -.55deg, var(--fw-accent-hover) 0 1.1deg, transparent 1.1deg 30deg);
      mask-image: radial-gradient(closest-side, transparent 87%, black 88%);
    }
  }

  &__dial-center {
    position: relative;
    display: grid;
    place-items: center;
    gap: 12px;
    color: var(--fw-accent);

    strong { font: 400 clamp(36px, 4vw, 56px)/1 var(--rtc-font-display); letter-spacing: -.105em; padding-right: .1em; }
    span { color: var(--fw-muted); font: 500 10px var(--rtc-font-sans); letter-spacing: .24em; }
  }
}

.growth {
  width: min(100%, 380px);
  margin-top: 24px;
  font-size: 12px;
  font-variant-numeric: tabular-nums;
  color: var(--fw-muted);

  &__row { display: flex; align-items: baseline; gap: 8px; flex-wrap: wrap; }
  &__row span:last-child { margin-left: auto; }
  strong { font: 600 21px var(--rtc-font-display); color: var(--fw-accent); }
  &__label { color: var(--fw-ink); }
  &__line { margin: 10px 0; height: 5px; border-radius: 5px; background: var(--fw-line); }
  &__line div { height: 100%; border-radius: inherit; background: linear-gradient(90deg, #aa8a53, #f3dcb3); }
  small { display: block; margin-top: 6px; font-size: 11px; }
  .reward { color: var(--fw-accent); font-weight: 700; }
  @media (prefers-reduced-motion: no-preference) {
    &__line div { transition: width .65s ease-out; }
    strong, .reward { animation: level-in .45s ease-out; }
  }
}
@keyframes level-in {
  from { opacity: 0; transform: translateY(5px); }
  to { opacity: 1; transform: translateY(0); }
}

.world-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 44px;
  padding: 8px 16px;
  border: 1px solid var(--fw-accent);
  border-radius: var(--rtc-radius);
  color: var(--fw-canvas);
  background: var(--fw-accent);
  font: inherit;
  font-weight: 650;
  cursor: pointer;
  white-space: nowrap;
  transition: background 160ms ease, border-color 160ms ease, transform 160ms ease;

  &:hover:not(:disabled) { color: var(--fw-canvas); background: var(--fw-accent-hover); text-decoration: none; transform: translateY(-1px); }
  &--quiet { color: var(--fw-ink); background: transparent; border-color: var(--fw-line); }
  &--quiet:hover:not(:disabled) { color: var(--fw-ink); background: rgba(223, 195, 145, 0.09); }
  &:disabled { opacity: 0.5; cursor: default; }
  &:focus-visible { outline: 2px solid var(--fw-accent); outline-offset: 3px; }
}

.room {
  margin-top: 24px;
  padding: clamp(18px, 2.8vw, 28px);
  border: 1px solid var(--fw-line);
  border-radius: var(--rtc-radius-lg);
  background: var(--fw-surface);
  box-shadow: 0 18px 55px -38px rgba(0, 0, 0, 0.85);

  &__header { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 17px; }
  &__header h2 { font: 500 22px/1.4 var(--rtc-font-display); }
  &__header p { margin: 3px 0 0; color: var(--fw-muted); overflow-wrap: anywhere; }
  &__count {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    flex: none;
    padding: 6px 10px;
    border: 1px solid rgba(128, 181, 156, 0.22);
    border-radius: 999px;
    color: #b8dcc9;
    background: rgba(128, 181, 156, 0.08);
    font-size: 12px;
    font-weight: 650;

    &::before { width: 6px; height: 6px; content: ''; border-radius: 50%; background: var(--fw-green); }
  }
  &__empty { padding: 22px 14px; text-align: center; border-radius: var(--rtc-radius); background: rgba(255, 255, 255, 0.03); color: var(--fw-muted); }
  &__empty svg { display: block; width: 22px; margin: 0 auto 7px; color: var(--fw-accent); }
  &__empty p { margin: 0; }
  &__empty .world-button { margin-top: 10px; }
  &__list { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr)); gap: 10px; padding: 0; margin: 0; list-style: none; }
  &__person { display: grid; grid-template-columns: auto minmax(0, 1fr) auto; align-items: center; gap: 11px; padding: 12px; border: 1px solid rgba(223, 195, 145, 0.16); border-radius: var(--rtc-radius); background: rgba(255, 255, 255, 0.02); }
  &__person-info { overflow-wrap: anywhere; }
  &__person-info h3 { font-size: 14px; }
  &__person-info p { margin: 0; color: var(--fw-muted); font-size: 13px; }
  &__initial { display: grid; place-items: center; width: 40px; height: 40px; border: 1px solid rgba(223, 195, 145, 0.22); border-radius: 10px; color: var(--fw-accent); background: rgba(223, 195, 145, 0.08); font-size: 16px; font-weight: 700; }
  &__time { padding: 5px 8px; border: 1px solid rgba(223, 195, 145, 0.16); border-radius: 7px; color: var(--fw-accent); background: rgba(223, 195, 145, 0.07); font-size: 12px; }
  &__outcome { margin: 12px 0 0; padding: 9px 12px; border-inline-start: 3px solid #9b88b3; border-radius: 5px; background: rgba(155, 136, 179, 0.11); }
  &__outcome.is-completed { border-color: var(--fw-gold); background: rgba(223, 195, 145, 0.11); }
}

.participant-enter-active, .participant-leave-active, .outcome-enter-active, .outcome-leave-active { transition: opacity 180ms, transform 180ms; }
.participant-enter-from, .participant-leave-to, .outcome-enter-from, .outcome-leave-to { opacity: 0; transform: translateY(5px); }
.outcome-enter-from.is-completed { transform: translateY(5px) scale(0.97); }

@media (max-width: 760px) {
  .focus-world { padding: 16px; }
  .timer { grid-template-columns: minmax(0, 1fr); border-radius: var(--rtc-radius); }
  .timer__content { padding: 24px 20px 28px; }
  .timer__art { min-height: 260px; border-inline-start: 0; border-top: 1px solid rgba(223, 195, 145, 0.16); }
  .timer__dial { width: min(56vw, 230px); }
  .room { margin-top: 16px; }
}
</style>
