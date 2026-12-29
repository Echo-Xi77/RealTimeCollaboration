<script setup>
import MobileIsland from '../components/MobileIsland.vue'
import { computed, ref, onMounted } from 'vue'
import { api, account, confirm, go, useAction, usePage } from '../session'
const props = defineProps({ projectId: Number })
const project = ref()
const members = ref([])
const manager = ref(false)
const tasks = ref([])
const total = ref(0)
const page = ref(1)
const filter = ref('')
const mine = ref(false)
const labels = { '':'全部', TODO:'待办', DOING:'进行中', DONE:'已完成' }
const size = 10
const pages = computed(() => Math.ceil(total.value / size))
const { busy, error, run } = useAction()
const { problem, loading, reload } = usePage(async () => {
  const query = { pageNum: page.value, pageSize:size }
  if (filter.value) query.status = filter.value
  if (!props.projectId) return { result: await api('/tasks/mine','GET',query) }
  query.projectId = props.projectId
  if (mine.value) query.mine = true
  const [item, result] = await Promise.all([api('/projects/' + props.projectId),api('/tasks','GET',query)])
  const people = await api('/teams/' + item.teamId + '/members')
  return { item, result, people }
}, ({ item, result, people }) => {
  if (item) {
    project.value = item
    members.value = people
    manager.value = people.some(m => m.userId === account.value.userId && m.level !== 'MEMBER')
  }
  total.value = result.total
  tasks.value = result.records
  if (page.value > Math.max(1, pages.value)) turn(Math.max(1, pages.value))
}, ['TASK_ASSIGNED','TASK_STATUS_CHANGED'])
onMounted(reload)
function turn(value) {
  page.value = value
  reload()
  uni.pageScrollTo({ scrollTop: 0 })
}
function canEdit(t) { return manager.value || t.assigneeId === account.value?.userId }
function assignee(t) { return members.value.find(m => m.userId === t.assigneeId)?.nickname || '原成员' }
function move(t,status) {
  run(async () => {
    if (status === 'DONE' && !await confirm('完成「' + t.title + '」？完成后无法重新打开。')) return
    await api('/tasks/' + t.id + '/status','PUT',{ status })
    await reload()
  })
}
function edit(task) {
  uni.navigateTo({ url:'/pages/edit?id=' + props.projectId, success(res) {
    res.eventChannel.emit('edit', { task, members:members.value })
  } })
}
function focus(t) {
  uni.setStorageSync('rtc.focusTask.' + account.value.userId, {id:t.id, title:t.title})
  uni.switchTab({url:'/pages/focus'})
}
</script>
<template>
  <view class="page">
    <MobileIsland />
    <view v-if="project" class="row between">
      <view class="grow">
        <view class="title">{{ project.projectName }}</view>
        <text class="muted">完成 {{ project.done }} / {{ project.total }}</text>
      </view>
      <button class="primary" v-if="manager" @click="edit(null)">新建任务</button>
    </view>
    <view class="row section">
      <button v-for="(name,code) in labels" :key="code" class="grow filter" :class="{primary:filter === code}" @click="filter = code; turn(1)">{{ name }}</button>
    </view>
    <view class="row between">
      <text class="muted">共 {{ total }} 个任务</text>
      <button v-if="projectId" class="link" @click="mine = !mine; turn(1)">{{ mine ? '显示所有人' : '只看我的' }}</button>
    </view>
    <view class="error" v-if="error">{{ error }}</view>
    <view class="error" v-if="problem" @click="reload">{{ problem }} · 点击重试</view>
    <view class="empty" v-else-if="!tasks.length && !loading">{{ filter || mine ? '当前筛选没有结果' : '暂无任务' }}</view>
    <view class="card" v-for="t in tasks" :key="t.id">
      <view class="row between">
        <view class="heading grow">{{ t.title }}</view>
        <text class="pill">{{ labels[t.status] }}</text>
      </view>
      <view v-if="t.description" class="muted">{{ t.description }}</view>
      <view v-if="projectId" class="muted rule">负责人 · {{ assignee(t) }}</view>
      <button v-else class="link" @click="go('project?id=' + t.projectId)">{{ t.teamName }} / {{ t.projectName }} ›</button>
      <view class="muted">{{ ['','低','中','高'][t.priority] }}优先级 · {{ t.dueTime ? t.dueTime.slice(0,16).replace('T',' ') + ' 截止' : '未设截止时间' }}</view>
      <view class="actions" v-if="canEdit(t)">
        <button v-if="t.status === 'TODO'" class="primary" :disabled="busy" @click="move(t,'DOING')">开始</button>
        <button v-if="t.status === 'DOING'" class="primary" :disabled="busy" @click="move(t,'DONE')">完成</button>
        <button v-if="t.status === 'DOING'" :disabled="busy" @click="move(t,'TODO')">退回待办</button>
        <button v-if="projectId" @click="edit(t)">编辑</button>
        <button class="link" v-if="t.assigneeId === account?.userId && t.status !== 'DONE'" @click="focus(t)">专注</button>
      </view>
    </view>
    <view class="actions between" v-if="pages > 1">
      <button :disabled="page <= 1" @click="turn(page-1)">上一页</button>
      <text>{{ page }} / {{ pages }}</text>
      <button :disabled="page >= pages" @click="turn(page+1)">下一页</button>
    </view>
  </view>
</template>
<style scoped>
.filter { padding: 10px 0; }
</style>
