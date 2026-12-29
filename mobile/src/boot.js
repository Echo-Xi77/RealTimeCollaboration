import { ref } from 'vue'

// 开场动画状态（模块单例，跨页面共享）。
// 注意：uni-app 不渲染 App.vue 的 template，覆盖层必须挂在具体页面里。
export const bootVisible = ref(true)
export const bootDuration = ref(uni.getStorageSync('rtc.boot.seen') ? 1500 : 4000)

export function finishBoot() {
  if (!bootVisible.value) return
  bootVisible.value = false
  uni.setStorageSync('rtc.boot.seen', true)
}
