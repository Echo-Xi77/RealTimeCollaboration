<script setup>
import MobileIsland from '../components/MobileIsland.vue'
import { ref } from 'vue'
import { account, api, logout, confirm, useAction } from '../session'
const oldPassword = ref('')
const newPassword = ref('')
const { run, busy, error } = useAction()
function save() {
  run(async () => {
    if (!oldPassword.value || newPassword.value.length < 6) throw new Error('请填写原密码，新密码至少 6 位')
    await api('/auth/password','PUT',{ oldPassword: oldPassword.value, newPassword: newPassword.value })
    logout()
  })
}
async function leave() {
  if (await confirm('退出当前账号？')) logout()
}
</script>
<template>
  <view class="page">
    <MobileIsland />
    <view class="title">{{ account?.nickname }}</view>
    <text class="muted">@{{ account?.username }}</text>
    <view class="label">原密码</view>
    <input v-model="oldPassword" password maxlength="72" />
    <view class="label">新密码</view>
    <input v-model="newPassword" password maxlength="72" />
    <view class="error" v-if="error">{{ error }}</view>
    <button class="primary section" @click="save" :loading="busy">修改并重新登录</button>
    <button class="section" @click="leave">退出登录</button>
  </view>
</template>
