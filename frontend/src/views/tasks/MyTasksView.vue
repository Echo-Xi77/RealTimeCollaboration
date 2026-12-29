<script setup lang="ts">
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { taskApi } from '@/api'
import FocusTaskLink from '@/components/focus/FocusTaskLink.vue'
import DueTime from '@/components/task/DueTime.vue'
import PriorityMark from '@/components/task/PriorityMark.vue'
import TaskActions from '@/components/task/TaskActions.vue'
import TaskStatusTag from '@/components/task/TaskStatusTag.vue'
import { useWsStore } from '@/stores/ws'
import { TASK_STATUS_LABEL, type MyTaskVO, type TaskStatus } from '@/types'

const ws = useWsStore()

const tasks = ref<MyTaskVO[]>([])
const total = ref(0)
const loading = ref(false)
let taskRequest = 0
const query = reactive<{ status: TaskStatus | ''; pageNum: number; pageSize: number }>({
  status: '',
  pageNum: 1,
  pageSize: 10,
})
const statusOptions = [
  { value: '', label: '全部' },
  ...(['TODO', 'DOING', 'DONE'] as const).map((value) => ({ value, label: TASK_STATUS_LABEL[value] })),
]

async function load() {
  const request = ++taskRequest
  loading.value = true
  try {
    const page = await taskApi.mine({
      status: query.status || undefined,
      pageNum: query.pageNum,
      pageSize: query.pageSize,
    })
    if (request !== taskRequest) return
    tasks.value = page.records
    total.value = page.total
    if (page.records.length === 0 && page.total > 0 && query.pageNum > 1) {
      query.pageNum -= 1
      await load()
    }
  } catch {
    // 错误已由拦截器提示
  } finally {
    if (request === taskRequest) loading.value = false
  }
}

function onFilterChange() {
  query.pageNum = 1
  void load()
}

// 别人给我指派任务、或任务状态变化时自动刷新
const offAssigned = ws.on('TASK_ASSIGNED', () => void load())
const offChanged = ws.on('TASK_STATUS_CHANGED', () => void load())
const offOpen = ws.onOpen((isReconnect) => {
  if (isReconnect) void load()
})

onMounted(load)
onBeforeUnmount(() => {
  taskRequest++
  offAssigned()
  offChanged()
  offOpen()
})
</script>

<template>
  <div class="rtc-page">
    <div class="rtc-heading">
      <h2>我的任务</h2>
      <p>跨项目汇总所有指派给你的任务，未完成的排在前面，最近到期的最先。</p>
    </div>
    <div class="rtc-toolbar">
      <span class="rtc-label">共 {{ total }} 个任务</span>
      <el-radio-group v-model="query.status" @change="onFilterChange">
        <el-radio-button v-for="item in statusOptions" :key="item.value" :value="item.value">
          {{ item.label }}
        </el-radio-button>
      </el-radio-group>
    </div>

    <el-table class="rtc-records" :data="tasks" v-loading="loading" row-key="id" :scrollbar-tabindex="0" empty-text="没有指派给你的任务">
      <el-table-column label="任务" class-name="record-title" min-width="200">
        <template #default="{ row }">
          <span class="title">{{ row.title }}</span>
          <p v-if="row.description" class="desc">{{ row.description }}</p>
        </template>
      </el-table-column>
      <el-table-column label="所属项目" class-name="field-所属项目" min-width="180">
        <template #default="{ row }">
          <RouterLink :to="{ name: 'project-tasks', params: { projectId: row.projectId } }">
            {{ row.projectName }}
          </RouterLink>
          <p class="team">{{ row.teamName }}</p>
        </template>
      </el-table-column>
      <el-table-column label="优先级" class-name="field-优先级" width="78">
        <template #default="{ row }"><PriorityMark :priority="row.priority" /></template>
      </el-table-column>
      <el-table-column label="截止时间" class-name="field-截止时间" width="190">
        <template #default="{ row }"><DueTime :due-time="row.dueTime" :status="row.status" /></template>
      </el-table-column>
      <el-table-column label="状态" class-name="field-状态" width="104">
        <template #default="{ row }"><TaskStatusTag :status="row.status" /></template>
      </el-table-column>
      <el-table-column label="操作" class-name="record-actions" min-width="210" align="right">
        <template #default="{ row }">
          <!-- 这里都是指派给我的任务，所以一定可以改状态 -->
          <TaskActions :task-id="row.id" :status="row.status" :title="row.title" can-change @changed="load" />
          <FocusTaskLink
            v-if="row.status !== 'DONE'"
            :task-id="row.id"
            :title="row.title"
            :team-id="row.teamId"
          />
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-if="total > 0"
      v-model:current-page="query.pageNum"
      v-model:page-size="query.pageSize"
      class="pager"
      :total="total"
      :page-sizes="[10, 20, 50]"
      :pager-count="5"
      layout="total, sizes, prev, pager, next"
      @current-change="load"
      @size-change="onFilterChange"
    />
  </div>
</template>

<style scoped lang="scss">
.title {
  font-weight: 800;
}

.desc,
.team {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--rtc-steel);
  word-break: break-all;
}

.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
