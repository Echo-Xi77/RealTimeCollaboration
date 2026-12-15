<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { taskApi } from '@/api'
import { TASK_TRANSITIONS, type TaskStatus } from '@/types'

const props = defineProps<{
  taskId: number
  status: TaskStatus
  title: string
  /** 只有指派人本人或 OWNER/MANAGER 能改状态（以服务端校验为准） */
  canChange: boolean
}>()
const emit = defineEmits<{ changed: [] }>()

const busy = ref(false)
// 状态机：TODO→DOING，DOING→TODO，DOING→DONE，DONE 是终态
const allowed = computed(() => (props.canChange ? TASK_TRANSITIONS[props.status] : []))

async function move(target: TaskStatus) {
  if (target === 'DONE') {
    try {
      await ElMessageBox.confirm(`标记「${props.title}」为已完成？完成后不能重新打开。`, '完成任务', {
        type: 'warning',
        confirmButtonText: '完成',
        cancelButtonText: '取消',
      })
    } catch {
      return
    }
  }
  busy.value = true
  try {
    await taskApi.updateStatus(props.taskId, { status: target })
    ElMessage.success(target === 'DONE' ? '任务已完成' : target === 'DOING' ? '任务已开始' : '已退回待办')
  } catch {
    // 错误已由拦截器提示，仍然刷新以显示最新状态
  } finally {
    busy.value = false
    emit('changed')
  }
}
</script>

<template>
  <span class="actions">
    <el-button v-if="allowed.includes('DOING') && status === 'TODO'" link type="primary" :disabled="busy" @click="move('DOING')">开始</el-button>
    <el-button v-if="allowed.includes('DONE')" link type="success" :disabled="busy" @click="move('DONE')">完成</el-button>
    <el-button v-if="allowed.includes('TODO')" link :disabled="busy" @click="move('TODO')">退回待办</el-button>
  </span>
</template>

<style scoped lang="scss">
.actions {
  display: inline-flex;
  flex-wrap: wrap;
  gap: 4px;
}
</style>
