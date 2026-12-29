<script setup>
import MobileIsland from '../components/MobileIsland.vue'
import { computed, ref } from 'vue'
import { onShow, onHide, onUnload } from '@dcloudio/uni-app'
import { api, account, confirm, remainingSeconds, updateClock, useAction, usePage } from '../session'
const active = ref()
const selected = ref()
const minutes = ref('25')
const now = ref(Date.now())
const growth = ref()
const today = ref(0)
let timer
function stop() { clearInterval(timer) }
onShow(() => {
  stop()
  if (account.value) selected.value = uni.getStorageSync('rtc.focusTask.' + account.value.userId)
  now.value = Date.now()
  timer = setInterval(() => { now.value = Date.now() },1000)
})
onHide(stop)
onUnload(stop)
const { run, busy, error } = useAction()
const { problem, loading, reload } = usePage(() => api('/focus/my'), data => {
  active.value = data.ongoing
  updateClock(data.ongoing)
  growth.value = data.progress
  today.value = data.todayTotalSec
}, ['FOCUS_STARTED','FOCUS_UPDATED','FOCUS_ENDED'])
const remaining = computed(() => {
  const record = active.value
  if (!record) return Number(minutes.value || 0) * 60
  return remainingSeconds(record, now.value)
})
const display = computed(() => String(Math.floor(remaining.value / 60)).padStart(2,'0') + ':' + String(remaining.value % 60).padStart(2,'0'))
function start() {
  run(async () => {
    const planMinutes = Number(minutes.value)
    if (!Number.isInteger(planMinutes) || planMinutes < 1 || planMinutes > 1440) throw new Error('时长应为 1 至 1440 分钟')
    await api('/focus/start','POST',{taskId:selected.value.id,planMinutes})
    await reload()
  })
}
function finish(isCompleted) {
  run(async () => {
    const focusId = active.value.id
    if (!await confirm(isCompleted ? '记录为完整专注？' : '确认中断本次专注？')) return
    const previous = growth.value
    await api('/focus/finish','POST',{focusId,isCompleted})
    await reload()
    const next = growth.value
    if (previous && next && next.totalXp > previous.totalXp) {
      const promotion = next.level > previous.level ? '升级至 Lv.' + next.level + ' · ' : ''
      uni.showToast({ title: promotion + '+' + (next.totalXp - previous.totalXp) + ' XP', icon: 'none' })
    }
  })
}
function tasks() { uni.switchTab({url:'/pages/tasks'}) }
</script>
<template>
  <view class="page">
    <MobileIsland />
    <view class="row between"><text class="title">专注</text><text class="muted">今日累计 {{ Math.floor(today/60) }} 分钟</text></view>
    <view class="dial">{{ display }}</view>
    <view class="card growth" v-if="growth">
      <view class="row between">
        <text class="gold heading" :key="growth.level">Lv. {{ growth.level }} · 专注等级</text>
        <text class="muted">{{ growth.currentXp }} / {{ growth.requiredXp }} XP</text>
      </view>
      <view class="track"><view :style="{ width: 100 * growth.currentXp / growth.requiredXp + '%' }"></view></view>
      <view class="row between muted">
        <text>累计 {{ growth.totalXp }} XP</text>
        <text>距下一级还需 {{ growth.requiredXp - growth.currentXp }} XP</text>
      </view>
      <view class="hint">每分钟 1 XP，结束后结算，最多计入计划时长</view>
    </view>
    <view v-if="problem" class="error" @click="reload">{{ problem }} · 点击重试</view>
    <view v-if="error" class="error">{{ error }}</view>
    <view class="card" v-if="active">
      <view class="heading">{{ active.taskTitle }}</view>
      <text class="muted">{{ remaining ? '专注中' : '计时结束，请确认本次结果' }}</text>
      <view class="actions">
        <button :disabled="busy" @click="finish(0)">中断</button>
        <button class="primary grow" :disabled="busy" @click="finish(1)">完成专注</button>
      </view>
    </view>
    <view class="card" v-else-if="!loading && !problem">
      <template v-if="selected">
        <view class="heading">{{ selected.title }}</view>
        <view class="label">计划时长（分钟）</view>
        <input type="number" v-model="minutes" maxlength="4"/>
        <button class="primary section" :loading="busy" @click="start">开始专注</button>
      </template>
      <button class="link" @click="tasks">{{ selected ? '更换任务' : '从我的任务中选择专注任务' }}</button>
    </view>
  </view>
</template>
<style scoped>
.track { margin: 12px 0; height: 5px; background: #38352f; border-radius: 5px; }
.track view { height: 100%; border-radius: inherit; background: linear-gradient(90deg, #aa8a53, #f3dcb3); }
.hint { margin-top: 6px; font-size: 11px; color: #bcb7ac; }
@media (prefers-reduced-motion: no-preference) {
  .track view { transition: width .65s ease-out; }
  .growth .heading { animation: level-in .45s ease-out; }
}
@keyframes level-in { from { opacity: 0; transform: translateY(5px); } to { opacity: 1; transform: translateY(0); } }
.dial { width: 64vw; height: 64vw; max-width: 275px; max-height: 275px; display:flex; margin: 36px auto; align-items:center; justify-content:center; border-radius: 50%; border: 3px solid #dfc391; box-shadow: 0 0 0 8px #2f2a22; background: radial-gradient(circle at 35% 20%,#353128,#171714); color: #dfc391; font-size: 44px; font-variant-numeric: tabular-nums; }
</style>
