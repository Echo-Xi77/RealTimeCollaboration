<script setup>
import MobileIsland from '../components/MobileIsland.vue'
import BootScreen from '../components/BootScreen.vue'
import { ref } from 'vue'
import { api, account, go, online, choose, usePage, useAction } from '../session'
import { bootVisible, bootDuration, finishBoot } from '../boot'
const list = ref([])
const mode = ref('')
const input = ref('')
const { loading, problem, reload } = usePage(() => api('/teams/my'), teams => {
  list.value = teams
})
const { busy, error, run } = useAction()
function open(team) {
  choose(team)
  go('team?id=' + team.id)
}
function show(type) {
  mode.value = type
  input.value = ''
  error.value = ''
}
function submit() {
  run(async () => {
    const value = input.value.trim()
    if (!value) throw new Error('请先填写' + mode.value)
    const team = mode.value === '邀请码'
      ? await api('/teams/join', 'POST', { inviteCode: value })
      : await api('/teams', 'POST', { teamName: value })
    show('')
    open(team)
  })
}
</script>
<template>
  <view class="page">
    <BootScreen v-if="bootVisible" :duration="bootDuration" @skip="finishBoot" />
    <MobileIsland />
    <view class="row between">
      <view class="grow">
        <view class="title">{{ account?.nickname }}</view>
        <text class="muted" :class="{ green: online }">{{ online ? '实时连接正常' : '正在连接' }}</text>
      </view>
      <button class="link" @click="go('profile')">账号设置</button>
    </view>
    <view class="actions">
      <button class="grow primary" @click="show('团队名称')">创建团队</button>
      <button class="grow" @click="show('邀请码')">凭邀请码加入</button>
    </view>
    <button class="section" @click="go('chat')">团队聊天</button>
    <view v-if="mode" class="card">
      <input v-model="input" :placeholder="mode" :maxlength="mode === '邀请码' ? 6 : 50" @confirm="submit"/>
      <view class="error" v-if="error">{{ error }}</view>
      <view class="actions"><button :disabled="busy" @click="show('')">取消</button><button class="primary" :loading="busy" @click="submit">确认</button></view>
    </view>
    <view v-if="problem" class="error" @click="reload">{{ problem }} · 点击重试</view>
    <view class="empty" v-else-if="!loading && !list.length">创建团队，或向团队所有者索取邀请码。</view>
    <view v-for="team in list" :key="team.id" class="card" @click="open(team)">
      <view class="heading">{{ team.teamName }}</view>
      <view class="row between rule">
        <text class="muted">{{ { OWNER:'所有者', MANAGER:'管理员', MEMBER:'成员' }[team.level] }}</text>
        <button class="link">查看项目 ›</button>
      </view>
    </view>
  </view>
</template>
