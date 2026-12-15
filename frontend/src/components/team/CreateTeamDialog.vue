<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { teamApi } from '@/api'
import type { TeamVO } from '@/types'

const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ created: [team: TeamVO] }>()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({ teamName: '' })

const rules: FormRules<typeof form> = {
  teamName: [
    { required: true, message: '请输入团队名称', trigger: 'blur' },
    { max: 50, message: '团队名称最长 50 个字符', trigger: 'blur' },
  ],
}

watch(visible, (open) => {
  if (open) {
    form.teamName = ''
    formRef.value?.clearValidate()
  }
})

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  submitting.value = true
  try {
    const team = await teamApi.create({ teamName: form.teamName.trim() })
    ElMessage.success('团队已创建，你是该团队的所有者')
    visible.value = false
    emit('created', team)
  } catch {
    // 错误已由拦截器提示
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-dialog v-model="visible" title="创建团队" width="420px" :close-on-click-modal="false" append-to-body>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
      <el-form-item label="TEAM NAME" prop="teamName">
        <el-input v-model="form.teamName" placeholder="团队名称" maxlength="50" @keyup.enter="submit" />
      </el-form-item>
    </el-form>
    <p class="hint">创建后你自动成为所有者，并获得一个 6 位邀请码用于邀请成员。</p>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">创建</el-button>
    </template>
  </el-dialog>
</template>

<style scoped lang="scss">
.hint {
  margin: 0;
  font-size: 13px;
  color: var(--rtc-steel);
}
</style>
