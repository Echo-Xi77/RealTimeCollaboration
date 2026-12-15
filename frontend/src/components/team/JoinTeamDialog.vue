<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { teamApi } from '@/api'
import type { TeamVO } from '@/types'

const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ joined: [team: TeamVO] }>()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({ inviteCode: '' })

const rules: FormRules<typeof form> = {
  inviteCode: [
    { required: true, message: '请输入邀请码', trigger: 'blur' },
    { pattern: /^\d{6}$/, message: '邀请码是 6 位数字', trigger: 'blur' },
  ],
}

watch(visible, (open) => {
  if (open) {
    form.inviteCode = ''
    formRef.value?.clearValidate()
  }
})

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return
  submitting.value = true
  try {
    const team = await teamApi.join({ inviteCode: form.inviteCode })
    ElMessage.success(`已加入「${team.teamName}」`)
    visible.value = false
    emit('joined', team)
  } catch {
    // 邀请码不存在等由拦截器提示
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-dialog v-model="visible" title="加入团队" width="420px" :close-on-click-modal="false" append-to-body>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
      <el-form-item label="INVITE CODE" prop="inviteCode">
        <el-input
          v-model="form.inviteCode"
          placeholder="6 位数字邀请码"
          maxlength="6"
          class="code-input"
          @keyup.enter="submit"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">加入</el-button>
    </template>
  </el-dialog>
</template>

<style scoped lang="scss">
.code-input :deep(input) {
  font-family: var(--rtc-font-mono);
  font-size: 18px;
  letter-spacing: 0.4em;
}
</style>
