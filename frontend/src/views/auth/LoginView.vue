<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import AuthLayout from '@/layouts/AuthLayout.vue'
import { useAuthStore } from '@/stores/auth'
import { safeRedirect } from '@/utils/redirect'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({ username: '', password: '' })

const rules: FormRules<typeof form> = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { max: 50, message: '用户名最长 50 个字符', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { max: 72, message: '密码最长 72 个字符', trigger: 'blur' },
  ],
}

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  submitting.value = true
  try {
    // 错误提示（用户名或密码错误 / 账号被禁用）由请求拦截器统一弹出
    await auth.login({ username: form.username.trim(), password: form.password })
    await router.replace(safeRedirect(route.query.redirect))
  } catch {
    // 已提示，保留表单内容
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <AuthLayout title="登录" subtitle="ACCESS / SIGN IN">
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
      <el-form-item label="USERNAME" prop="username">
        <el-input v-model="form.username" autocomplete="username" placeholder="用户名" autofocus />
      </el-form-item>
      <el-form-item label="PASSWORD" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          show-password
          autocomplete="current-password"
          placeholder="密码"
          @keyup.enter="submit"
        />
      </el-form-item>
      <el-button type="primary" native-type="submit" :loading="submitting" class="submit">登录</el-button>
    </el-form>

    <template #footer>
      还没有账号？<RouterLink :to="{ name: 'register', query: route.query }">注册</RouterLink>
    </template>
  </AuthLayout>
</template>

<style scoped lang="scss">
.submit {
  width: 100%;
  margin-top: 8px;
}
</style>
