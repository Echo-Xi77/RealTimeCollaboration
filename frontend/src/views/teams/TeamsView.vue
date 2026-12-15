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

/** 新建或加入后：刷新列表（拿到新团队的职务和邀请码），设为当前团队并进入详情 */
async function onEntered(team: TeamVO) {
  await load()
  openTeam(team.id, 'team-detail')
}
</script>

<template>
  <div class="rtc-page" v-loading="loading && !teamStore.loaded">
    <div class="rtc-toolbar">
      <p class="rtc-label">TEAMS / {{ teamStore.teams.length }} FILES</p>
      <div class="actions">
        <el-button :icon="Connection" @click="joinOpen = true">凭邀请码加入</el-button>
        <el-button type="primary" :icon="Plus" @click="createOpen = true">创建团队</el-button>
      </div>
    </div>

    <div v-if="teamStore.loaded && teamStore.teams.length === 0" class="rtc-card rtc-empty">
      <p>你还没有加入任何团队。</p>
      <p>创建一个新团队，或向团队所有者要一个邀请码加入。</p>
    </div>

    <div v-else class="grid">
      <article
        v-for="team in teamStore.teams"
        :key="team.id"
        class="rtc-card team"
        :class="{ 'team--current': team.id === teamStore.currentTeamId }"
      >
        <header>
          <p class="rtc-label">TEAM NO. {{ String(team.id).padStart(4, '0') }}</p>
          <span v-if="team.id === teamStore.currentTeamId" class="team__current mono">当前</span>
        </header>
        <h2>{{ team.teamName }}</h2>
        <LevelTag :level="team.level" />
        <footer>
          <el-button size="small" @click="openTeam(team.id, 'team-detail')">成员与设置</el-button>
          <el-button size="small" type="primary" @click="openTeam(team.id, 'projects')">项目</el-button>
        </footer>
      </article>
    </div>

    <CreateTeamDialog v-model="createOpen" @created="onEntered" />
    <JoinTeamDialog v-model="joinOpen" @joined="onEntered" />
  </div>
</template>

<style scoped lang="scss">
.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(260px, 100%), 1fr));
  gap: 20px;
}

.team {
  padding: 18px 20px;
  display: grid;
  gap: 10px;
  align-content: start;

  &--current {
    border-color: var(--rtc-primary);
  }

  header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  &__current {
    font-size: 11px;
    padding: 0 6px;
    background: var(--rtc-ink);
    color: var(--rtc-paper);
  }

  h2 {
    font-size: 20px;
    word-break: break-all;
  }

  footer {
    margin-top: 8px;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
}
</style>
