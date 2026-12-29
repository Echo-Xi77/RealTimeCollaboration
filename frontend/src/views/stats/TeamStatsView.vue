<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { projectApi, statsApi } from '@/api'
import { useTeamStore } from '@/stores/team'
import { useWsStore } from '@/stores/ws'
import { formatDuration } from '@/utils/datetime'
import type { LeaderboardVO, OnlineMemberVO, ProjectVO, TeamStatsVO } from '@/types'
import StatsChart from './StatsChart.vue'

const team = useTeamStore()
const ws = useWsStore()
const teamId = computed(() => team.currentTeam?.id ?? null)
const range = ref<[string, string] | null>(null)
const dateFrom = ref('')
const dateTo = ref('')
const projectId = ref<number>()

function applyRange() {
  if (dateFrom.value && dateTo.value && dateFrom.value <= dateTo.value) {
    range.value = [dateFrom.value, dateTo.value]
  }
}

function resetRange() {
  dateFrom.value = ''
  dateTo.value = ''
  range.value = null
}

function retryTeams() {
  void team.fetchTeams().catch(() => undefined)
}

function useData<T>() {
  const data = ref<T>()
  const loading = ref(false)
  const error = ref('')
  let request = 0

  function reset() {
    request++
    data.value = undefined
    loading.value = false
    error.value = ''
  }

  async function load(fetchData: () => Promise<T>) {
    if (loading.value) return
    const id = ++request
    loading.value = true
    try {
      const result = await fetchData()
      if (id === request) {
        data.value = result
        error.value = ''
      }
    } catch (failure) {
      if (id === request) error.value = failure instanceof Error ? failure.message : '加载失败'
    } finally {
      if (id === request) loading.value = false
    }
  }

  onBeforeUnmount(reset)
  return { data, loading, error, load, reset }
}

const summary = useData<TeamStatsVO>()
const projects = useData<ProjectVO[]>()
const ranking = useData<LeaderboardVO[]>()
const presence = useData<OnlineMemberVO[]>()
const { data: stats, loading: statsLoading, error: statsError } = summary
const { data: projectList, loading: projectsLoading, error: projectsError } = projects
const { data: leaders, loading: rankingLoading, error: rankingError } = ranking
const { data: online, loading: onlineLoading, error: onlineError } = presence

function loadStats() {
  const id = teamId.value
  if (id !== null) {
    void summary.load(() => statsApi.team({ teamId: id, dateFrom: range.value?.[0], dateTo: range.value?.[1] }, true))
  }
}

async function loadProjects() {
  const id = teamId.value
  if (id === null) return
  await projects.load(() => projectApi.list(id, true))
  if (teamId.value === id && projectId.value === undefined) projectId.value = projectList.value?.[0]?.id
}

function loadRanking() {
  const id = projectId.value
  if (id !== undefined) void ranking.load(() => statsApi.leaderboard(id, true))
}

let onlineQueued = false
async function loadOnline() {
  const id = teamId.value
  if (id === null) return
  if (onlineLoading.value) {
    onlineQueued = true
    return
  }
  await presence.load(() => statsApi.online(id, true))
  if (teamId.value === id && onlineQueued) {
    onlineQueued = false
    void loadOnline()
  }
}

watch(teamId, () => {
  projectId.value = undefined
  projects.reset()
  ranking.reset()
  presence.reset()
  onlineQueued = false
  void loadProjects()
  void loadOnline()
}, { immediate: true })

watch([teamId, range], () => {
  summary.reset()
  loadStats()
}, { immediate: true })

watch(projectId, () => {
  ranking.reset()
  loadRanking()
})

const stop = [
  ws.on('ONLINE_STATUS', ({ data }) => { if (data.teamId === teamId.value) void loadOnline() }),
  ws.on('FOCUS_STARTED', ({ data }) => { if (data.teamId === teamId.value) void loadOnline() }),
  ws.on('FOCUS_UPDATED', ({ data }) => { if (data.teamId === teamId.value) void loadOnline() }),
  ws.on('FOCUS_ENDED', ({ data }) => {
    if (data.teamId !== teamId.value) return
    void loadOnline()
    loadRanking()
  }),
  ws.onOpen(() => {
    void loadOnline()
    loadStats()
    loadRanking()
  }),
]

