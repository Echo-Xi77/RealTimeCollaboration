<script setup>
import { computed, ref, watch } from 'vue'
import { focusClock, preview, dismissPreview, go } from '../session'

const expanded = computed(() => Boolean(preview.value))
const resting = ref(false)
let restTimer
watch(preview, (next, previous) => {
  if (next) {
    resting.value = false
    clearTimeout(restTimer)
  } else if (previous) {
    resting.value = true
    clearTimeout(restTimer)
    restTimer = setTimeout(() => { resting.value = false }, 480)
  }
})
function open() {
  const row = preview.value
  if (!row) {
    uni.switchTab({ url: '/pages/focus' })
    return
  }
  dismissPreview()
  const path = 'chat?team=' + row.teamId + '&room=' + row.conversationId
  const pages = getCurrentPages()
  if (pages[pages.length - 1]?.route === 'pages/chat') uni.redirectTo({ url: '/pages/' + path })
  else go(path)
}
</script>

<template>
  <view :class="{ spacer: focusClock }">
    <view class="island" :class="{ visible: expanded || focusClock || resting, expanded }">
      <view v-if="preview" :key="preview.id" class="story" @click="open">
        <text class="avatar">{{ preview.senderName.slice(0, 1) }}</text>
        <view class="grow">
          <view class="byline"><text>{{ preview.senderName }}</text><text class="gold">{{ preview.teamName }}</text></view>
          <view class="excerpt">{{ preview.content }}</view>
        </view>
        <button class="link" aria-label="收起消息" @click.stop="dismissPreview">×</button>
      </view>
      <view v-else-if="focusClock" class="clock" @click="open">
        <view class="dot" :class="{ due: focusClock === '00:00' }"></view>
        <text>{{ focusClock === '00:00' ? '时间到' : '专注中' }}</text>
        <text class="gold">{{ focusClock }}</text>
      </view>
    </view>
  </view>
</template>

<style scoped>
.spacer { height: 46px; }
.island {
  position: fixed;
  z-index: 80;
  top: calc(var(--window-top, 0px) + 5px);
  left: 50%;
  transform: translate(-50%, -6px) scale(.65);
  width: 168px;
  height: 42px;
  border: 1px solid #34352e;
  border-radius: 24px;
  background: #060706;
  box-shadow: 0 8px 20px #0005;
  opacity: 0;
  overflow: hidden;
  pointer-events: none;
  transition: width .4s cubic-bezier(.22,1.15,.36,1), height .36s, transform .32s, opacity .18s, border-radius .36s;
}
.visible { opacity: 1; transform: translate(-50%, 0); pointer-events: auto; }
.expanded { width: min(410px, calc(100vw - 20px)); height: 82px; border-radius: 30px; }
.clock, .story, .byline { display: flex; align-items: center; gap: 10px; white-space: nowrap; }
.clock, .story { height: 100%; animation: reveal .23s .08s both; }
.clock { justify-content: center; font-size: 12px; }
.clock .gold { font: bold 16px monospace; }
.dot { width: 7px; height: 7px; background: #9fcba5; border-radius: 50%; animation: pulse 2.8s infinite; }
.due { background: #dfc391; animation: none; }
.story { padding-left: 16px; }
.avatar { flex: none; width: 42px; line-height: 42px; border-radius: 50%; background: linear-gradient(135deg,#f6e6c3,#caa873); color: #211c13; font-weight: bold; text-align: center; }
.byline text, .excerpt { overflow: hidden; text-overflow: ellipsis; }
.byline text:first-child { max-width: 28vw; font-weight: bold; }
.byline .gold { font-size: 12px; }
.excerpt { color: #cfcec9; font-size: 13px; }
.story button { width: 44px; flex: none; font-size: 20px; }
@keyframes reveal { from { opacity: 0; transform: translateY(4px); } to { opacity: 1; transform: translateY(0); } }
@keyframes pulse { 50% { box-shadow: 0 0 0 5px #9fcba52b; } }
@media (prefers-reduced-motion: reduce) {
  .island { transition: none; }
  .clock, .story, .dot { animation: none; }
}
</style>
