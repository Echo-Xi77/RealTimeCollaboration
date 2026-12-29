<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, ChatDotRound, Plus } from '@element-plus/icons-vue'
import { chatApi, teamApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { useTeamStore } from '@/stores/team'
import { useWsStore } from '@/stores/ws'
import { ApiError, type ChatConversationVO, type ChatMessageVO, type TeamMemberVO } from '@/types'

const route = useRoute()
const router = useRouter()
const teams = useTeamStore()
const auth = useAuthStore()
const ws = useWsStore()
const filter = ref(0)
const rooms = ref<Record<number, ChatConversationVO[]>>({})
const failed = ref<Record<number, boolean>>({})
const groups = computed(() => teams.teams.filter(team => !filter.value || filter.value === team.id))
const active = ref<ChatConversationVO>()
const activeTeam = computed(() => teams.teams.find(team => team.id === active.value?.teamId))
const messages = ref<ChatMessageVO[]>([])
const drafts = ref<Record<number, string>>({})
const feed = ref<HTMLElement>()
const sending = ref(false)
const loading = ref(false)
const older = ref(false)
const historyError = ref(false)
const revisions = new Map<number, number>()
let selection = 0

async function refresh(teamId: number) {
  const version = (revisions.get(teamId) ?? 0) + 1
  revisions.set(teamId, version)
  try {
    const list = await chatApi.conversations(teamId)
    if (revisions.get(teamId) !== version) return
    rooms.value[teamId] = list
    failed.value[teamId] = false
    if (active.value?.teamId === teamId) {
      const current = list.find(item => item.id === active.value?.id)
      if (current) active.value = current
      else close()
    }
  } catch (error) {
    if (revisions.get(teamId) !== version) return
    failed.value[teamId] = true
    if (error instanceof ApiError && error.code === 403) {
      delete rooms.value[teamId]
      if (active.value?.teamId === teamId) close()
    }
  }
}

function unread(teamId: number) {
  return rooms.value[teamId]?.reduce((total, room) => total + room.unreadCount, 0) ?? 0
}

function close() {
  if (route.query.room) void router.replace({ name: 'chat' })
  clearThread()
}

function clearThread() {
  selection++
  active.value = undefined
  messages.value = []
}

function select(room: ChatConversationVO) {
  if (Number(route.query.room) !== room.id) {
    void router.replace({ name: 'chat', query: { team: room.teamId, room: room.id } })
  }
  clearThread()
  active.value = room
  older.value = false
  void load()
}

async function markRead() {
  const last = messages.value.at(-1)
  if (!last || document.hidden || last.conversationId !== active.value?.id) return
  try {
    await chatApi.read(last.conversationId, last.id)
    if (active.value?.id === last.conversationId && messages.value.at(-1)?.id === last.id) {
      active.value.unreadCount = 0
    }
  } catch {
    // 切回窗口或重连时重新同步已读位置。
  }
}

function merge(rows: ChatMessageVO[]) {
  const byId = new Map(messages.value.map(item => [item.id, item]))
  for (const item of rows) byId.set(item.id, item)
  messages.value = Array.from(byId.values()).sort((a, b) => a.id - b.id)
}

async function load(previous = false) {
  const room = active.value
  if (!room) return
  const version = selection
  const before = previous ? messages.value[0]?.id : undefined
  const height = feed.value?.scrollHeight ?? 0
  const nearEnd = !feed.value || height - feed.value.scrollTop - feed.value.clientHeight < 80
  loading.value = true
  historyError.value = false
  try {
    const lastSeen = messages.value.at(-1)?.id
    const rows = await chatApi.messages(room.id, before)
    // 离线期间可能积累多页消息，先补齐中间的缺口再推进已读位置。
    if (!previous && lastSeen) {
      let page = rows.slice()
      while (page.length === 50 && page[0].id > lastSeen && version === selection) {
        page = await chatApi.messages(room.id, page[0].id)
        rows.unshift(...page)
      }
    }
    if (version !== selection) return
    if (previous || !messages.value.length) older.value = rows.length === 50
    merge(rows)
    await nextTick()
    if (version !== selection || !feed.value) return
    if (previous) feed.value.scrollTop += feed.value.scrollHeight - height
    else if (nearEnd) {
      feed.value.scrollTop = feed.value.scrollHeight
      void markRead()
    }
  } catch (error) {
    if (version !== selection) return
    if (error instanceof ApiError && error.code === 403) close()
    else historyError.value = true
  } finally {
    if (version === selection) loading.value = false
  }
}

function atBottom() {
  const el = feed.value
  if (el && el.scrollHeight - el.scrollTop - el.clientHeight < 8) void markRead()
}

async function send() {
  const room = active.value
  if (!room || sending.value) return
  const content = drafts.value[room.id]?.trim()
  if (!content) return
  sending.value = true
  try {
    const row = await chatApi.send(room.id, content)
    if (drafts.value[room.id]?.trim() === content) drafts.value[room.id] = ''
    if (room.id === active.value?.id) {
      merge([row])
      await nextTick()
      if (feed.value && active.value?.id === room.id) feed.value.scrollTop = feed.value.scrollHeight
    }
    void refresh(room.teamId)
  } catch {
    // 请求失败时保留对应会话的草稿。
  } finally {
    sending.value = false
  }
}

const target = ref<number>()
const contacts = ref<TeamMemberVO[]>([])
const group = ref(false)
const name = ref('')
const selected = ref<number[]>([])
const dialog = ref(false)
const creating = ref(false)
let contactRequest = 0

async function start(teamId: number) {
  const request = ++contactRequest
  try {
    const members = await teamApi.members(teamId)
    if (request !== contactRequest) return
    contacts.value = members.filter(member => member.userId !== auth.info?.userId)
    target.value = teamId
    group.value = false
    selected.value = []
    name.value = ''
    dialog.value = true
  } catch {
    void refresh(teamId)
  }
}

async function create() {
  const teamId = target.value
  if (!teamId || !selected.value.length || creating.value) return
  creating.value = true
  try {
    const room = group.value
      ? await chatApi.group(teamId, { name: name.value.trim(), userIds: selected.value })
      : await chatApi.direct(teamId, { userId: selected.value[0] })
    dialog.value = false
    select(room)
    void refresh(teamId)
  } catch {
    // 接口错误由统一拦截器展示，用户可以调整选择后重试。
  } finally {
    creating.value = false
  }
}

function sync() {
  if (document.hidden) return
  for (const team of teams.teams) void refresh(team.id)
  if (active.value) void load()
}

// 从顶部消息进入时，等对应团队的会话列表通过权限校验后再打开。
watch(() => [route.query.team, route.query.room], () => {
  const teamId = Number(route.query.team)
  if (!route.query.room) {
    clearThread()
    return
  }
  if (active.value?.id === Number(route.query.room)) return
  clearThread()
  if (filter.value && filter.value !== teamId) filter.value = teamId
  if (teams.levelIn(teamId)) void refresh(teamId)
}, { immediate: true })

watch(() => rooms.value[Number(route.query.team)], list => {
  const room = list?.find(item => item.id === Number(route.query.room))
  if (room && active.value?.id !== room.id) select(room)
})

watch(() => teams.teams, sync, { immediate: true })
const offOpen = ws.onOpen(sync)
const offRead = ws.on('CHAT_READ', ({ data }) => void refresh(data.teamId))
const offMessage = ws.on('CHAT_MESSAGE', ({ data }) => {
  void refresh(data.teamId)
  if (active.value?.id === data.conversationId && active.value.teamId === data.teamId) void load()
})
document.addEventListener('visibilitychange', sync)
onBeforeUnmount(() => {
  selection++
  contactRequest++
  revisions.clear()
  offOpen()
  offRead()
  offMessage()
  document.removeEventListener('visibilitychange', sync)
})
</script>

<template>
  <section class="chat rtc-card" :class="{ opened: active }" aria-label="团队聊天">
    <aside>
      <header>
        <h2>团队聊天</h2>
        <select v-model="filter" aria-label="筛选团队" @change="close">
          <option :value="0">全部团队</option>
          <option v-for="team in teams.teams" :key="team.id" :value="team.id">{{ team.teamName }}{{ unread(team.id) ? ' · ' + unread(team.id) : '' }}</option>
        </select>
      </header>
      <p v-if="teams.loadError" class="hint"><button @click="teams.fetchTeams()">重新加载团队</button></p>
      <p v-else-if="!teams.loaded" class="hint">加载中…</p>
      <p v-else-if="!groups.length" class="hint"><RouterLink to="/teams">创建或加入团队</RouterLink></p>
      <section v-for="team in groups" :key="team.id" class="team">
        <div class="line">
          <strong>{{ team.teamName }}</strong>
          <b v-if="unread(team.id)">{{ unread(team.id) }}</b>
          <button class="new" :aria-label="'在' + team.teamName + '新建会话'" @click="start(team.id)">
            <Plus /> 新建
          </button>
        </div>
        <button v-if="failed[team.id]" class="hint" @click="refresh(team.id)">加载失败，点击重试</button>
        <p v-else-if="!rooms[team.id]?.length" class="hint">{{ rooms[team.id] ? '暂无会话' : '加载中…' }}</p>
        <button v-for="room in rooms[team.id]" :key="room.id" class="room"
          :class="{ current: active?.id === room.id }" @click="select(room)">
          <span class="avatar">{{ room.type === 'GROUP' ? '群' : room.name?.slice(0, 1) }}</span>
          <span class="summary">
            <strong>{{ room.name }}</strong>
            <small>{{ room.lastMessage || '还没有消息' }}</small>
          </span>
          <b v-if="room.unreadCount">{{ room.unreadCount }}</b>
        </button>
      </section>
    </aside>
    <section v-if="active" class="thread">
      <header>
        <button class="back" aria-label="返回会话" @click="close"><ArrowLeft /></button>
        <div>
          <small>{{ activeTeam?.teamName }} · {{ active.type === 'GROUP' ? active.memberCount + ' 人群聊' : '私聊' }}</small>
          <h2>{{ active.name }}</h2>
        </div>
      </header>
      <div ref="feed" class="feed" role="log" @scroll="atBottom">
        <button v-if="historyError" @click="load()">重新加载</button>
        <button v-else-if="older" :disabled="loading" @click="load(true)">查看更早消息</button>
        <p v-if="!messages.length && !historyError" class="hint">{{ loading ? '加载中…' : '发送第一条消息吧' }}</p>
        <article v-for="row in messages" :key="row.id" :class="{ mine: row.senderId === auth.info?.userId }">
          <small>{{ row.senderName }} · {{ row.createTime.slice(5, 16).replace('T', ' ') }}</small>
          <p>{{ row.content }}</p>
        </article>
      </div>
      <form @submit.prevent="send">
        <input :key="active.id" v-model="drafts[active.id]" maxlength="4000" placeholder="输入消息" aria-label="输入消息" />
        <el-button native-type="submit" type="primary" :loading="sending" :disabled="!drafts[active.id]?.trim()">发送</el-button>
      </form>
    </section>
    <div v-else class="empty"><ChatDotRound />选择会话，或在团队旁点击「新建」</div>
    <el-dialog v-model="dialog" append-to-body width="min(420px, 92vw)"
      :title="teams.teams.find(t => t.id === target)?.teamName + ' · 新建会话'">
      <el-radio-group v-model="group" @change="selected = []">
        <el-radio-button :value="false">私聊</el-radio-button>
        <el-radio-button :value="true">群聊</el-radio-button>
      </el-radio-group>
      <p v-if="!contacts.length" class="hint">暂无其他队友，请先邀请成员加入团队。</p>
      <div v-else class="options">
        <el-input v-if="group" v-model="name" maxlength="100" placeholder="群聊名称" />
        <el-select :key="String(group)" filterable :multiple="group" :multiple-limit="100"
          :model-value="group ? selected : selected[0]" placeholder="选择队友"
          @update:model-value="selected = group ? $event : [$event]">
          <el-option v-for="member in contacts" :key="member.userId"
            :label="member.nickname + ' @' + member.username" :value="member.userId" />
        </el-select>
      </div>
      <template #footer>
        <el-button type="primary" :loading="creating" :disabled="!selected.length || (group && !name.trim())" @click="create">
          {{ group ? '创建群聊' : '发起私聊' }}
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
.chat {
  display: grid;
  grid-template-columns: clamp(260px, 28%, 350px) minmax(0, 1fr);
  height: calc(100% - 40px);
  margin: 20px;
  overflow: hidden;
  color: var(--rtc-text);
}
aside, .feed { overflow: auto; min-height: 0; }
aside { border-right: var(--rtc-border); }
header, .line, .room, .new, form { display: flex; align-items: center; gap: 12px; }
header, form { padding: 16px 20px; }
header { border-bottom: var(--rtc-border); min-height: 80px; }
aside header { position: sticky; top: 0; background: var(--rtc-surface); }
h2 { margin: 0; font-size: 17px; overflow-wrap: anywhere; }
select, input { font: inherit; color: inherit; background: var(--rtc-bg); border: var(--rtc-border); padding: 9px; border-radius: var(--rtc-radius); }
select { max-width: 55%; margin-left: auto; font-size: 13px; }
button { background: transparent; border: 0; color: inherit; cursor: pointer; font: inherit; }
button:hover, .current { color: var(--rtc-primary); background: var(--rtc-primary-soft); }
.team { padding: 10px; border-bottom: var(--rtc-border); }
.line { justify-content: space-between; padding-left: 10px; }
.new { gap: 4px; min-height: 44px; flex: none; color: var(--rtc-primary); font-size: 13px; }
svg { width: 17px; }
.room { width: 100%; padding: 12px 10px; text-align: left; border-radius: var(--rtc-radius); }
.avatar, b { display: grid; place-items: center; background: var(--rtc-primary-soft); color: var(--rtc-primary); }
.avatar { width: 38px; height: 38px; border-radius: 50%; flex: none; }
b { margin-left: auto; border-radius: 12px; padding: 2px 7px; background: var(--rtc-primary); color: var(--rtc-bg); font-size: 12px; }
.summary { min-width: 0; }
strong, .room small { display: block; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
small, .hint, .empty { color: var(--rtc-text-dim); font-size: 13px; overflow-wrap: anywhere; }
.hint { padding: 14px; }
.empty { display: grid; place-content: center; justify-items: center; gap: 16px; }
.empty svg { width: 42px; color: var(--rtc-primary); }
.thread { display: grid; grid-template-rows: auto minmax(0, 1fr) auto; min-height: 0; }
.back { display: none; }
.feed { padding: 16px 22px; overflow-anchor: none; }
.feed button { display: block; margin: auto; color: var(--rtc-primary); }
article { margin: 0 0 16px; display: grid; justify-items: start; }
article p { margin: 5px 0 0; padding: 10px 14px; max-width: 82%; background: var(--rtc-bg); border: var(--rtc-border); border-radius: 0 12px 12px; overflow-wrap: anywhere; white-space: pre-wrap; }
.mine { justify-items: end; }
.mine p { background: var(--rtc-primary-soft); border-radius: 12px 0 12px 12px; }
form { border-top: var(--rtc-border); }
input { flex: 1; min-width: 0; }
.options { margin-top: 18px; display: grid; gap: 14px; }
@media (max-width: 700px) {
  .chat { grid-template-columns: minmax(0, 1fr); height: 100%; margin: 0; }
  .opened aside, .empty { display: none; }
  .back { display: grid; place-items: center; width: 44px; height: 44px; }
  header, form, .feed { padding: 12px; }
  input { font-size: 16px; }
}
</style>
