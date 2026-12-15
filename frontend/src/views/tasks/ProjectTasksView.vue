<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { taskApi } from '@/api'
import FocusTaskLink from '@/components/focus/FocusTaskLink.vue'
import DueTime from '@/components/task/DueTime.vue'
import PriorityMark from '@/components/task/PriorityMark.vue'
import TaskActions from '@/components/task/TaskActions.vue'
import TaskFormDialog from '@/components/task/TaskFormDialog.vue'
import TaskStatusTag from '@/components/task/TaskStatusTag.vue'
import LevelTag from '@/components/LevelTag.vue'
import { useProjectContext } from '@/composables/useProjectContext'
import { useAuthStore } from '@/stores/auth'
import { useWsStore } from '@/stores/ws'
import { TASK_STATUS_LABEL, type TaskStatus, type TaskVO } from '@/types'

const auth = useAuthStore()
const ws = useWsStore()
const { projectId, project, members, state, level, isManager, memberName, init, loadProject } = useProjectContext()

const tasks = ref<TaskVO[]>([])
const total = ref(0)
const loading = ref(false)
let taskRequest = 0
let startRequest = 0
const query = reactive<{ status: TaskStatus | ''; mine: boolean; pageNum: number; pageSize: number }>({
  status: '',
  mine: false,
  pageNum: 1,
  pageSize: 10,
})

const formOpen = ref(false)
const editing = ref<TaskVO | null>(null)
const selfId = computed(() => auth.info?.userId ?? null)
const statusOptions = [{ value: '', label: '全部' }, ...(['TODO', 'DOING', 'DONE'] as const).map((value) => ({ value, label: TASK_STATUS_LABEL[value] }))]

// 指派人本人或 OWNER/MANAGER 才能改状态、编辑
const canAct = (task: TaskVO) => isManager.value || task.assigneeId === selfId.value

async function loadTasks() {
  if (state.value !== 'ready') return
  const request = ++taskRequest
  loading.value = true
  try {
    const page = await taskApi.list({
      projectId: projectId.value,
      mine: query.mine || undefined,
      status: query.status || undefined,
      pageNum: query.pageNum,
      pageSize: query.pageSize,
    })
    if (request !== taskRequest) return
    tasks.value = page.records
    total.value = page.total
    // 删除最后一页的最后一条后会落到空页，回退一页
    if (page.records.length === 0 && page.total > 0 && query.pageNum > 1) {
      query.pageNum -= 1
      await loadTasks()
    }
  } catch {
    // 错误已由拦截器提示
  } finally {
    if (request === taskRequest) loading.value = false
  }
}

async function refresh() {
  await Promise.all([loadTasks(), loadProject().catch(() => undefined)])
}

async function start() {
  const request = ++startRequest
  taskRequest++
  tasks.value = []
  total.value = 0
  loading.value = false
  query.pageNum = 1
  await init()
  if (request === startRequest) await loadTasks()
}

function onFilterChange() {
  query.pageNum = 1
  void loadTasks()
}

function openCreate() {
  editing.value = null
  formOpen.value = true
}

function openEdit(task: TaskVO) {
  editing.value = task
  formOpen.value = true
}

// 任务被指派或状态变化时（含别人操作），当前列表自动刷新
const offAssigned = ws.on('TASK_ASSIGNED', () => void refresh())
const offChanged = ws.on('TASK_STATUS_CHANGED', () => void refresh())
const offOpen = ws.onOpen((isReconnect) => {
  if (isReconnect) void refresh()
})

onMounted(start)
watch(projectId, start)
onBeforeUnmount(() => {
  startRequest++
  taskRequest++
  offAssigned()
  offChanged()
  offOpen()
})
</script>

<template>
  <div class="rtc-page">
    <div v-if="state === 'unavailable'" class="rtc-card rtc-empty">
      <p>项目不存在、已归档，或你不是该团队成员。</p>
      <RouterLink :to="{ name: 'teams' }">返回我的团队</RouterLink>
    </div>

    <template v-else-if="state === 'ready' && project">
      <header class="head">
        <RouterLink :to="{ name: 'projects', params: { teamId: project.teamId } }" class="rtc-label back">
          ← PROJECTS
        </RouterLink>
        <div class="head__title">
          <h2>{{ project.projectName }}</h2>
          <LevelTag v-if="level" :level="level" />
        </div>
        <p v-if="project.description" class="head__desc">{{ project.description }}</p>
        <p class="rtc-label">TASKS {{ project.done }}/{{ project.total }} DONE</p>
      </header>

      <div class="rtc-toolbar">
        <div class="filters">
          <el-radio-group v-model="query.status" size="default" @change="onFilterChange">
            <el-radio-button v-for="item in statusOptions" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio-button>
          </el-radio-group>
          <el-switch v-model="query.mine" active-text="只看我的" @change="onFilterChange" />
        </div>
        <el-button v-if="isManager" type="primary" :icon="Plus" @click="openCreate">新建任务</el-button>
      </div>

      <el-table :data="tasks" v-loading="loading" row-key="id" :scrollbar-tabindex="0" empty-text="没有符合条件的任务">
        <el-table-column label="任务" min-width="260">
          <template #default="{ row }">
            <span class="title">{{ row.title }}</span>
            <p v-if="row.description" class="desc">{{ row.description }}</p>
          </template>
        </el-table-column>
        <el-table-column label="指派人" width="150">
          <template #default="{ row }">{{ memberName(row.assigneeId) }}</template>
        </el-table-column>
        <el-table-column label="优先级" width="90">
          <template #default="{ row }"><PriorityMark :priority="row.priority" /></template>
        </el-table-column>
        <el-table-column label="截止时间" width="200">
          <template #default="{ row }"><DueTime :due-time="row.dueTime" :status="row.status" /></template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><TaskStatusTag :status="row.status" /></template>
        </el-table-column>
        <el-table-column label="操作" width="224" align="right">
          <template #default="{ row }">
            <TaskActions
              :task-id="row.id"
              :status="row.status"
              :title="row.title"
              :can-change="canAct(row as TaskVO)"
              @changed="refresh"
            />
            <el-button v-if="canAct(row as TaskVO)" link @click="openEdit(row as TaskVO)">编辑</el-button>
            <FocusTaskLink
              v-if="row.assigneeId === selfId && row.status !== 'DONE'"
              :task-id="row.id"
              :title="row.title"
              :team-id="project.teamId"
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
        layout="total, sizes, prev, pager, next"
        @current-change="loadTasks"
        @size-change="onFilterChange"
      />

      <TaskFormDialog
        v-model="formOpen"
        :project-id="project.id"
        :members="members"
        :task="editing"
        :self-id="selfId"
        @saved="refresh"
      />
    </template>
  </div>
</template>

<style scoped lang="scss">
.head {
  margin-bottom: 20px;

  .back {
    display: inline-block;
    margin-bottom: 8px;
    color: var(--rtc-steel);
  }

  &__title {
    display: flex;
    align-items: center;
    gap: 12px;

    h2 {
      font-size: 26px;
      word-break: break-all;
    }
  }

  &__desc {
    margin: 8px 0;
    color: var(--rtc-ink-2);
    white-space: pre-wrap;
    word-break: break-all;
  }
}

.filters {
  display: flex;
  align-items: center;
  gap: 20px;
}

.title {
  font-weight: 600;
}

.desc {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--rtc-steel);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  word-break: break-all;
}

.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
