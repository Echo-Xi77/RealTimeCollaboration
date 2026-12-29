<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useNarrowScreen } from '@/composables/useNarrowScreen'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { taskApi } from '@/api'
import type { TaskPriority, TaskRequest, TaskVO, TeamMemberVO } from '@/types'

const props = defineProps<{
  projectId: number
  members: TeamMemberVO[]
  /** 编辑时传入，创建时为 null */
  task: TaskVO | null
  /** 创建任务时默认指派给自己 */
  selfId: number | null
}>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ saved: [] }>()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const editing = computed(() => props.task !== null)
const nativeDate = useNarrowScreen()

const form = reactive<{
  title: string
  description: string
  assigneeId: number | null
  priority: TaskPriority
  dueTime: string | null
}>({ title: '', description: '', assigneeId: null, priority: 2, dueTime: null })

const rules: FormRules<typeof form> = {
  title: [
    { required: true, message: '请输入任务标题', trigger: 'blur' },
    { max: 100, message: '任务标题最长 100 个字符', trigger: 'blur' },
  ],
  description: [{ max: 1000, message: '任务描述最长 1000 个字符', trigger: 'blur' }],
  assigneeId: [{ required: true, message: '请选择指派人', trigger: 'change' }],
}

watch(visible, (open) => {
  if (!open) return
  const task = props.task
  form.title = task?.title ?? ''
  form.description = task?.description ?? ''
  form.assigneeId = task?.assigneeId ?? props.members.find((m) => m.userId === props.selfId)?.userId ?? null
  form.priority = task?.priority ?? 2
  form.dueTime = task?.dueTime ? task.dueTime.slice(0, 19) : null
  formRef.value?.clearValidate()
})

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false)) || submitting.value || form.assigneeId === null) return
  submitting.value = true
  // 后端修改接口是全量覆盖：description、dueTime 传 null 表示清空
  const body: TaskRequest = {
    projectId: props.projectId,
    title: form.title.trim(),
    description: form.description.trim() || null,
    assigneeId: form.assigneeId,
    priority: form.priority,
    dueTime: form.dueTime?.length === 16 ? form.dueTime + ':00' : form.dueTime || null,
  }
  try {
    if (props.task) {
      await taskApi.update(props.task.id, body)
      ElMessage.success('任务已更新')
    } else {
      await taskApi.create(body)
      ElMessage.success('任务已创建')
    }
    visible.value = false
    emit('saved')
  } catch {
    // 错误已由拦截器提示
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-dialog
    v-model="visible"
    :title="editing ? '编辑任务' : '新建任务'"
    width="520px"
    :close-on-click-modal="false"
    append-to-body
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
      <el-form-item label="任务标题" prop="title">
        <el-input v-model="form.title" placeholder="任务标题" maxlength="100" />
      </el-form-item>
      <el-form-item label="任务描述" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="4"
          maxlength="1000"
          show-word-limit
          placeholder="任务描述（可选）"
        />
      </el-form-item>
      <el-form-item label="指派给" prop="assigneeId">
        <el-select v-model="form.assigneeId" placeholder="选择指派人" style="width: 100%">
          <el-option v-for="m in members" :key="m.userId" :label="`${m.nickname}（@${m.username}）`" :value="m.userId" />
        </el-select>
      </el-form-item>
      <el-form-item label="优先级" prop="priority">
        <el-radio-group v-model="form.priority">
          <el-radio-button :value="1">低</el-radio-button>
          <el-radio-button :value="2">中</el-radio-button>
          <el-radio-button :value="3">高</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="截止时间" prop="dueTime">
        <input
          v-if="nativeDate"
          v-model="form.dueTime"
          class="task-date"
          type="datetime-local"
          step="1"
          aria-label="截止时间"
        />
        <el-date-picker
          v-else
          v-model="form.dueTime"
          type="datetime"
          value-format="YYYY-MM-DDTHH:mm:ss"
          placeholder="截止时间（可选）"
          clearable
          style="width: 100%"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">{{ editing ? '保存' : '创建' }}</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.task-date {
  color-scheme: dark;
  background: var(--rtc-bg);
  color: var(--rtc-text);
  border: var(--rtc-border-strong);
  border-radius: var(--rtc-radius);
  font-size: 16px;
  min-height: 44px;
  min-width: 0;
  width: 100%;
  padding: 6px 10px;
}
</style>
