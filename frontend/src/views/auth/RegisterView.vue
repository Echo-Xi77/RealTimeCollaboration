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
const form = reactive({ username: '', nickname: '', password: '', confirm: '', captchaAnswer: '' })
const captcha = ref<{ id: string; question: string } | null>(null)

const rules: FormRules<typeof form> = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { max: 50, message: '用户名最长 50 个字符', trigger: 'blur' },
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { max: 50, message: '昵称最长 50 个字符', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, max: 72, message: '密码长度 8–72 个字符', trigger: 'blur' },
    { pattern: /^(?=.*[a-z])(?=.*[0-9])(?!password123$).+$/i, message: '请使用包含英文字母和数字的非弱密码', trigger: 'blur' },
  ],
  confirm: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) =>
        callback(value === form.password ? undefined : new Error('两次输入的密码不一致')),
      trigger: 'blur',
    },
  ],
  captchaAnswer: [{ required: true, message: '请输入校验答案', trigger: 'blur' }],
}

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false)) || submitting.value) return
  submitting.value = true
  const username = form.username.trim()
  try {
    if (!captcha.value) {
      await loadCaptcha()
      return
    }
    await authApi.register({ username, password: form.password, nickname: form.nickname.trim(), captchaId: captcha.value.id, captchaAnswer: form.captchaAnswer })
    ElMessage.success('注册成功，正在登录')
    await auth.login({ username, password: form.password })
    await router.replace(safeRedirect(route.query.redirect))
  } catch {
    await loadCaptcha()
  } finally {
    submitting.value = false
  }
}

async function loadCaptcha() {
  captcha.value = null
  form.captchaAnswer = ''
  try {
    captcha.value = await authApi.captcha()
  } catch {
    // 请求失败时保留手动刷新入口。
  }
}

loadCaptcha()
</script>

<template>
  <AuthLayout title="注册" subtitle="注册后就能加入团队、领取任务。">
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
      <el-form-item label="用户名" prop="username">
        <el-input v-model="form.username" autocomplete="username" placeholder="登录用的用户名" />
      </el-form-item>
      <el-form-item label="昵称" prop="nickname">
        <el-input v-model="form.nickname" placeholder="显示给团队成员的名字" />
      </el-form-item>
      <el-form-item label="密码" prop="password">
        <el-input v-model="form.password" type="password" show-password autocomplete="new-password" placeholder="至少 8 位，包含英文字母和数字" />
      </el-form-item>
      <el-form-item label="确认密码" prop="confirm">
        <el-input
          v-model="form.confirm"
          type="password"
          show-password
          autocomplete="new-password"
          placeholder="再次输入密码"
        />
      </el-form-item>
      <el-form-item label="人机校验" prop="captchaAnswer">
        <div class="captcha-row">
          <span class="captcha-question">{{ captcha?.question || '加载中…' }}</span>
          <el-input v-model="form.captchaAnswer" maxlength="2" placeholder="答案" />
          <el-button link type="primary" @click="loadCaptcha">刷新</el-button>
        </div>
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

.captcha-row {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.captcha-question {
  flex: 0 0 auto;
  min-width: 82px;
  padding: 10px 12px;
  color: var(--rtc-acid, #edf21d);
  background: var(--rtc-surface, #171916);
  border: 1px solid var(--rtc-border-color, #34382f);
  text-align: center;
  font-family: monospace;
}

.captcha-row .el-input { flex: 1; }
</style>
