<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { roleApi, userApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { ApiError, type RoleVO, type UserVO } from '@/types'
import { formatDateTime } from '@/utils/datetime'
import { useAdminPage } from './useAdminPage'

const auth = useAuthStore()
const router = useRouter()
const keyword = ref('')
const { page, pageSize, rows, total, error, loading, load, search } = useAdminPage<UserVO, string>(
  (query, filter) => userApi.page({ ...query, keyword: filter }, true),
)

const target = ref<UserVO | null>(null)
const action = ref<'role' | 'status'>('role')
const open = ref(false)
const saving = ref(false)
const fetchingRoles = ref(false)
const roles = ref<RoleVO[]>([])
const roleId = ref<number>()
const dialogError = ref('')
const useRoleId = ref(false)

function isSelf(row: UserVO): boolean {
  return row.id === auth.info?.userId
}

async function edit(row: UserVO, kind: 'role' | 'status') {
  target.value = row
  action.value = kind
  dialogError.value = ''
  roleId.value = undefined
  useRoleId.value = !auth.canManageRoles
  open.value = true
  if (kind !== 'role' || useRoleId.value) return
  fetchingRoles.value = true
  try {
    roles.value = await roleApi.list(true)
    const current = row.roles.length === 1 ? row.roles[0] : undefined
    roleId.value = roles.value.find((role) => role.roleCode === current)?.id
  } catch (failure) {
    if (failure instanceof ApiError && failure.code === 403) useRoleId.value = true
    else dialogError.value = failure instanceof Error ? failure.message : '角色加载失败'
  } finally {
    fetchingRoles.value = false
  }
}

async function save() {
  const user = target.value
  const selectedRole = roleId.value
  if (!user || saving.value) return
  if (isSelf(user)) {
    dialogError.value = '不能修改当前登录账号的状态或角色'
    return
  }
  if (action.value === 'role' && (!selectedRole || !Number.isSafeInteger(selectedRole) || selectedRole < 1)) return
  saving.value = true
  dialogError.value = ''
  try {
    if (action.value === 'role' && selectedRole !== undefined) {
      await userApi.updateRole(user.id, { roleId: selectedRole })
      if (user.id === auth.info?.userId) {
        await auth.fetchInfo(true).catch(() => undefined)
        if (auth.isLoggedIn && !auth.canManageUsers) await router.replace({ name: 'forbidden' })
      }
    } else {
      await userApi.updateStatus(user.id, { status: user.status ? 0 : 1 })
    }
    open.value = false
    ElMessage.success('用户已更新')
    if (auth.isLoggedIn && auth.canManageUsers) void load()
  } catch (failure) {
    dialogError.value = failure instanceof Error ? failure.message : '保存失败'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="rtc-page admin-page">
    <form class="rtc-toolbar admin-page__search" @submit.prevent="search(keyword.trim() || undefined)">
      <label class="admin-page__field">
        搜索用户
        <el-input v-model="keyword" placeholder="用户名或昵称" clearable />
      </label>
      <el-button native-type="submit" type="primary">搜索</el-button>
      <el-button @click="keyword = ''; search()">重置</el-button>
    </form>

    <div v-loading="loading" :aria-busy="loading" class="rtc-card admin-page__table">
      <div v-if="error" class="rtc-empty" role="status">
        <p>{{ error }}</p><el-button @click="load">重试</el-button>
      </div>
      <el-table class="rtc-records" v-else :data="rows" row-key="id" :scrollbar-tabindex="0" :empty-text="loading ? '正在加载用户…' : '没有符合条件的用户'">
        <el-table-column prop="id" label="ID" class-name="field-ID" width="75" />
        <el-table-column prop="username" label="用户名" class-name="field-用户名" min-width="132" show-overflow-tooltip />
        <el-table-column prop="nickname" label="昵称" class-name="field-昵称" min-width="125" show-overflow-tooltip />
        <el-table-column label="角色" class-name="field-角色" min-width="125" show-overflow-tooltip>
          <template #default="{ row }">{{ row.roles.join('、') || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" class-name="field-状态" width="83">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" class-name="field-注册时间" min-width="155">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" class-name="record-actions" min-width="156">
          <template #default="{ row }">
            <el-button
              link type="primary" :disabled="isSelf(row as UserVO)"
              :title="isSelf(row as UserVO) ? '不能修改当前登录账号' : undefined"
              @click="edit(row as UserVO, 'role')"
            >修改角色</el-button>
            <el-button
              link :disabled="isSelf(row as UserVO)"
              :title="isSelf(row as UserVO) ? '不能禁用当前登录账号' : undefined"
              :type="row.status === 1 ? 'danger' : 'primary'" @click="edit(row as UserVO, 'status')"
            >
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-tag v-if="isSelf(row as UserVO)" size="small" effect="plain">当前账号</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <el-pagination
      v-if="!error && total > pageSize" v-model:current-page="page" :page-size="pageSize"
      :total="total" :pager-count="5" layout="total, prev, pager, next" class="admin-page__pager"
    />

    <el-dialog
      v-model="open" :title="action === 'role' ? '修改角色' : target?.status ? '禁用用户' : '启用用户'"
      width="min(460px, calc(100vw - 24px))" :close-on-click-modal="false"
      :show-close="!saving && !fetchingRoles" :close-on-press-escape="!saving && !fetchingRoles"
      class="admin-page"
    >
      <template v-if="target">
        <p>{{ target.nickname }}（{{ target.username }}）</p>
        <template v-if="action === 'role'">
          <label v-if="useRoleId" class="admin-page__field">
            新角色 ID
            <el-input-number v-model="roleId" :min="1" :precision="0" :controls="false" />
          </label>
          <div v-else class="admin-page__field admin-page__dialog-field">
            <span>新角色</span>
            <el-select v-model="roleId" aria-label="新角色" placeholder="选择角色" :loading="fetchingRoles" :disabled="fetchingRoles">
              <el-option v-for="role in roles" :key="role.id" :value="role.id" :label="`${role.roleName}（${role.roleCode}）`" />
            </el-select>
          </div>
          <p v-if="useRoleId" class="admin-page__help">当前账号无法查看角色列表。请填写角色管理员提供的角色 ID。</p>
          <p class="admin-page__help">保存后，新角色将替换该用户的现有角色。</p>
        </template>
        <p v-else>{{ target.status === 1 ? '禁用后将立即拒绝新登录和已有令牌的后续请求。' : '启用后，该用户可以重新登录。' }}</p>
      </template>
      <el-alert v-if="dialogError" type="error" :title="dialogError" :closable="false" />
      <template #footer>
        <el-button :disabled="saving || fetchingRoles" @click="open = false">取消</el-button>
        <el-button
          :type="action === 'status' && target?.status ? 'danger' : 'primary'"
          :loading="saving" :disabled="fetchingRoles || (action === 'role' && !roleId)" @click="save"
        >{{ action === 'role' ? '保存角色' : target?.status ? '确认禁用' : '确认启用' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style src="./admin.scss" lang="scss"></style>
