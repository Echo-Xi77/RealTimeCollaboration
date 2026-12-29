<script setup>
import MobileIsland from '../components/MobileIsland.vue'
import { ref } from 'vue'
import { api, currentTeam, choose, usePage } from '../session'
const teams = ref([])
const stats = ref()
const people = ref([])
const { loading, problem, reload } = usePage(async () => {
  const list = await api('/teams/my')
  const team = list.find(t => t.id === currentTeam.value?.id) || list[0]
  if (!team) return { list }
  const query = {teamId:team.id}
  const [data,online] = await Promise.all([api('/stats/team','GET',query),api('/stats/online','GET',query)])
  return { list, team, data, online }
}, ({ list, team, data, online }) => {
  teams.value = list
  stats.value = data
  people.value = online || []
  if (team) choose(team)
}, ['TASK_STATUS_CHANGED','TASK_ASSIGNED','ONLINE_STATUS','FOCUS_STARTED','FOCUS_ENDED'])
function change(e) {
  choose(teams.value[e.detail.value])
  stats.value = null
  reload()
}
function openTeams() { uni.switchTab({url:'/pages/teams'}) }
</script>
<template>
  <view class="page">
    <MobileIsland />
    <view v-if="problem" class="error" @click="reload">{{ problem }} · 点击重试</view>
    <picker v-if="teams.length" :range="teams" range-key="teamName" @change="change">
      <view class="field row between">{{ currentTeam?.teamName }} <text class="gold">切换团队</text></view>
    </picker>
    <button v-else-if="!loading && !problem" @click="openTeams">先创建或加入团队</button>
    <template v-if="stats">
      <view class="card">
        <view class="muted">任务完成率</view>
        <view class="title gold">{{ stats.completionRate }}%</view>
        <progress :percent="stats.completionRate" activeColor="#dfc391" backgroundColor="#403b32"/>
        <view class="row between rule">
          <text>已完成 {{ stats.doneTasks }} / {{ stats.totalTasks }}</text>
          <text>超期 {{ stats.overdueTasks }}</text>
        </view>
      </view>
      <view class="card">
        <view class="heading">近七天完成趋势</view>
        <view class="bars">
          <view class="day" v-for="d in stats.completionTrend" :key="d.date">
            <text>{{ d.taskDone }}</text>
            <view class="bar" :style="{height: (2 + 84 * d.taskDone / Math.max(1,...stats.completionTrend.map(item => item.taskDone))) + 'px'}"/>
            <text class="muted">{{ d.date.slice(5) }}</text>
          </view>
        </view>
      </view>
      <view class="card">
        <view class="heading">在线成员 · {{ people.length }}</view>
        <view v-for="person in people" :key="person.userId" class="row between rule">
          <text>{{ person.nickname }}</text>
          <text class="green">{{ person.taskTitle ? '专注 · ' + person.taskTitle : '在线' }}</text>
        </view>
      </view>
      <view v-if="stats.memberTaskDistribution.length" class="card">
        <view class="heading">成员任务进度</view>
        <view class="row between rule" v-for="m in stats.memberTaskDistribution" :key="m.userId">
          <text>{{ m.nickname }}</text><text>{{ m.done }} / {{ m.total }}</text>
        </view>
      </view>
    </template>
  </view>
</template>
<style scoped>
.bars { margin-top: 16px; display:flex; align-items:flex-end; justify-content:space-between; }
.day { display:flex; flex-direction:column; align-items:center; }
.day .muted { font-size:11px; }
.bar { margin:6px 0; width:14px; background:#dfc391; }
</style>
