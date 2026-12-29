<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit } from '@element-plus/icons-vue'
import { teamApi } from '@/api'
import InviteCodePanel from '@/components/team/InviteCodePanel.vue'
import MemberTable from '@/components/team/MemberTable.vue'
import TeamHeader from '@/components/team/TeamHeader.vue'
import { useTeamContext } from '@/composables/useTeamContext'
import { useAuthStore } from '@/stores/auth'
import { useWsStore } from '@/stores/ws'
import { LEVEL_RANK, type TeamMemberVO } from '@/types'

const auth = useAuthStore()
const ws = useWsStore()
const { teamId, team, isOwner, ready, notMember, ensureTeams } = useTeamContext()

const members = ref<TeamMemberVO[]>([])
const loadingMembers = ref(false)
let listRequest = 0

async function loadMembers() {
  if (!team.value) return
  const request = ++listRequest
  const id = teamId.value
  loadingMembers.value = true
  try {
    const list = await teamApi.members(id)
    if (request !== listRequest || id !== teamId.value) return
    // 后端按职务字符串排序，这里改为职务从高到低、加入时间从早到晚
    members.value = [...list].sort(
      (a, b) => LEVEL_RANK[b.level] - LEVEL_RANK[a.level] || a.joinTime.localeCompare(b.joinTime),
    )
  } catch {
    // 错误已由拦截器提示
  } finally {
    if (request === listRequest) loadingMembers.value = false
  }
}

async function init() {
  listRequest++
  loadingMembers.value = false
  members.value = []
  await ensureTeams()
  await loadMembers()
}

async function onChanged(options: { refreshTeams: boolean }) {
  if (options.refreshTeams) await ensureTeams(true)
  await loadMembers()
}

async function rename() {
  if (!team.value) return
  let value: string
  try {
    const result = await ElMessageBox.prompt('团队名称（1–50 个字符）', '重命名团队', {
      inputValue: team.value.teamName,
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputValidator: (text: string) => (text.trim().length > 0 && text.trim().length <= 50) || '请输入 1–50 个字符',
    })
    value = result.value.trim()
  } catch {
    return
  }
  try {
    await teamApi.update(teamId.value, { teamName: value })
    ElMessage.success('团队名称已更新')
    await ensureTeams(true)
  } catch {
    // 错误已由拦截器提示
  }
}

// 实时在线状态：消息带 teamId，只更新本团队的成员
const offStatus = ws.on('ONLINE_STATUS', ({ data }) => {
  if (data.teamId !== teamId.value) return
  const row = members.value.find((member) => member.userId === data.userId)
  if (row) row.online = data.online
})
// 断线期间的状态变化不会补发，重连后重新拉取
const offOpen = ws.onOpen((isReconnect) => {
  if (isReconnect) void loadMembers()
})

onMounted(init)
watch(teamId, init)
onBeforeUnmount(() => {
  listRequest++
  offStatus()
  offOpen()
})
</script>

<template>
  <div class="rtc-page">
    <div v-if="notMember" class="rtc-card rtc-empty">
      <p>你不是该团队的成员，或团队不存在。</p>
      <RouterLink :to="{ name: 'teams' }">返回我的团队</RouterLink>
    </div>

    <template v-else-if="ready && team">
      <TeamHeader :team-id="teamId" active="members">
        <template #title-extra>
          <el-button v-if="isOwner" link :icon="Edit" @click="rename">重命名</el-button>
        </template>
      </TeamHeader>

      <InviteCodePanel
        v-if="isOwner"
        :team-id="teamId"
        :invite-code="team.inviteCode"
        @changed="ensureTeams(true)"
      />

      <MemberTable
        :team-id="teamId"
        :members="members"
        :loading="loadingMembers"
        :self-id="auth.info?.userId ?? null"
        :can-manage="isOwner"
        @changed="onChanged"
      />
      <p v-if="!isOwner" class="note">成员管理、邀请码和重命名只有团队所有者可以操作。</p>
    </template>
  </div>
</template>

<style scoped lang="scss">
.note {
  margin-top: 12px;
  font-family: var(--rtc-font-mono);
  font-size: 11px;
  letter-spacing: 0.04em;
  color: var(--rtc-text-dim);
}
</style>
