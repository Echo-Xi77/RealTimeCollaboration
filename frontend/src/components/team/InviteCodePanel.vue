<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { CopyDocument, Refresh } from '@element-plus/icons-vue'
import { teamApi } from '@/api'
import { copyText } from '@/utils/clipboard'

const props = defineProps<{ teamId: number; inviteCode: string | null }>()
const emit = defineEmits<{ changed: [] }>()

const regenerating = ref(false)

async function copy() {
  if (!props.inviteCode) return
  const copied = await copyText(props.inviteCode)
  if (copied) ElMessage.success('邀请码已复制')
  else ElMessage.warning('复制失败，请手动选中邀请码')
}

async function regenerate() {
  try {
    await ElMessageBox.confirm('重置后旧邀请码立即失效，已加入的成员不受影响。确定重置？', '重置邀请码', {
      type: 'warning',
      confirmButtonText: '重置',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  regenerating.value = true
  try {
    await teamApi.regenerateInviteCode(props.teamId)
    ElMessage.success('邀请码已重置')
    emit('changed')
  } catch {
    // 错误已由拦截器提示
  } finally {
    regenerating.value = false
  }
}
</script>

<template>
  <section class="rtc-card invite">
    <div>
      <p class="invite__title">团队邀请码（只有所有者能看到）</p>
      <p class="invite__code" aria-label="团队邀请码">{{ inviteCode ?? '——' }}</p>
      <p class="invite__hint">把邀请码发给同事，对方在「凭邀请码加入」里输入即可，默认成为普通成员。</p>
    </div>
    <div class="invite__actions">
      <el-button :icon="CopyDocument" :disabled="!inviteCode" @click="copy">复制</el-button>
      <el-button :icon="Refresh" :loading="regenerating" @click="regenerate">重置</el-button>
    </div>
  </section>
</template>

<style scoped lang="scss">
// 邀请码是这个页面最需要被看见的东西：放大，放在浅黄底的圆角块里
.invite {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 20px 24px;
  margin-bottom: 24px;

  &__title {
    margin: 0;
    font-weight: 800;
  }

  &__code {
    display: inline-block;
    margin: 10px 0;
    padding: 4px 8px 4px 20px;
    border-radius: var(--rtc-radius-lg);
    background: var(--rtc-sun-soft);
    color: var(--rtc-ink);
    font-size: 34px;
    font-weight: 900;
    letter-spacing: 0.3em;
    line-height: 1.3;
  }

  &__hint {
    margin: 0;
    font-size: 13px;
    color: var(--rtc-steel);
  }

  &__actions {
    display: flex;
    gap: 8px;
    flex: none;
  }
}
</style>
