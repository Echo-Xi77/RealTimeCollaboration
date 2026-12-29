<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { projectApi } from '@/api'
import ProjectFormDialog from '@/components/project/ProjectFormDialog.vue'
import TeamHeader from '@/components/team/TeamHeader.vue'
import { useTeamContext } from '@/composables/useTeamContext'
import type { ProjectVO } from '@/types'

const { teamId, team, isManager, ready, notMember, ensureTeams } = useTeamContext()

const projects = ref<ProjectVO[]>([])
const loading = ref(false)
let listRequest = 0
const formOpen = ref(false)
const editing = ref<ProjectVO | null>(null)

const percent = (project: ProjectVO) =>
  project.total === 0 ? 0 : Math.round((project.done * 100) / project.total)

const summary = computed(() => {
  const total = projects.value.reduce((sum, p) => sum + p.total, 0)
  const done = projects.value.reduce((sum, p) => sum + p.done, 0)
  return { total, done }
})

async function load() {
  if (!team.value) return
  const request = ++listRequest
  const id = teamId.value
  loading.value = true
  try {
    const list = await projectApi.list(id)
    if (request !== listRequest || id !== teamId.value) return
    projects.value = list
  } catch {
    // 错误已由拦截器提示
  } finally {
    if (request === listRequest) loading.value = false
  }
}

async function init() {
  listRequest++
  loading.value = false
  projects.value = []
  await ensureTeams()
  await load()
}

function openCreate() {
  editing.value = null
  formOpen.value = true
}

function openEdit(project: ProjectVO) {
  editing.value = project
  formOpen.value = true
}

async function archive(project: ProjectVO) {
  try {
    await ElMessageBox.confirm(
      `归档「${project.projectName}」后，项目和其中的 ${project.total} 个任务将不再显示，且无法恢复。确定归档？`,
      '归档项目',
      { type: 'warning', confirmButtonText: '归档', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await projectApi.archive(project.id)
    ElMessage.success('项目已归档')
    await load()
  } catch {
    // 错误已由拦截器提示
  }
}

onMounted(init)
watch(teamId, init)
onBeforeUnmount(() => { listRequest++ })
</script>

<template>
  <div class="rtc-page">
    <div v-if="notMember" class="rtc-card rtc-empty">
      <p>你不是该团队的成员，或团队不存在。</p>
      <RouterLink :to="{ name: 'teams' }">返回我的团队</RouterLink>
    </div>

    <template v-else-if="ready && team">
      <TeamHeader :team-id="teamId" active="projects" />

      <div class="rtc-toolbar">
        <p class="rtc-label">
          {{ projects.length }} 个进行中的项目，共完成 {{ summary.done }} / {{ summary.total }} 个任务
        </p>
        <el-button v-if="isManager" type="primary" :icon="Plus" @click="openCreate">创建项目</el-button>
      </div>

      <div v-loading="loading">
        <div v-if="!loading && projects.length === 0" class="rtc-card rtc-empty">
          <p><strong>团队还没有进行中的项目</strong></p>
          <p v-if="isManager">创建项目后，就可以添加任务、指派成员并跟踪进度。</p>
          <p v-else>请联系团队所有者或管理员创建项目，项目建立后即可在这里查看任务与进度。</p>
        </div>

        <div v-else class="grid">
          <article v-for="project in projects" :key="project.id" class="rtc-card project">
            <h3>{{ project.projectName }}</h3>
            <p class="project__desc">{{ project.description || '暂无描述' }}</p>
            <div class="project__progress">
              <div
                class="bar"
                :class="{ 'bar--done': project.total > 0 && project.done === project.total }"
                role="progressbar"
                :aria-valuenow="percent(project)"
                aria-valuemin="0"
                aria-valuemax="100"
                :aria-label="`${project.projectName} 完成进度`"
              >
                <i :style="{ width: percent(project) + '%' }" />
              </div>
              <span>{{ project.done }}/{{ project.total }} 个任务已完成</span>
            </div>
            <footer>
              <el-button
                type="primary"
                @click="$router.push({ name: 'project-tasks', params: { projectId: project.id } })"
              >查看任务</el-button>
              <template v-if="isManager">
                <el-button @click="openEdit(project)">编辑</el-button>
                <el-button type="danger" plain @click="archive(project)">归档</el-button>
              </template>
            </footer>
          </article>
        </div>
      </div>

      <ProjectFormDialog v-model="formOpen" :team-id="teamId" :project="editing" @saved="load" />
    </template>
  </div>
</template>

<style scoped lang="scss">
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(320px, 100%), 1fr));
  gap: 20px;
}

.project {
  padding: 20px;
  display: grid;
  gap: 10px;
  align-content: start;

  h3 {
    font-family: var(--rtc-font-sans);
    font-size: 18px;
    letter-spacing: 0.02em;
    overflow-wrap: anywhere;
    color: var(--rtc-text);
  }

  &__desc {
    margin: 0;
    min-height: 2.4em;
    font-size: 13px;
    color: var(--rtc-text-dim);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    word-break: break-all;
  }

  &__progress {
    display: grid;
    gap: 6px;
    font-family: var(--rtc-font-mono);
    font-size: 12px;
    color: var(--rtc-text-dim);
  }

  // 进度条：浅金轨道
  .bar {
    height: 3px;
    border-radius: 0;
    background: rgba(223, 195, 145, 0.1);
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

  footer {
    margin-top: 4px;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  footer :deep(.el-button + .el-button) {
    margin-left: 0;
  }
}
</style>
