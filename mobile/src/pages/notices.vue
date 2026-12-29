<script setup>
import MobileIsland from '../components/MobileIsland.vue'
import { ref } from 'vue'
import { api, usePage, useAction, unread } from '../session'
const list = ref([])
const page = ref(1)
const total = ref(0)
const onlyUnread = ref(false)
const { busy, error, run } = useAction()
const { problem, loading, reload } = usePage(() => {
  const query = {pageNum:page.value, pageSize:10}
  if (onlyUnread.value) query.unread = true
  return api('/notifications','GET',query)
}, result => {
  list.value = result.records
  total.value = result.total
  if (!list.value.length && page.value > 1) turn(page.value-1)
}, ['TASK_ASSIGNED','TASK_STATUS_CHANGED'])
function turn(n) {
  page.value = n
  reload()
  uni.pageScrollTo({ scrollTop: 0 })
}
function mark(id) {
  run(async () => {
    await api(id ? '/notifications/' + id + '/read' : '/notifications/read-all', 'PUT')
    await Promise.all([unread(), reload()])
  })
}
</script>
<template>
  <view class="page">
    <MobileIsland />
    <view class="row between">
      <button :class="{primary:onlyUnread}" @click="onlyUnread = !onlyUnread; turn(1)">{{ onlyUnread ? '查看全部' : '只看未读' }}</button>
      <button class="link" :disabled="busy" @click="mark()">全部标为已读</button>
    </view>
    <view class="error" v-if="error">{{ error }}</view>
    <view class="error" v-if="problem" @click="reload">{{ problem }} · 点击重试</view>
    <view class="empty" v-else-if="!loading && !list.length">{{ onlyUnread ? '没有未读通知' : '暂无通知' }}</view>
    <view class="card" v-for="item in list" :key="item.id">
      <view class="heading" :class="{gold:!item.isRead}">{{ item.title }}</view>
      <view>{{ item.content }}</view>
      <view class="row between rule">
        <text class="muted">{{ item.createTime.slice(0,16).replace('T',' ') }}</text>
        <button class="link" v-if="!item.isRead" :disabled="busy" @click="mark(item.id)">标为已读</button>
        <text v-else class="muted">已读</text>
      </view>
    </view>
    <view v-if="total > 10" class="row between section">
      <button :disabled="page === 1" @click="turn(page-1)">上一页</button>
      <text>{{ page }} / {{ Math.ceil(total/10) }}</text>
      <button :disabled="page*10 >= total" @click="turn(page+1)">下一页</button>
    </view>
  </view>
</template>
