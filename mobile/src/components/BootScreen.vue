<script setup>
import { onMounted, onUnmounted, ref } from 'vue'

const props = defineProps({ duration: { type: Number, default: 4000 } })
const emit = defineEmits(['skip'])
const progress = ref(0)
let startedAt = 0
let frame

function update(time) {
  if (!startedAt) startedAt = time
  progress.value = Math.min(100, Math.floor(((time - startedAt) / props.duration) * 100))
  if (progress.value >= 100) {
    emit('skip')
    return
  }
  frame = requestAnimationFrame(update)
}

onMounted(() => { frame = requestAnimationFrame(update) })
onUnmounted(() => cancelAnimationFrame(frame))
</script>

<template>
  <view class="boot-screen">
    <view class="boot-corner" />
    <view class="boot-top"><text>RTC / SYSTEM ONLINE</text><text class="signal">04:00</text></view>
    <image class="boot-map" src="/static/topographic.svg" mode="scaleToFill" />
    <view class="boot-scan" />
    <view class="boot-brand">
      <text class="boot-cn">团队协作系统</text>
      <text class="boot-rtc">RTC</text>
      <text class="boot-en">REALTIME COLLABORATION</text>
    </view>
    <view class="boot-meta">SECTOR 04　/　ELEV 0420<text>38°12′N　121°44′E</text></view>
    <view class="boot-copy">
      <text class="boot-eyebrow">INITIALIZING WORKSPACE</text>
      <text class="boot-title">正在建立协作连接</text>
      <text class="boot-sub">同步团队空间 · 任务状态 · 实时通知</text>
    </view>
    <view class="boot-progress"><view :style="{ width: progress + '%' }" /></view>
    <view class="boot-status"><text>LOADING MODULES</text><text>{{ progress }}%</text></view>
    <text class="boot-foot">ECHO-XI77 / 2026</text>
    <button class="boot-skip" @click="emit('skip')">跳过开场　›</button>
  </view>
</template>

<style scoped>
.boot-screen { position: fixed; inset: 0; z-index: 999; overflow: hidden; color: #f0f1e9; background: #090b0a; }
.boot-top { position: absolute; z-index: 2; top: 30px; left: 22px; right: 18px; display: flex; justify-content: space-between; font: 10px monospace; letter-spacing: .16em; color: rgba(237, 242, 225, .7); }
.signal, .boot-eyebrow, .boot-status text:last-child { color: #edf21d; }
.boot-corner { position: absolute; z-index: 3; top: 18px; left: 18px; width: 10px; height: 10px; border-top: 1px solid #edf21d; border-left: 1px solid #edf21d; }
.boot-map { position: absolute; inset: 0; width: 100%; height: 100%; opacity: .64; animation: map-drift 8s ease-in-out infinite alternate; }
.boot-scan { position: absolute; z-index: 2; left: -8%; right: -8%; top: 48%; height: 1px; background: linear-gradient(90deg, transparent, rgba(237, 242, 29, .42), transparent); opacity: .42; transform: rotate(-18deg); box-shadow: 0 0 9px rgba(237, 242, 29, .18); animation: scan 4s ease-in-out infinite alternate; }
.boot-brand, .boot-copy, .boot-progress, .boot-status, .boot-skip { animation: soft-in 1.1s ease both; }
.boot-brand { position: absolute; z-index: 2; top: 33.4%; left: 8.7%; display: flex; flex-direction: column; }
.boot-cn { font-size: 12px; letter-spacing: .28em; color: rgba(237, 242, 225, .63); margin-bottom: 12px; }
.boot-rtc { font: 100px/.72 Georgia, serif; letter-spacing: -.13em; color: #f1f0e9; }
.boot-en { margin-top: 16px; font-size: 10px; letter-spacing: .24em; color: #c8cbbf; }
.boot-meta { position: absolute; z-index: 2; left: 63.8%; top: 34.2%; color: rgba(237, 242, 29, .76); font: 9px/1.8 monospace; letter-spacing: .02em; white-space: nowrap; }
.boot-meta text { display: block; color: rgba(240, 241, 233, .35); font-size: 8px; }
.boot-copy { position: absolute; z-index: 2; left: 8.7%; right: 8.7%; bottom: 20.2%; display: flex; flex-direction: column; }
.boot-eyebrow { font: 10px monospace; letter-spacing: .2em; margin-bottom: 10px; }
.boot-title { font-size: 25px; font-weight: 700; letter-spacing: .04em; }
.boot-sub { margin-top: 9px; font-size: 12px; color: rgba(240, 241, 233, .62); }
.boot-progress { position: absolute; z-index: 2; left: 8.7%; right: 8.7%; bottom: 13.5%; height: 3px; background: rgba(240, 241, 233, .14); }
.boot-progress view { height: 100%; background: #edf21d; box-shadow: 0 0 12px #edf21d; transition: width .08s linear; }
.boot-status { position: absolute; z-index: 2; left: 8.7%; right: 8.7%; bottom: 9.6%; display: flex; justify-content: space-between; font: 11px monospace; color: #edf21d; }
.boot-foot { position: absolute; z-index: 2; left: 8.7%; bottom: 3.5%; color: rgba(240, 241, 233, .35); font: 9px monospace; letter-spacing: .16em; }
.boot-skip { position: absolute; z-index: 2; right: 6%; bottom: 3%; min-height: 44px; padding: 8px 0; border: 0; border-bottom: 1px solid rgba(237, 242, 29, .58); border-radius: 0; background: transparent; color: rgba(240, 241, 233, .78); font-size: 11px; }
.boot-brand { animation-delay: .12s; }.boot-copy { animation-delay: .28s; }.boot-progress, .boot-status { animation-delay: .44s; }.boot-skip { animation-delay: .62s; }
@keyframes soft-in { from { opacity: 0; transform: translateY(10px); } to { opacity: 1; transform: translateY(0); } }
@keyframes map-drift { from { transform: scale(1) translate3d(0, 0, 0); } to { transform: scale(1.025) translate3d(-1.5%, .5%, 0); } }
@keyframes scan { from { opacity: .2; transform: translateY(-12px) rotate(-18deg); } to { opacity: .6; transform: translateY(12px) rotate(-18deg); } }
@media (prefers-reduced-motion: reduce) { .boot-map, .boot-scan, .boot-brand, .boot-copy, .boot-progress, .boot-status, .boot-skip { animation: none; } }
@media (max-width: 350px) { .boot-rtc { font-size: 78px; }.boot-title { font-size: 21px; }.boot-meta { left: 58%; } }
</style>
