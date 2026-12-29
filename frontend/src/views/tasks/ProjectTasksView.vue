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
const hasActiveFilters = computed(() => query.mine || query.status !== '')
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

function clearFilters() {
  query.status = ''
  query.mine = false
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
        <RouterLink :to="{ name: 'projects', params: { teamId: project.teamId } }" class="back">
          ← 项目列表
        </RouterLink>
        <div class="head__title">
          <h2>{{ project.projectName }}</h2>
          <LevelTag v-if="level" :level="level" />
        </div>
        <p v-if="project.description" class="head__desc">{{ project.description }}</p>
        <div class="head__progress">
          <div
            class="bar"
            :class="{ 'bar--done': project.total > 0 && project.done === project.total }"
            role="progressbar"
            :aria-valuenow="project.total ? Math.round((project.done * 100) / project.total) : 0"
            aria-valuemin="0"
            aria-valuemax="100"
            :aria-label="`${project.projectName} 完成进度`"
          >
            <i :style="{ width: (project.total ? (project.done * 100) / project.total : 0) + '%' }" />
          </div>
          <span>{{ project.done }}/{{ project.total }} 个任务已完成</span>
        </div>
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
        <div class="toolbar-actions">
          <el-button
            v-if="hasActiveFilters && tasks.length > 0"
            link
            type="primary"
            @click="clearFilters"
          >清除筛选</el-button>
          <el-button v-if="isManager" type="primary" :icon="Plus" @click="openCreate">新建任务</el-button>
        </div>
      </div>

      <el-table class="rtc-records" :data="tasks" v-loading="loading" row-key="id" :scrollbar-tabindex="0">
        <template #empty>
          <div class="task-empty">
            <p class="task-empty__title">{{ hasActiveFilters ? '没有符合条件的任务' : '这个项目还没有任务' }}</p>
            <p v-if="hasActiveFilters" class="task-empty__hint">试试调整状态或关闭「只看我的」筛选。</p>
            <p v-else-if="isManager" class="task-empty__hint">创建任务并指派负责人，团队就能开始协作。</p>
            <p v-else class="task-empty__hint">请联系团队所有者或管理员添加任务。</p>
            <div class="task-empty__actions">
              <el-button v-if="hasActiveFilters" link type="primary" @click="clearFilters">清除筛选</el-button>
              <el-button v-else-if="isManager" type="primary" :icon="Plus" @click="openCreate">创建第一个任务</el-button>
            </div>
          </div>
        </template>
        <el-table-column label="任务" class-name="record-title" min-width="180">
          <template #default="{ row }">
            <span class="title">{{ row.title }}</span>
            <p v-if="row.description" class="desc">{{ row.description }}</p>
          </template>
        </el-table-column>
        <el-table-column label="指派人" class-name="field-指派人" width="140">
          <template #default="{ row }">{{ memberName(row.assigneeId) }}</template>
        </el-table-column>
        <el-table-column label="优先级" class-name="field-优先级" width="78">
          <template #default="{ row }"><PriorityMark :priority="row.priority" /></template>
        </el-table-column>
        <el-table-column label="截止时间" class-name="field-截止时间" width="200">
          <template #default="{ row }"><DueTime :due-time="row.dueTime" :status="row.status" /></template>
        </el-table-column>
        <el-table-column label="状态" class-name="field-状态" width="104">
          <template #default="{ row }"><TaskStatusTag :status="row.status" /></template>
        </el-table-column>
        <el-table-column label="操作" class-name="record-actions" min-width="236" align="right">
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
        :pager-count="5"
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
.task-empty {
  padding: 20px 16px;

  &__title {
    margin: 0;
    color: var(--rtc-text);
    font-size: 14px;
    font-weight: 600;
  }

  &__hint {
    margin: 8px 0 0;
    color: var(--rtc-text-dim);
    font-size: 13px;
  }

  &__actions {
    margin-top: 12px;
  }
}

.head {
  margin-bottom: 20px;

  .back {
    display: inline-block;
    margin-bottom: 10px;
    color: var(--rtc-steel);
    font-size: 13px;
  }

  &__title {
    display: flex;
    align-items: center;
    gap: 12px;

    h2 {
      font-size: 30px;
      letter-spacing: -0.01em;
      word-break: break-all;
    }
  }

  &__progress {
    display: flex;
    align-items: center;
    gap: 12px;
    max-width: 420px;
    font-size: 13px;
    color: var(--rtc-steel);

    span {
      flex: none;
    }
  }

  .bar {
    flex: 1;
    height: 3px;
    border-radius: 0;
    background: rgba(223, 195, 145, 0.12);
    overflow: hidden;

    i {
      display: block;
      height: 100%;
      background: var(--rtc-primary);
    }

    &--done i {
      background: var(--rtc-olive);
    }
  }

  &__desc {
    margin: 8px 0;
    color: var(--rtc-text-dim);
    white-space: pre-wrap;
    word-break: break-all;
  }
}

.filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px 20px;

  :deep(.el-switch__label) {
    white-space: nowrap;
  }
}

.toolbar-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}

.title {
  font-family: var(--rtc-font-mono);
  font-weight: 700;
  color: var(--rtc-text);
  letter-spacing: 0.02em;
}

:deep(.el-table .cell) {
  word-break: normal;
}

.desc {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--rtc-text-dim);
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
