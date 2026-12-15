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
          PROJECTS / {{ projects.length }} ACTIVE · TASKS {{ summary.done }}/{{ summary.total }}
        </p>
        <el-button v-if="isManager" type="primary" :icon="Plus" @click="openCreate">创建项目</el-button>
      </div>

      <div v-loading="loading">
        <div v-if="!loading && projects.length === 0" class="rtc-card rtc-empty">
          <p>该团队还没有进行中的项目。</p>
          <p v-if="isManager">点右上角「创建项目」开始。</p>
          <p v-else>项目由团队所有者或管理员创建。</p>
        </div>

        <div v-else class="grid">
          <article v-for="project in projects" :key="project.id" class="rtc-card project">
            <header>
              <p class="rtc-label">PROJECT NO. {{ String(project.id).padStart(4, '0') }}</p>
            </header>
            <h3>{{ project.projectName }}</h3>
            <p class="project__desc">{{ project.description || '暂无描述' }}</p>
            <div class="project__progress">
              <el-progress :percentage="percent(project)" :stroke-width="8" :show-text="false" />
              <span class="mono">{{ project.done }}/{{ project.total }} 已完成</span>
            </div>
            <footer>
              <el-button
                size="small"
                type="primary"
                @click="$router.push({ name: 'project-tasks', params: { projectId: project.id } })"
              >查看任务</el-button>
              <template v-if="isManager">
                <el-button size="small" @click="openEdit(project)">编辑</el-button>
                <el-button size="small" type="danger" plain @click="archive(project)">归档</el-button>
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
  grid-template-columns: repeat(auto-fill, minmax(min(300px, 100%), 1fr));
  gap: 20px;
}

.project {
  padding: 18px 20px;
  display: grid;
  gap: 10px;
  align-content: start;

  h3 {
    font-size: 18px;
    word-break: break-all;
  }

  &__desc {
    margin: 0;
    min-height: 3.2em;
    color: var(--rtc-ink-2);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    word-break: break-all;
  }

  &__progress {
    display: grid;
    gap: 4px;
    font-size: 12px;
    color: var(--rtc-steel);
  }

  footer {
    margin-top: 6px;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  footer :deep(.el-button + .el-button) { margin-left: 0; }
}
</style>
