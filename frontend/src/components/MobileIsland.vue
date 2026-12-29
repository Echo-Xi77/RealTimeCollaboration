<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Close } from '@element-plus/icons-vue'
import { chatApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { useFocusStore } from '@/stores/focus'
import { useTeamStore } from '@/stores/team'
import { useWsStore } from '@/stores/ws'
import type { ChatMessageVO } from '@/types'
import { formatClock } from '@/utils/datetime'

const focus = useFocusStore()
const teams = useTeamStore()
const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const ws = useWsStore()
const notice = ref<ChatMessageVO>()
const resting = ref(false)
const latest = new Map<number, number>()
let timeout: number | undefined
let restTimeout: number | undefined
let generation = 0
let shown = 0
let hiddenCount = 0
const originalTitle = document.title

function requestDesktopNotifications() {
  if ('Notification' in window && Notification.permission === 'default') void Notification.requestPermission()
}

function notifyInBackground(row: ChatMessageVO, teamName: string) {
  if ('Notification' in window && Notification.permission === 'granted') {
    const item = new Notification(`${row.senderName} · ${teamName}`, {
      body: row.content,
      tag: `rtc-chat-${row.conversationId}`,
      icon: '/favicon.ico',
    })
    item.onclick = () => {
      window.focus()
      void router.push({ name: 'chat', query: { team: row.teamId, room: row.conversationId } })
      item.close()
    }
    return
  }
  hiddenCount += 1
  document.title = `(${hiddenCount}) 新消息 · RTC`
}

function dismiss() {
  generation++
  window.clearTimeout(timeout)
  notice.value = undefined
  resting.value = true
  window.clearTimeout(restTimeout)
  restTimeout = window.setTimeout(() => { resting.value = false }, 480)
}

const offMessage = ws.on('CHAT_MESSAGE', async ({ data }) => {
  const { teamId, conversationId } = data
  if (!teams.levelIn(teamId)) return
  if (route.name === 'chat' && Number(route.query.room) === conversationId) return
  const current = generation
  try {
    const [row] = await chatApi.latest(conversationId)
    if (!row || current !== generation || document.hidden || !teams.levelIn(teamId)) return
    if (row.teamId !== teamId || row.conversationId !== conversationId) return
    if (row.id <= (latest.get(conversationId) ?? 0)) return
    latest.set(conversationId, row.id)
    if (row.senderId === auth.info?.userId || row.id <= shown) return
    shown = row.id
    if (document.hidden) {
      notifyInBackground(row, teams.teams.find(team => team.id === row.teamId)?.teamName || '团队聊天')
      return
    }
    resting.value = false
    window.clearTimeout(restTimeout)
    notice.value = row
    window.clearTimeout(timeout)
    timeout = window.setTimeout(dismiss, 4500)
  } catch {
    // 成员权限可能已变更，无法读取时隐藏正文。
    if (notice.value?.conversationId === conversationId) dismiss()
  }
})

function open() {
  requestDesktopNotifications()
  const message = notice.value
  dismiss()
  if (message) {
    void router.push({ name: 'chat', query: { team: message.teamId, room: message.conversationId } })
  } else if (focus.active) {
    void router.push({ name: 'focus-world' })
  }
}

watch(() => route.fullPath, dismiss)
function onVisibilityChange() {
  if (!document.hidden) {
    hiddenCount = 0
    document.title = originalTitle
    dismiss()
  }
}
document.addEventListener('visibilitychange', onVisibilityChange)
onBeforeUnmount(() => {
  dismiss()
  offMessage()
  document.removeEventListener('visibilitychange', onVisibilityChange)
})
</script>

<template>
  <div class="island-slot" :class="{ reserved: focus.active }">
    <Transition name="pop">
      <div v-if="notice || focus.active || resting" class="island" :class="{ expanded: notice }">
        <button class="island-body" type="button" @click="open"
          :aria-label="notice ? '打开来自' + notice.senderName + '的消息' : '打开专注计时器'">
          <Transition name="reveal">
            <span v-if="notice" :key="notice.id" class="preview" role="status">
              <span class="avatar">{{ notice.senderName.slice(0, 1) }}</span>
              <span class="copy">
                <span class="sender">{{ notice.senderName }}</span>
                <span class="team">{{ teams.teams.find(team => team.id === notice?.teamId)?.teamName }}</span>
                <span class="excerpt">{{ notice.content }}</span>
              </span>
            </span>
            <span v-else key="timer" class="clock" :class="{ due: !focus.remainingSec }">
              <i></i>{{ focus.remainingSec ? '专注中' : '时间到' }}
              <strong>{{ formatClock(focus.remainingSec) }}</strong>
            </span>
          </Transition>
        </button>
        <button v-if="notice" type="button" aria-label="收起消息" class="dismiss" @click="dismiss">
          <Close />
        </button>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.island-slot {
  position: relative;
  z-index: 30;
  flex: none;
  height: 0;
  display: flex;
  justify-content: center;
  pointer-events: none;
}
.reserved { height: 50px; }
.island {
  position: absolute;
  top: 4px;
  width: 168px;
  height: 42px;
  overflow: hidden;
  pointer-events: auto;
  border: 1px solid #34352f;
  border-radius: 24px;
  background: #060706;
  color: #faf6ed;
  transform-origin: center top;
  box-shadow: 0 4px 14px #0003;
  transition: width .4s cubic-bezier(.22,1.2,.36,1), height .36s cubic-bezier(.22,1.2,.36,1),
    border-radius .32s, box-shadow .32s, opacity .2s, transform .32s;
}
.expanded {
  width: min(410px, calc(100% - 20px));
  height: 82px;
  border-radius: 30px;
  box-shadow: 0 14px 36px #0009;
}
button {
  position: absolute;
  inset: 0;
  background: transparent;
  color: inherit;
  cursor: pointer;
  border: 0;
  font: inherit;
  padding: 0;
  text-align: left;
  -webkit-tap-highlight-color: transparent;
}
button:focus-visible { outline-offset: -4px; border-radius: inherit; }
button:active { opacity: .76; }
.clock, .preview {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  white-space: nowrap;
}
.clock { justify-content: center; gap: 10px; font-size: 12px; }
.clock strong { color: var(--rtc-primary); font: 700 16px/1 var(--rtc-font-mono); font-variant-numeric: tabular-nums; }
.clock i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #9fcba5;
  animation: breathe 2.8s ease-in-out infinite;
}
.due i { background: var(--rtc-primary); animation: none; }
.preview { gap: 12px; padding: 0 46px 0 16px; }
.avatar {
  display: grid;
  place-items: center;
  flex: none;
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: linear-gradient(135deg, #f6e6c3, #caa873);
  color: #211c13;
  font-weight: 700;
}
.copy { display: grid; grid-template-columns: minmax(0, max-content) minmax(0, 1fr); gap: 5px 9px; flex: 1; min-width: 0; }
.copy span { overflow: hidden; text-overflow: ellipsis; }
.sender { font-weight: 700; font-size: 14px; max-width: 26vw; }
.team { align-self: center; color: var(--rtc-primary); font-size: 12px; }
.excerpt { grid-column: 1 / -1; color: #cfcec9; font-size: 13px; }
.dismiss { inset: 0 3px 0 auto; width: 44px; display: grid; place-items: center; color: #c3beb4; }
.dismiss svg { width: 16px; }
.pop-enter-from, .pop-leave-to { transform: translateY(-6px) scale(.68, .52); opacity: 0; }
.reveal-enter-active { transition: opacity .18s .1s, transform .28s .08s; }
.reveal-leave-active { transition: opacity .1s; }
.reveal-enter-from { opacity: 0; transform: translateY(5px) scale(.96); }
.reveal-leave-to { opacity: 0; }
@keyframes breathe {
  0%, 100% { box-shadow: 0 0 0 2px #9fcba51a; }
  50% { box-shadow: 0 0 0 5px #9fcba52b; }
}
@media (prefers-reduced-motion: reduce) {
  .island, .clock, .preview, .clock i { transition: none; animation: none; }
}
</style>