function refreshVisible() {
  if (document.visibilityState !== 'visible') return
  loadStats()
  loadRanking()
  if (ws.status !== 'open') void loadOnline()
}

let timer: number | undefined
onMounted(() => {
  timer = window.setInterval(refreshVisible, 5000)
  document.addEventListener('visibilitychange', refreshVisible)
})
onBeforeUnmount(() => {
  window.clearInterval(timer)
  document.removeEventListener('visibilitychange', refreshVisible)
  stop.forEach((unsubscribe) => unsubscribe())
  onlineQueued = false
})

const metrics = computed(() => [
  { label: '完成率', value: stats.value ? `${stats.value.completionRate}%` : '—', ring: stats.value?.completionRate ?? 0 },
  { label: '任务总数', value: stats.value?.totalTasks ?? '—' },
  { label: '已完成', value: stats.value?.doneTasks ?? '—' },
  { label: '超期任务', value: stats.value?.overdueTasks ?? '—', alert: (stats.value?.overdueTasks ?? 0) > 0 },
])

const trend = computed(() => stats.value?.completionTrend ?? [])
const members = computed(() => stats.value?.memberTaskDistribution ?? [])
const shownLeaders = computed(() => leaders.value?.slice(0, 10) ?? [])
const tooltip = { trigger: 'axis' }
const axisLabel = { color: '#c7c1b6' }
const gridLine = { lineStyle: { color: 'rgba(223, 195, 145, 0.1)' } }
const nameAxis = { axisLabel: { ...axisLabel, width: 85, overflow: 'truncate' } }
const trendOption = computed(() => ({
  color: ['#dfc391'], tooltip, animation: false,
  xAxis: { type: 'category', axisLabel, boundaryGap: false, data: trend.value.map(({ date }) => date.slice(5)) },
  yAxis: { type: 'value', axisLabel, minInterval: 1, splitLine: gridLine },
  series: [{
    type: 'line', name: '完成次数', data: trend.value.map(({ taskDone }) => taskDone),
    smooth: 0.25, symbolSize: 7, lineStyle: { width: 3 }, areaStyle: { opacity: 0.12 },
  }],
}))
const memberOption = computed(() => ({
  color: ['#948b7e', '#dfc391'], tooltip, animation: false, legend: { top: 0, icon: 'circle', textStyle: axisLabel },
  grid: { top: 30, bottom: 46, left: 34, right: 16 },
  xAxis: { type: 'category', data: members.value.map(({ nickname }) => nickname),
    axisLabel: { ...axisLabel, width: 76, overflow: 'truncate', rotate: 20 } },
  yAxis: { type: 'value', axisLabel, minInterval: 1, splitLine: gridLine },
  series: [
    { type: 'bar', name: '任务总数', data: members.value.map(({ total }) => total), barMaxWidth: 22, itemStyle: { borderRadius: [6, 6, 0, 0] } },
    { type: 'bar', name: '已完成', data: members.value.map(({ done }) => done), barMaxWidth: 22, itemStyle: { borderRadius: [6, 6, 0, 0] } },
  ],
}))
const rankingOption = computed(() => ({
  color: ['#dfc391'], tooltip: { ...tooltip, valueFormatter: (value: number) => formatDuration(value) }, animation: false,
  grid: { top: 6, bottom: 27, left: 92, right: 24 },
  xAxis: { type: 'value', axisLabel: { ...axisLabel, formatter: (value: number) => formatDuration(value) } },
  yAxis: { type: 'category', inverse: true, ...nameAxis, data: shownLeaders.value.map(({ nickname }) => nickname) },
  series: [{
    type: 'bar', name: '专注时长', data: shownLeaders.value.map(({ focusSec }) => focusSec),
    barMaxWidth: 18, itemStyle: { borderRadius: [0, 6, 6, 0] },
  }],
}))
</script>

