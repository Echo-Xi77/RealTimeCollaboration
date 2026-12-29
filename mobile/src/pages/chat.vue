<script setup>
import MobileIsland from '../components/MobileIsland.vue'
import { ref, nextTick } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { api, account, go, useAction, usePage } from '../session'

const teamId = ref(0)
const roomId = ref(0)
const groups = ref([])
const messages = ref([])
const draft = ref('')
const title = ref('')
const bottom = ref('')
const showCreate = ref(false)
const createTeamId = ref(0)
const contacts = ref([])
const createGroup = ref(false)
const groupName = ref('')
const selectedUser = ref(0)
const selectedUsers = ref([])
const { run, busy, error } = useAction()

onLoad(params => {
  teamId.value = Number(params.team)
  roomId.value = Number(params.room)
})

async function fetchChat() {
  const teams = await api('/teams/my')
  if (roomId.value) {
    const team = teams.find(item => item.id === teamId.value)
    if (!team) throw new Error('无法访问该团队')
    const rooms = await api('/teams/' + team.id + '/chat/conversations')
    const room = rooms.find(item => item.id === roomId.value)
    if (!room) throw new Error('无法访问该会话')
    title.value = team.teamName + ' · ' + room.name
    return api('/chat/conversations/' + room.id + '/messages')
  }
  return Promise.all(teams.map(async team => ({
    id: team.id,
    name: team.teamName,
    rooms: await api('/teams/' + team.id + '/chat/conversations'),
  })))
}

const { reload, loading, problem } = usePage(fetchChat, data => {
  if (!roomId.value) {
    groups.value = data
    return
  }
  messages.value = data
  const last = data[data.length - 1]
  if (last) {
    nextTick(() => { bottom.value = 'msg-' + last.id })
    api('/chat/conversations/' + roomId.value + '/read?messageId=' + last.id, 'POST')
      .catch(e => { error.value = e.message })
  }
}, ['CHAT_MESSAGE', 'CHAT_READ'])

function send() {
  const content = draft.value.trim()
  if (!content) return
  run(async () => {
    await api('/chat/conversations/' + roomId.value + '/messages', 'POST', { content })
    if (draft.value.trim() === content) draft.value = ''
    await reload()
  })
}

async function openCreate(teamId) {
  try {
    const members = await api('/teams/' + teamId + '/members')
    contacts.value = members.filter(item => item.userId !== account.value?.userId)
    createTeamId.value = teamId
    createGroup.value = false
    groupName.value = ''
    selectedUser.value = 0
    selectedUsers.value = []
    showCreate.value = true
  } catch (e) { error.value = e.message }
}

async function createRoom() {
  if (!createTeamId.value || busy.value) return
  if (createGroup.value && (!groupName.value.trim() || !selectedUsers.value.length)) return
  if (!createGroup.value && !selectedUser.value) return
  run(async () => {
    const room = createGroup.value
      ? await api('/teams/' + createTeamId.value + '/chat/groups', 'POST', { name: groupName.value.trim(), userIds: selectedUsers.value })
      : await api('/teams/' + createTeamId.value + '/chat/direct', 'POST', { userId: selectedUser.value })
    showCreate.value = false
    uni.redirectTo({ url: '/pages/chat?team=' + createTeamId.value + '&room=' + room.id })
  })
}
</script>
<template>
  <view class="page">
    <MobileIsland />
    <view v-if="problem" class="error" @click="reload">{{ problem }} · 点击重试</view>
    <view v-else-if="roomId">
      <view class="heading">{{ title }}</view>
      <scroll-view scroll-y class="history" :scroll-into-view="bottom">
        <view v-for="row in messages" :key="row.id" :id="'msg-' + row.id"
          :class="{ mine: row.senderId === account?.userId }">
          <view class="muted">{{ row.senderName }} · {{ row.createTime.slice(5,16).replace('T',' ') }}</view>
          <text class="bubble">{{ row.content }}</text>
        </view>
      </scroll-view>
      <view v-if="error" class="error">{{ error }}</view>
      <view class="row">
        <input v-model="draft" class="grow" maxlength="4000" placeholder="输入消息" confirm-type="send" @confirm="send" />
        <button class="primary" :disabled="busy || !draft.trim()" @click="send">发送</button>
      </view>
    </view>
    <view v-else>
      <view v-if="!loading && !groups.length" class="empty">请先创建或加入团队</view>
      <view v-for="team in groups" :key="team.id" class="card">
        <view class="row between"><text class="gold">{{ team.name }}</text><button class="link" @click="openCreate(team.id)">新建</button></view>
        <view v-if="!team.rooms.length" class="muted">暂无会话</view>
        <view v-for="room in team.rooms" :key="room.id" class="rule"
          @click="go('chat?team=' + team.id + '&room=' + room.id)">
          <view class="row between">
            <text>{{ room.name }}</text>
            <text v-if="room.unreadCount" class="pill">{{ room.unreadCount }}</text>
          </view>
          <view class="muted">{{ room.lastMessage || '还没有消息' }}</view>
        </view>
      </view>
    </view>
    <view v-if="showCreate" class="modal" @click.self="showCreate = false">
      <view class="dialog">
        <view class="row between"><text class="gold">新建团队聊天</text><button class="link" @click="showCreate = false">关闭</button></view>
        <view class="row tabs"><button :class="{ active: !createGroup }" @click="createGroup = false">私聊</button><button :class="{ active: createGroup }" @click="createGroup = true">群聊</button></view>
        <input v-if="createGroup" v-model="groupName" placeholder="群聊名称" />
        <picker v-if="!createGroup" :range="contacts" range-key="nickname" @change="selectedUser = contacts[$event.detail.value]?.userId || 0"><view class="picker">{{ contacts.find(item => item.userId === selectedUser)?.nickname || '选择队友' }}</view></picker>
        <checkbox-group v-else @change="selectedUsers = $event.detail.value.map(Number)"><label v-for="member in contacts" :key="member.userId" class="member"><checkbox :value="String(member.userId)" />{{ member.nickname }}</label></checkbox-group>
        <button class="primary" :disabled="busy" @click="createRoom">{{ createGroup ? '创建群聊' : '发起私聊' }}</button>
      </view>
    </view>
  </view>
</template>

<style scoped>
.history { height: calc(100vh - 270px); margin: 16px 0; }
.mine { text-align: right; }
.bubble { display: inline-block; max-width: 85%; padding: 8px 12px; margin: 4px 0 14px; border-radius: 14px; background: #242420; text-align: left; white-space: pre-wrap; }
.mine .bubble { background: #342e24; color: #f4e5c9; }
.modal { position: fixed; inset: 0; background: rgba(0,0,0,.62); display: grid; place-items: center; z-index: 10; }
.dialog { width: min(88vw, 420px); background: #1d1d1a; border: 1px solid #51472f; border-radius: 16px; padding: 18px; display: grid; gap: 14px; }
.tabs { border-bottom: 1px solid #3b382f; }
.tabs button { padding: 8px 14px; color: #aaa; }
.tabs .active { color: #dfc391; border-bottom: 2px solid #dfc391; }
.picker, input { background: #141412; border: 1px solid #51472f; border-radius: 8px; padding: 11px; color: #f3f0e8; }
.member { display: block; padding: 8px 0; }
</style>

