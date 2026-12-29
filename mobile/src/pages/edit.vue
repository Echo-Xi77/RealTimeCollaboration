<script setup>
import MobileIsland from '../components/MobileIsland.vue'
import { getCurrentInstance, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { api, account, useAction } from '../session'
const page = getCurrentInstance().proxy
const members = ref([])
const index = ref(0)
const title = ref('')
const description = ref('')
const priority = ref(2)
const date = ref('')
const time = ref('18:00')
const { run, busy, error } = useAction()
let projectId, editing
onLoad(params => {
  projectId = Number(params.id)
  page.getOpenerEventChannel().on('edit', ({task, members: people}) => {
    editing = task
    members.value = people
    index.value = people.findIndex(m => m.userId === (task?.assigneeId ?? account.value.userId))
    if (task) {
      title.value = task.title
      description.value = task.description || ''
      priority.value = task.priority
      date.value = task.dueTime?.slice(0,10) || ''
      time.value = task.dueTime?.slice(11,16) || '18:00'
    }
  })
})
function save() {
  run(async () => {
    const person = members.value[index.value]
    if (!title.value.trim() || !person) throw new Error('请填写任务标题并选择负责人')
    const body = {
      projectId, assigneeId: person.userId, title: title.value.trim(),
      description:description.value.trim() || null, priority:priority.value,
      dueTime: date.value ? date.value + 'T' + time.value + ':00' : null,
    }
    await api(editing ? '/tasks/' + editing.id : '/tasks', editing ? 'PUT' : 'POST', body)
    uni.navigateBack()
  })
}
</script>
<template>
  <view class="page">
    <MobileIsland />
    <view class="label">任务标题</view>
    <input v-model="title" placeholder="任务标题" maxlength="100"/>
    <view class="label">描述</view>
    <textarea v-model="description" placeholder="任务描述（可选）" maxlength="1000"/>
    <view class="label">负责人</view>
    <picker :range="members" range-key="nickname" :value="index" @change="index = Number($event.detail.value)">
      <view class="field">{{ members[index]?.nickname || '选择负责人' }} ›</view>
    </picker>
    <view class="label">优先级</view>
    <view class="row">
      <button v-for="(p,i) in ['低','中','高']" :key="p" class="grow" :class="{primary: priority === i+1}" @click="priority = i+1">{{ p }}</button>
    </view>
    <view class="label">截止时间（可选）</view>
    <view class="row">
      <picker class="grow" mode="date" :value="date" @change="date = $event.detail.value"><view class="field">{{ date || '选择日期' }}</view></picker>
      <picker mode="time" :value="time" @change="time = $event.detail.value"><view class="field">{{ time }}</view></picker>
      <button v-if="date" class="link" @click="date = ''">清除</button>
    </view>
    <view v-if="error" class="error">{{ error }}</view>
    <button class="primary section" :loading="busy" @click="save">保存任务</button>
  </view>
</template>
