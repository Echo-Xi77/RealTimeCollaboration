<script setup>
// 开场动画覆盖层挂在 pages/teams.vue 与 pages/login.vue 中（boot.js）。
// uni-app 不渲染 App.vue 的 template，这里只承载应用生命周期。
import { onShow, onHide } from '@dcloudio/uni-app'
import { appActive, connect, openPendingChat } from './session'

onShow(() => {
  appActive.value = true
  connect()
  openPendingChat()
})
onHide(() => {
  // 保持 WebSocket，应用回到前台前仍可由原生桥接显示系统通知。
  appActive.value = false
})
</script>

<template><view /></template>

<style>
page { background: #141412; color: #f3f0e8; font-size: 15px; line-height: 1.55; }
view, text, button, input, textarea { box-sizing: border-box; overflow-wrap: anywhere; }
.page { padding: 18px 16px 36px; max-width: 760px; margin: auto; }
.row { display: flex; align-items: center; flex-wrap: wrap; gap: 8px; }
.between { justify-content: space-between; }
.grow { flex: 1; min-width: 0; }
.title { font-size: 23px; font-weight: 700; line-height: 1.4; }
.heading { font-size: 17px; font-weight: 600; }
.muted { color: #bcb7ac; font-size: 13px; }
.gold { color: #dfc391; }
.green { color: #83d3b2; }
.error { color: #ffaaa2; margin: 12px 0; }
.card { margin-top: 14px; background: #1d1d1a; border: 1px solid #37352e; border-radius: 14px; padding: 16px; }
.section { margin-top: 20px; }
.label { font-size: 14px; color: #ccc7bb; margin: 16px 0 6px; }
.actions { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-top: 14px; }
button { margin: 0; border: 1px solid #48453e; color: #eae3d3; background: #242420; border-radius: 9px; font-size: 14px; padding: 10px 14px; line-height: 22px; min-height: 44px; }
button::after { border: 0; }
button.primary { color: #201d17; font-weight: 600; background: #dfc391; border-color: #dfc391; }
button.link { background: transparent; color: #dfc391; border: 0; padding: 10px 6px; }
button[disabled] { opacity: .65; color: #a8a395; }
.button-hover { opacity: .76; }
input,textarea,.field { width: 100%; display: block; min-height: 48px; padding: 12px; border: 1px solid #514c42; background: #191916; color: #f3f0e8; border-radius: 8px; font-size: 16px; }
textarea { height: 104px; }
.empty { text-align: center; color: #bcb7ac; padding: 36px 8px; }
.rule { border-top: 1px solid #39372f; margin-top: 12px; padding-top: 12px; }
.pill { padding: 3px 8px; border-radius: 6px; background: #342e24; color: #dfc391; font-size: 13px; }
</style>