<template>
  <div class="rtc-page team-stats">
    <div v-if="!teamId" class="rtc-card rtc-empty" role="status">
      <template v-if="team.loadError">
        <p>{{ team.loadError }}</p><el-button @click="retryTeams">重试</el-button>
      </template>
      <template v-else-if="!team.loaded">正在加载团队…</template>
      <template v-else>加入或创建团队后即可查看统计。<RouterLink to="/teams">前往我的团队</RouterLink></template>
    </div>
    <template v-else>
      <div class="rtc-heading team-stats__name">
        <h2>{{ team.currentTeam?.teamName }}</h2>
        <p>团队任务的完成情况、成员分工和专注时长。</p>
      </div>
      <dl class="team-stats__metrics" :aria-busy="!stats && statsLoading">
        <div
          v-for="metric in metrics"
          :key="metric.label"
          class="rtc-card team-stats__metric"
          :class="{ 'is-alert': metric.alert }"
        >
          <div>
            <dt>{{ metric.label }}</dt>
            <dd>{{ metric.value }}</dd>
          </div>
          <span
            v-if="metric.ring !== undefined"
            class="team-stats__ring"
            :style="{ '--p': metric.ring }"
            aria-hidden="true"
          />
        </div>
      </dl>

      <section class="rtc-card team-stats__panel" aria-labelledby="trend-title">
        <header>
          <div>
            <h2 id="trend-title">任务完成趋势</h2>
            <p>按日期统计任务完成次数。默认最近 7 天。</p>
          </div>
          <form class="team-stats__dates" aria-label="趋势日期范围" @submit.prevent="applyRange">
            <label>开始日期 <input v-model="dateFrom" type="date" :max="dateTo || undefined" required /></label>
            <label>结束日期 <input v-model="dateTo" type="date" :min="dateFrom || undefined" required /></label>
            <el-button native-type="submit" type="primary">应用</el-button>
            <el-button v-if="range" @click="resetRange">恢复默认</el-button>
          </form>
        </header>
        <div v-if="statsError" class="team-stats__state" role="status">
          {{ statsError }} <el-button link type="primary" @click="loadStats">重试</el-button>
        </div>
        <p v-else-if="!stats" class="team-stats__state" role="status">正在加载统计…</p>
        <template v-else>
          <StatsChart :option="trendOption" />
          <details v-if="trend.length">
            <summary>查看趋势数据</summary>
            <dl class="team-stats__data">
              <div v-for="day in trend" :key="day.date"><dt>{{ day.date }}</dt><dd>{{ day.taskDone }} 次</dd></div>
            </dl>
          </details>
        </template>
      </section>

      <div class="team-stats__grid">
        <section class="rtc-card team-stats__panel" aria-labelledby="members-title">
          <header><h2 id="members-title">成员任务量</h2></header>
          <p v-if="statsError" class="team-stats__state" role="status">成员任务量加载失败</p>
          <p v-else-if="!stats || !members.length" class="team-stats__state" role="status">
            {{ statsLoading ? '正在加载任务量…' : '暂无成员任务数据' }}
          </p>
          <template v-else>
            <StatsChart :option="memberOption" />
            <details>
              <summary>查看成员任务数据</summary>
              <dl class="team-stats__data">
                <div v-for="member in members" :key="member.userId">
                  <dt>{{ member.nickname }}</dt><dd>已完成 {{ member.done }} / {{ member.total }}</dd>
                </div>
              </dl>
            </details>
          </template>
        </section>

        <section class="rtc-card team-stats__panel" aria-labelledby="ranking-title">
          <header>
            <h2 id="ranking-title">项目专注排行</h2>
            <el-select v-model="projectId" aria-label="排行项目" placeholder="选择项目" :loading="projectsLoading">
              <el-option v-for="project in projectList" :key="project.id" :label="project.projectName" :value="project.id" />
            </el-select>
          </header>
          <div v-if="projectsError || rankingError" class="team-stats__state" role="status">
            {{ projectsError || rankingError }}
            <el-button link type="primary" @click="projectsError ? loadProjects() : loadRanking()">重试</el-button>
          </div>
          <p v-else-if="!leaders?.length" class="team-stats__state" role="status">
            {{ projectsLoading || rankingLoading ? '正在加载排行…' : projectId ? '该项目暂无已结束的专注' : '团队暂无进行中的项目' }}
          </p>
          <template v-else>
            <StatsChart :option="rankingOption" />
            <details>
              <summary>查看完整排行</summary>
              <ol class="team-stats__rank">
                <li v-for="member in leaders" :key="member.userId">{{ member.nickname }} · {{ formatDuration(member.focusSec) }}</li>
              </ol>
            </details>
          </template>
        </section>
      </div>

      <section class="rtc-card team-stats__panel" aria-labelledby="online-title">
        <header><h2 id="online-title">在线成员 <span v-if="online">（{{ online.length }}）</span></h2></header>
        <div v-if="onlineError" class="team-stats__state" role="status">
          {{ onlineError }} <el-button link type="primary" @click="loadOnline">重试</el-button>
        </div>
        <p v-else-if="!online?.length" class="team-stats__state" role="status">
          {{ onlineLoading ? '正在加载在线成员…' : '暂无在线成员' }}
        </p>
        <ul v-else class="team-stats__online">
          <li v-for="member in online" :key="member.userId">
            <strong>{{ member.nickname }}</strong>
            <span>{{ member.taskTitle ? `专注中 · ${member.taskTitle} · 剩余 ${member.remainMinutes} 分钟` : '在线' }}</span>
          </li>
        </ul>
      </section>
    </template>
  </div>
