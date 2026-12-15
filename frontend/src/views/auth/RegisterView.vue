<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { authApi } from '@/api'
import AuthLayout from '@/layouts/AuthLayout.vue'
import { useAuthStore } from '@/stores/auth'
import { safeRedirect } from '@/utils/redirect'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({ username: '', nickname: '', password: '', confirm: '' })

const rules: FormRules<typeof form> = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { max: 50, message: '用户名最长 50 个字符', trigger: 'blur' },
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { max: 50, message: '昵称最长 50 个字符', trigger: 'blur' },
  ],
  // 后端注册接口对密码没有最小长度要求，这里与改密码接口保持一致（至少 6 位）
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 72, message: '密码长度 6–72 个字符', trigger: 'blur' },
  ],
  confirm: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) =>
        callback(value === form.password ? undefined : new Error('两次输入的密码不一致')),
      trigger: 'blur',
    },
  ],
}

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  submitting.value = true
  const username = form.username.trim()
  try {
    await authApi.register({ username, password: form.password, nickname: form.nickname.trim() })
    ElMessage.success('注册成功，正在登录')
    await auth.login({ username, password: form.password })
    await router.replace(safeRedirect(route.query.redirect))
  } catch {
    // 已提示（用户名已存在等）。注册成功但自动登录失败时，用户可手动去登录页
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <AuthLayout title="注册" subtitle="ACCESS / NEW ACCOUNT">
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
      <el-form-item label="USERNAME" prop="username">
        <el-input v-model="form.username" autocomplete="username" placeholder="登录用的用户名" />
      </el-form-item>
      <el-form-item label="NICKNAME" prop="nickname">
        <el-input v-model="form.nickname" placeholder="显示给团队成员的名字" />
      </el-form-item>
      <el-form-item label="PASSWORD" prop="password">
        <el-input v-model="form.password" type="password" show-password autocomplete="new-password" placeholder="至少 6 位" />
      </el-form-item>
      <el-form-item label="CONFIRM" prop="confirm">
        <el-input
          v-model="form.confirm"
          type="password"
          show-password
          autocomplete="new-password"
          placeholder="再次输入密码"
          @keyup.enter="submit"
        />
      </el-form-item>
      <el-button type="primary" native-type="submit" :loading="submitting" class="submit">注册并登录</el-button>
    </el-form>

    <template #footer>
      已有账号？<RouterLink :to="{ name: 'login', query: route.query }">去登录</RouterLink>
    </template>
  </AuthLayout>
</template>

<style scoped lang="scss">
.submit {
  width: 100%;
  margin-top: 8px;
}
</style>
