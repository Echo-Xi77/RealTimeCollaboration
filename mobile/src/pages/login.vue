<script setup>
import { ref } from 'vue'
import { api, enter, useAction } from '../session'
import BootScreen from '../components/BootScreen.vue'
import { bootVisible, bootDuration, finishBoot } from '../boot'
import eclipseUrl from '../static/eclipse.webp'
const registering = ref(false)
const captcha = ref(null)
const answer = ref('')
async function refreshCaptcha() {
  answer.value = ''
  captcha.value = null
  try {
    captcha.value = await api('/auth/captcha')
  } catch (e) {
    error.value = e.message
  }
}
function toggle() {
  registering.value = !registering.value
  error.value = ''
  if (registering.value) refreshCaptcha()
}
const username = ref('')
const nickname = ref('')
const password = ref('')
const { run, busy, error } = useAction()
function submit() {
  run(async () => {
    const body = { username: username.value.trim(), password: password.value }
    if (!body.username || !body.password) throw new Error('请填写用户名和密码')
    if (registering.value) {
      if (!nickname.value.trim()) throw new Error('请填写昵称')
      if (!/^(?=.*[a-z])(?=.*[0-9])(?!password123$).{8,72}$/i.test(password.value)) {
        throw new Error('密码至少 8 位，包含英文字母和数字，请避免弱密码')
      }
      if (!captcha.value || !answer.value.trim()) throw new Error('请填写校验答案')
      try {
        await api('/auth/register', 'POST', {
          ...body, nickname: nickname.value.trim(), captchaId: captcha.value.id, captchaAnswer: answer.value.trim(),
        })
      } catch (e) {
        await refreshCaptcha()
        throw e
      }
      registering.value = false
    }
    enter(await api('/auth/login', 'POST', body))
  })
}
</script>
<template>
  <view class="login">
    <BootScreen v-if="bootVisible" :duration="bootDuration" @skip="finishBoot" />
    <view class="hero" :style="{ backgroundImage: `linear-gradient(transparent 48%, #141412), url(${eclipseUrl})` }"><text>RTC</text></view>
    <view class="page form">
      <view class="title">{{ registering ? '创建账号' : '登录团队工作台' }}</view>
      <view class="label">用户名</view>
      <input v-model="username" maxlength="50" placeholder="输入用户名" />
      <view v-if="registering" class="label">昵称</view>
      <input v-if="registering" v-model="nickname" maxlength="50" placeholder="团队成员看到的名字" />
      <view class="label">密码</view>
      <input v-model="password" password maxlength="72" confirm-type="done" placeholder="输入密码" @confirm="submit" />
      <view v-if="registering" class="row section">
        <text>{{ captcha?.question || '人机校验' }}</text>
        <input class="grow" type="number" maxlength="2" v-model="answer" placeholder="答案" @confirm="submit"/>
        <button class="link" @click="refreshCaptcha">刷新</button>
      </view>
      <view v-if="error" class="error">{{ error }}</view>
      <button class="primary section" :loading="busy" :disabled="busy" @click="submit">{{ registering ? '注册并登录' : '登录' }}</button>
      <button class="link" :disabled="busy" @click="toggle">{{ registering ? '已有账号，去登录' : '创建新账号' }}</button>
    </view>
  </view>
</template>
<style scoped>
.hero { height: 32vh; min-height: 154px; background-position: 73% 44%; background-size: cover; display:flex; align-items:flex-end; }
.hero text { font: 60px Georgia, serif; letter-spacing: -5px; margin-left: 7%; }
.form { max-width: 480px; padding-inline: 7%; }
.form button { width: 100%; margin-top: 16px; }
</style>