</template>

<style scoped lang="scss">
.team-stats {
  display: grid;
  gap: 18px;

  &__name { overflow-wrap: anywhere; }
  &__metrics, &__grid { display: grid; gap: 14px; margin: 0; }
  &__metrics { grid-template-columns: repeat(4, minmax(0, 1fr)); }
  &__grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  &__metric { padding: 18px 20px; display: flex; align-items: center; justify-content: space-between; gap: 12px; }
  &__metric dt, header p, &__online span { color: var(--rtc-text-dim); font-family: var(--rtc-font-sans); font-size: 12px; letter-spacing: 0.08em; text-transform: uppercase; }
  &__metric dd { margin: 2px 0 0; font: 400 clamp(24px, 2.8vw, 38px) var(--rtc-font-display); line-height: 1.15; white-space: nowrap; color: var(--rtc-primary); }
  &__metric.is-alert dd { color: var(--rtc-stamp); }
  // 完成率的环形进度，用 conic-gradient 画，不引入图表
  &__ring {
    flex: none; width: 52px; height: 52px; border-radius: 50%;
    background:
      radial-gradient(closest-side, var(--rtc-surface) 74%, transparent 76%),
      conic-gradient(var(--rtc-primary) calc(var(--p) * 1%), rgba(223,195,145,0.1) 0);
  }
  &__panel { min-width: 0; padding: 20px; }
  header { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 8px 14px; margin-bottom: 8px; }
  header h2 { font-family: var(--rtc-font-sans); font-size: 14px; letter-spacing: 0.08em; text-transform: uppercase; color: var(--rtc-primary); }
  header p { margin: 2px 0 0; font-size: 12px; color: var(--rtc-text-dim); }
  header :deep(.el-select) { width: 150px; max-width: 100%; }
  &__dates {
    display: flex; align-items: flex-end; flex-wrap: wrap; gap: 8px;
    label { display: grid; gap: 3px; color: var(--rtc-text-dim); font-family: var(--rtc-font-sans); font-size: 12px; letter-spacing: 0.06em; }
    input {
      color-scheme: dark;
      min-height: 32px; min-width: 0; font: inherit; padding: 3px 10px;
      color: var(--rtc-text); background: rgba(0,0,0,0.3); border: var(--rtc-border-strong); border-radius: 0;
    }
    :deep(.el-button + .el-button) { margin-left: 0; }
  }
  &__state { padding: 23px 0; margin: 0; color: var(--rtc-text-dim); font-family: var(--rtc-font-sans); font-size: 12px; }
  details { border-top: var(--rtc-border); padding-top: 8px; }
  summary { cursor: pointer; color: var(--rtc-primary); }
  &__data, &__online { margin: 8px 0 0; padding: 0; }
  &__data div, &__online li {
    display: flex; justify-content: space-between; flex-wrap: wrap; gap: 4px 14px;
    border-top: var(--rtc-border); padding: 6px 0; overflow-wrap: anywhere;
  }
  &__data dd { margin: 0; }
  &__rank { padding-inline-start: 24px; overflow-wrap: anywhere; }

  @media (max-width: 850px) { &__grid { grid-template-columns: minmax(0, 1fr); } }
  @media (max-width: 540px) {
    & { padding: 14px 12px; }
    &__metrics { grid-template-columns: repeat(2, minmax(0, 1fr)); }
    &__panel { padding: 12px; }
  }
}
</style>
