<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { projectApi } from '@/api'
import type { ProjectVO } from '@/types'

const props = defineProps<{ teamId: number; project: ProjectVO | null }>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ saved: [] }>()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({ projectName: '', description: '' })
const editing = computed(() => props.project !== null)

const rules: FormRules<typeof form> = {
  projectName: [
    { required: true, message: '请输入项目名称', trigger: 'blur' },
    { max: 100, message: '项目名称最长 100 个字符', trigger: 'blur' },
  ],
  description: [{ max: 500, message: '项目描述最长 500 个字符', trigger: 'blur' }],
}

watch(visible, (open) => {
  if (!open) return
  form.projectName = props.project?.projectName ?? ''
  form.description = props.project?.description ?? ''
  formRef.value?.clearValidate()
})

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  submitting.value = true
  const body = { projectName: form.projectName.trim(), description: form.description.trim() || null }
  try {
    if (props.project) {
      await projectApi.update(props.project.id, body)
      ElMessage.success('项目已更新')
    } else {
      await projectApi.create({ teamId: props.teamId, ...body })
      ElMessage.success('项目已创建')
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
    :title="editing ? '编辑项目' : '创建项目'"
    width="480px"
    :close-on-click-modal="false"
    append-to-body
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
      <el-form-item label="PROJECT NAME" prop="projectName">
        <el-input v-model="form.projectName" placeholder="项目名称" maxlength="100" />
      </el-form-item>
      <el-form-item label="DESCRIPTION" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="4"
          maxlength="500"
          show-word-limit
          placeholder="项目描述（可选）"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">{{ editing ? '保存' : '创建' }}</el-button>
    </template>
  </el-dialog>
</template>
