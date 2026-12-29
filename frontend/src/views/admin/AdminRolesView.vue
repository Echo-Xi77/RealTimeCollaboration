<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { roleApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import type { PermissionVO, RoleVO } from '@/types'

const auth = useAuthStore()
const router = useRouter()
const rows = ref<RoleVO[]>([])
const permissions = ref<PermissionVO[]>([])
const loading = ref(true)
const error = ref('')
const open = ref(false)
const saving = ref(false)
const mode = ref<'create' | 'rename' | 'permissions'>('create')
const target = ref<RoleVO>()
const code = ref('')
const name = ref('')
const selected = ref<number[]>([])
const dialogError = ref('')
const titles = { create: '新建角色', rename: '重命名角色', permissions: '绑定权限' }

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [roles, catalog] = await Promise.all([roleApi.list(true), roleApi.permissions(true)])
    rows.value = roles
    permissions.value = catalog
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '加载失败'
  } finally {
    loading.value = false
  }
}

function edit(kind: typeof mode.value, role?: RoleVO) {
  mode.value = kind
  target.value = role
  code.value = role?.roleCode ?? ''
  name.value = role?.roleName ?? ''
  selected.value = permissions.value.filter(({ permCode }) => role?.permCodes.includes(permCode)).map(({ id }) => id)
  dialogError.value = ''
  open.value = true
}

async function save() {
  const role = target.value
  if (saving.value) return
  if (mode.value !== 'permissions' && (!name.value.trim() || !code.value.trim())) return
  saving.value = true
  dialogError.value = ''
  try {
    if (mode.value === 'create') {
      await roleApi.create({ roleCode: code.value.trim(), roleName: name.value.trim() })
    } else if (role && mode.value === 'rename') {
      await roleApi.update(role.id, { roleName: name.value.trim() })
    } else if (role) {
      await roleApi.rebindPermissions(role.id, { permIds: selected.value })
      if (auth.roles.includes(role.roleCode)) {
        await auth.fetchInfo(true).catch(() => undefined)
        if (auth.isLoggedIn && !auth.canManageRoles) await router.replace({ name: 'forbidden' })
      }
    }
    open.value = false
    ElMessage.success('角色已保存')
    if (auth.isLoggedIn && auth.canManageRoles) void load()
  } catch (failure) {
    dialogError.value = failure instanceof Error ? failure.message : '保存失败'
  } finally {
    saving.value = false
  }
}

onMounted(() => void load())
</script>

<template>
  <div class="rtc-page admin-page">
    <div class="rtc-toolbar">
      <el-button type="primary" :disabled="loading || !!error" @click="edit('create')">新建角色</el-button>
    </div>
    <div v-loading="loading" :aria-busy="loading" class="rtc-card admin-page__table">
      <div v-if="error" class="rtc-empty" role="status">
        <p>{{ error }}</p><el-button @click="load">重试</el-button>
      </div>
      <el-table class="rtc-records" v-else :data="rows" row-key="id" :scrollbar-tabindex="0" :empty-text="loading ? '正在加载角色…' : '暂无角色'">
        <el-table-column prop="id" label="ID" class-name="field-ID" width="66" />
        <el-table-column prop="roleCode" label="角色代码" class-name="field-角色代码" min-width="130" show-overflow-tooltip />
        <el-table-column prop="roleName" label="角色名称" class-name="field-角色名称" min-width="130" show-overflow-tooltip />
        <el-table-column label="当前权限" class-name="field-当前权限" min-width="210">
          <template #default="{ row }">
            <details v-if="row.permCodes.length">
              <summary>{{ row.permCodes.length }} 项权限</summary>
              <ul class="role-permissions">
                <li v-for="permission in row.permCodes" :key="permission"><code>{{ permission }}</code></li>
              </ul>
            </details>
            <span v-else>未绑定</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" class-name="record-actions" min-width="150">
          <template #default="{ row }">
            <el-button link type="primary" @click="edit('rename', row as RoleVO)">重命名</el-button>
            <el-button link type="primary" @click="edit('permissions', row as RoleVO)">绑定权限</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog
      v-model="open" :title="titles[mode]" width="min(540px, calc(100vw - 24px))"
      :close-on-click-modal="false" :show-close="!saving" :close-on-press-escape="!saving" class="admin-page"
    >
      <form id="admin-role-form" @submit.prevent="save">
        <template v-if="mode === 'permissions'">
          <p>{{ target?.roleName }}（{{ target?.roleCode }}）</p>
          <p class="admin-page__help">保存会替换该角色的现有权限。取消全部勾选可清空权限。</p>
          <el-checkbox-group v-model="selected" aria-label="角色权限" class="permission-options">
            <el-checkbox v-for="permission in permissions" :key="permission.id" :value="permission.id">
              {{ permission.permName }} <code>{{ permission.permCode }}</code>
            </el-checkbox>
          </el-checkbox-group>
        </template>
        <template v-else>
          <label v-if="mode === 'create'" class="admin-page__field admin-page__dialog-field">
            角色代码
            <el-input v-model="code" maxlength="20" required />
          </label>
          <label class="admin-page__field admin-page__dialog-field">
            角色名称
            <el-input v-model="name" maxlength="50" required />
          </label>
        </template>
        <el-alert v-if="dialogError" type="error" :title="dialogError" :closable="false" />
      </form>
      <template #footer>
        <el-button :disabled="saving" @click="open = false">取消</el-button>
        <el-button
          type="primary" native-type="submit" form="admin-role-form" :loading="saving"
          :disabled="mode !== 'permissions' && (!name.trim() || !code.trim())"
        >保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style src="./admin.scss" lang="scss"></style>
<style scoped lang="scss">
.role-permissions { padding-inline-start: 18px; margin: 4px 0 0; }
summary { cursor: pointer; }
.permission-options {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(210px, 100%), 1fr));
  max-height: 48vh;
  overflow: auto;
  padding: 2px;

  :deep(.el-checkbox) { margin: 0; min-width: 0; height: auto; padding: 5px 0; white-space: normal; }
  code { color: var(--rtc-steel); overflow-wrap: anywhere; }
}
</style>
