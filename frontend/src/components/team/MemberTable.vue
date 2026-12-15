<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { teamApi } from '@/api'
import LevelTag from '@/components/LevelTag.vue'
import { formatDate } from '@/utils/datetime'
import type { TeamMemberVO } from '@/types'

const props = defineProps<{
  teamId: number
  members: TeamMemberVO[]
  loading: boolean
  /** 当前用户 ID */
  selfId: number | null
  /** 只有 OWNER 能管理成员 */
  canManage: boolean
}>()
const emit = defineEmits<{ changed: [options: { refreshTeams: boolean }] }>()

const levelOptions = [
  { value: 'MANAGER', label: '管理员' },
  { value: 'MEMBER', label: '成员' },
] as const

const isEditable = (row: TeamMemberVO) =>
  props.canManage && row.level !== 'OWNER' && row.userId !== props.selfId

async function confirm(message: string, title: string, confirmText: string): Promise<boolean> {
  try {
    await ElMessageBox.confirm(message, title, {
      type: 'warning',
      confirmButtonText: confirmText,
      cancelButtonText: '取消',
    })
    return true
  } catch {
    return false
  }
}

async function changeLevel(row: TeamMemberVO, level: 'MANAGER' | 'MEMBER') {
  try {
    await teamApi.updateMemberLevel(props.teamId, row.userId, { level })
    ElMessage.success(`${row.nickname} 已设为${level === 'MANAGER' ? '管理员' : '成员'}`)
  } catch {
    // 失败时刷新列表，让下拉框回到真实值
  }
  emit('changed', { refreshTeams: false })
}

async function remove(row: TeamMemberVO) {
  const ok = await confirm(
    `确定将 ${row.nickname} 移出团队？他名下的任务不会被清理，但他将无法再查看这些任务。`,
    '移除成员',
    '移除',
  )
  if (!ok) return
  try {
    await teamApi.removeMember(props.teamId, row.userId)
    ElMessage.success('已移除')
    emit('changed', { refreshTeams: false })
  } catch {
    // 错误已由拦截器提示
  }
}

async function transfer(row: TeamMemberVO) {
  const ok = await confirm(
    `确定把所有者转让给 ${row.nickname}？转让后你将成为管理员，且无法自己收回。`,
    '转让所有权',
    '转让',
  )
  if (!ok) return
  try {
    await teamApi.transfer(props.teamId, { userId: row.userId })
    ElMessage.success('所有权已转让')
    emit('changed', { refreshTeams: true })
  } catch {
    // 错误已由拦截器提示
  }
}
</script>

<template>
  <el-table :data="members" v-loading="loading" empty-text="暂无成员" row-key="userId" :scrollbar-tabindex="0">
    <el-table-column label="成员" min-width="200">
      <template #default="{ row }">
        <span class="name">{{ row.nickname }}</span>
        <span v-if="row.userId === selfId" class="self mono">我</span>
        <br />
        <span class="username mono">@{{ row.username }}</span>
      </template>
    </el-table-column>

    <el-table-column label="职务" width="160">
      <template #default="{ row }">
        <el-select
          v-if="isEditable(row as TeamMemberVO)"
          :model-value="row.level"
          size="small"
          @change="(value: 'MANAGER' | 'MEMBER') => changeLevel(row as TeamMemberVO, value)"
        >
          <el-option v-for="item in levelOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <LevelTag v-else :level="row.level" />
      </template>
    </el-table-column>

    <el-table-column label="加入时间" width="130">
      <template #default="{ row }"><span class="mono">{{ formatDate(row.joinTime) }}</span></template>
    </el-table-column>

    <el-table-column label="在线" width="100">
      <template #default="{ row }">
        <span class="presence" :class="{ 'presence--on': row.online }">
          <i />{{ row.online ? '在线' : '离线' }}
        </span>
      </template>
    </el-table-column>

    <el-table-column v-if="canManage" label="操作" width="190" align="right">
      <template #default="{ row }">
        <template v-if="isEditable(row as TeamMemberVO)">
          <el-button link type="primary" @click="transfer(row as TeamMemberVO)">转让所有权</el-button>
          <el-button link type="danger" @click="remove(row as TeamMemberVO)">移除</el-button>
        </template>
      </template>
    </el-table-column>
  </el-table>
</template>

<style scoped lang="scss">
.name {
  font-weight: 600;
}
.self {
  margin-left: 6px;
  padding: 0 6px;
  font-size: 12px;
  background: var(--rtc-ink);
  color: var(--rtc-paper);
}
.username {
  font-size: 12px;
  color: var(--rtc-steel);
}
.presence {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--rtc-steel);

  i {
    width: 8px;
    height: 8px;
    border: 1px solid var(--rtc-ink);
    background: var(--rtc-rule);
  }

  &--on {
    color: var(--rtc-ink);

    i {
      background: var(--rtc-olive);
    }
  }
}
</style>
