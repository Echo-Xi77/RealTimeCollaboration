<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Plus, Connection } from '@element-plus/icons-vue'
import CreateTeamDialog from '@/components/team/CreateTeamDialog.vue'
import JoinTeamDialog from '@/components/team/JoinTeamDialog.vue'
import LevelTag from '@/components/LevelTag.vue'
import { useTeamStore } from '@/stores/team'
import type { TeamVO } from '@/types'

const router = useRouter()
const teamStore = useTeamStore()

const loading = ref(false)
const createOpen = ref(false)
const joinOpen = ref(false)

async function load() {
  loading.value = true
  try {
    await teamStore.fetchTeams()
  } catch {
    // 错误已由拦截器提示
  } finally {
    loading.value = false
  }
}

onMounted(load)

function openTeam(teamId: number, name: 'team-detail' | 'projects') {
  teamStore.setCurrent(teamId)
  void router.push({ name, params: { teamId } })
}

/** 新建或加入后：刷新列表并设为当前团队，直接进入项目协作入口 */
async function onEntered(team: TeamVO) {
  await load()
  openTeam(team.id, 'projects')
}
</script>

<template>
  <div class="rtc-page" v-loading="loading && !teamStore.loaded">
    <div class="top">
      <div class="rtc-heading">
        <h2>我的团队</h2>
        <p v-if="teamStore.teams.length">你加入了 {{ teamStore.teams.length }} 个团队，点进去管理成员或查看项目。</p>
        <p v-else>团队是任务和专注的共同空间。</p>
      </div>
      <div class="actions">
        <el-button :icon="Connection" @click="joinOpen = true">凭邀请码加入</el-button>
        <el-button type="primary" :icon="Plus" @click="createOpen = true">创建团队</el-button>
      </div>
    </div>

    <div v-if="teamStore.loaded && teamStore.teams.length === 0" class="rtc-card rtc-empty">
      <p><strong>你还没有加入任何团队</strong></p>
      <p>创建一个新团队，或向团队所有者要一个邀请码加入。</p>
    </div>

    <div v-else class="grid">
      <article
        v-for="team in teamStore.teams"
        :key="team.id"
        class="rtc-card team"
        :class="{ 'team--current': team.id === teamStore.currentTeamId }"
      >
        <div class="team__top">
          <span class="team__badge" :class="`team__badge--${team.id % 4}`" aria-hidden="true">
            {{ team.teamName.slice(0, 1) }}
          </span>
          <span v-if="team.id === teamStore.currentTeamId" class="team__current">当前团队</span>
        </div>
        <h3>{{ team.teamName }}</h3>
        <LevelTag :level="team.level" />
        <footer>
          <el-button type="primary" @click="openTeam(team.id, 'projects')">查看项目</el-button>
          <el-button @click="openTeam(team.id, 'team-detail')">成员与设置</el-button>
        </footer>
      </article>
    </div>

    <CreateTeamDialog v-model="createOpen" @created="onEntered" />
    <JoinTeamDialog v-model="joinOpen" @joined="onEntered" />
  </div>
</template>

<style scoped lang="scss">
.top {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px 16px;
  margin-bottom: 28px;
  border-bottom: var(--rtc-border);
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 20px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(280px, 100%), 1fr));
  gap: 20px;
}

.team {
  padding: 20px;
  display: grid;
  gap: 12px;
  align-content: start;
  justify-items: start;

  &--current {
    border-color: rgba(223, 195, 145, .46);
    background: linear-gradient(125deg, #2b2922, var(--rtc-surface) 72%);
  }

  &__top {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  &__badge {
    width: 36px;
    height: 36px;
    display: grid;
    place-items: center;
    border-radius: var(--rtc-radius);
    font-family: var(--rtc-font-sans);
    font-size: 16px;
    font-weight: 900;
    border: var(--rtc-border);
    background: var(--rtc-primary-soft);
    color: var(--rtc-primary);
  }

  &__current {
    padding: 0 8px;
    line-height: 20px;
    font-family: var(--rtc-font-sans);
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    border-radius: var(--rtc-radius);
    border: var(--rtc-border);
    color: var(--rtc-primary);
    background: var(--rtc-primary-soft);
  }

  h3 {
    font-family: var(--rtc-font-sans);
    font-size: 20px;
    letter-spacing: 0.04em;
    overflow-wrap: anywhere;
    color: var(--rtc-text);
  }

  footer {
    width: 100%;
    border-top: var(--rtc-border);
    margin-top: 8px;
    padding-top: 18px;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  footer :deep(.el-button + .el-button) {
    margin-left: 0;
  }
}
</style>
