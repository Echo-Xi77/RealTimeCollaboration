<script setup>
import MobileIsland from '../components/MobileIsland.vue'
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { api, choose, confirm, go, useAction, usePage } from '../session'
let id
onLoad(params => { id = Number(params.id) })
const team = ref()
const people = ref([])
const projects = ref([])
const membersOpen = ref(false)
const editing = ref(null)
const name = ref('')
const description = ref('')
const manager = computed(() => ['OWNER','MANAGER'].includes(team.value?.level))
const { run, busy, error } = useAction()
const { reload, loading, problem } = usePage(() => Promise.all([
  api('/teams/my'), api('/teams/' + id + '/members'), api('/projects','GET',{ teamId:id }),
]), ([teams, members, list]) => {
  team.value = teams.find(t => t.id === id)
  if (!team.value) throw new Error('团队已不可用')
  choose(team.value)
  people.value = members
  projects.value = list
}, ['ONLINE_STATUS','TASK_STATUS_CHANGED'])
function edit(item = {}) {
  editing.value = item
  name.value = item.projectName || ''
  description.value = item.description || ''
  error.value = ''
  uni.pageScrollTo({ scrollTop:0 })
}
function save() {
  run(async () => {
    if (!name.value.trim()) throw new Error('请填写项目名称')
    const projectId = editing.value.id
    await api(projectId ? '/projects/' + projectId : '/projects', projectId ? 'PUT' : 'POST', {
      teamId:id, projectName:name.value.trim(), description: description.value.trim() || null,
    })
    editing.value = null
    await reload()
  })
}
function archive(item) {
  run(async () => {
    if (!await confirm('归档「' + item.projectName + '」后，将无法再访问它的任务。继续？')) return
    await api('/projects/' + item.id + '/archive','PUT')
    await reload()
  })
}
function copy() { uni.setClipboardData({ data: team.value.inviteCode }) }
</script>
<template>
  <view class="page">
    <MobileIsland />
    <view v-if="problem" class="error" @click="reload">{{ problem }} · 点击重试</view>
    <template v-else-if="team">
      <view class="title">{{ team.teamName }}</view>
      <view class="actions">
        <button @click="membersOpen = !membersOpen">{{ membersOpen ? '返回项目' : '团队成员 · ' + people.length }}</button>
        <button v-if="!membersOpen && manager" class="primary" @click="edit()">创建项目</button>
      </view>
      <view v-if="error" class="error">{{ error }}</view>
      <template v-if="membersOpen">
        <view v-if="team.inviteCode" class="row card between">
          <text class="gold">邀请码 {{ team.inviteCode }}</text>
          <button class="link" @click="copy">复制</button>
        </view>
        <view class="card" v-for="member in people" :key="member.userId">
          <view class="row between">
            <text class="heading">{{ member.nickname }}</text>
            <text :class="member.online ? 'green' : 'muted'">{{ member.online ? '在线' : '离线' }}</text>
          </view>
          <text class="muted">{{ {OWNER:'所有者',MANAGER:'管理员',MEMBER:'成员'}[member.level] }} · @{{ member.username }}</text>
        </view>
      </template>
      <template v-else>
        <view v-if="editing" class="card">
          <input v-model="name" placeholder="项目名称" maxlength="100"/>
          <textarea class="section" v-model="description" placeholder="项目描述（可选）" maxlength="500"/>
          <view class="actions">
            <button :disabled="busy" @click="editing = null">取消</button>
            <button :loading="busy" class="primary" @click="save">保存项目</button>
          </view>
        </view>
        <view v-if="!projects.length && !loading" class="empty">{{ manager ? '创建第一个项目，开始指派任务。' : '等待管理员创建项目。' }}</view>
        <view class="card" v-for="p in projects" :key="p.id">
          <view class="heading">{{ p.projectName }}</view>
          <view v-if="p.description" class="muted">{{ p.description }}</view>
          <view class="section muted">{{ p.done }} / {{ p.total }} 个任务已完成</view>
          <progress :percent="p.total ? p.done / p.total * 100 : 0" activeColor="#dfc391" backgroundColor="#403b32" stroke-width="3"/>
          <view class="actions">
            <button class="primary" @click="go('project?id=' + p.id)">查看任务</button>
            <button v-if="manager" @click="edit(p)">编辑</button>
            <button v-if="manager" class="link" @click="archive(p)">归档</button>
          </view>
        </view>
      </template>
    </template>
  </view>
</template>
