<script setup lang="ts">
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

// 仅开发环境可见（/dev/theme）。用来目检 Element Plus 主题覆盖与设计 token。
const swatches = [
  ['paper', '--rtc-paper'],
  ['paper-2', '--rtc-paper-2'],
  ['card', '--rtc-card'],
  ['ink', '--rtc-ink'],
  ['steel', '--rtc-steel'],
  ['rule', '--rtc-rule'],
  ['primary', '--rtc-primary'],
  ['amber', '--rtc-amber'],
  ['stamp', '--rtc-stamp'],
  ['olive', '--rtc-olive'],
] as const

const fwSwatches = [
  ['peach', '--fw-peach'],
  ['pink', '--fw-pink'],
  ['coat', '--fw-coat'],
  ['scarf', '--fw-scarf'],
  ['navy', '--fw-navy'],
  ['eye', '--fw-eye'],
  ['cream', '--fw-cream'],
] as const

const form = reactive({ name: '', level: 'MEMBER', due: '' })
const dialog = ref(false)
const page = ref(1)
const rows = [
  { id: 1, title: '梳理接口清单', status: 'DONE', priority: 3 },
  { id: 2, title: '搭建前端脚手架', status: 'DOING', priority: 2 },
  { id: 3, title: '设计番茄钟场景', status: 'TODO', priority: 1 },
]
const tagType = (s: string) => (s === 'DONE' ? 'success' : s === 'DOING' ? 'primary' : 'info')

async function confirmBox() {
  await ElMessageBox.confirm('归档后项目不可恢复，确定继续？', '归档项目', { type: 'warning' }).catch(() => null)
}
</script>

<template>
  <main class="preview">
    <header>
      <p class="rtc-label">DEV / THEME PREVIEW</p>
      <h1>主题预览</h1>
      <p class="preview__note">设计规范未提供，当前为临时 token。规范到位后只改 styles/element/index.scss 与 styles/tokens.scss。</p>
    </header>

    <section class="rtc-card block">
      <h2>色板</h2>
      <div class="swatches">
        <div v-for="[name, v] in swatches" :key="name" class="swatch">
          <span class="swatch__chip" :style="{ background: `var(${v})` }" />
          <span class="mono">{{ name }}</span>
        </div>
      </div>
    </section>

    <section class="rtc-card block">
      <h2>按钮 / 标签</h2>
      <div class="row">
        <el-button>默认</el-button>
        <el-button type="primary">主要</el-button>
        <el-button type="success">成功</el-button>
        <el-button type="warning">警告</el-button>
        <el-button type="danger">危险</el-button>
        <el-button disabled>禁用</el-button>
        <el-tag>TODO</el-tag>
        <el-tag type="primary">DOING</el-tag>
        <el-tag type="success">DONE</el-tag>
        <el-tag type="danger">OVERDUE</el-tag>
      </div>
    </section>

    <section class="rtc-card block">
      <h2>表单</h2>
      <el-form label-position="top" :model="form" class="form">
        <el-form-item label="TASK TITLE">
          <el-input v-model="form.name" placeholder="任务标题" />
        </el-form-item>
        <el-form-item label="LEVEL">
          <el-select v-model="form.level">
            <el-option label="MANAGER" value="MANAGER" />
            <el-option label="MEMBER" value="MEMBER" />
          </el-select>
        </el-form-item>
        <el-form-item label="DUE">
          <el-date-picker v-model="form.due" type="datetime" placeholder="截止时间" />
        </el-form-item>
      </el-form>
    </section>

    <section class="rtc-card block">
      <h2>表格 / 分页</h2>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="TITLE" />
        <el-table-column label="STATUS" width="120">
          <template #default="{ row }"><el-tag :type="tagType(row.status)">{{ row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="priority" label="PRI" width="80" />
      </el-table>
      <el-pagination v-model:current-page="page" :total="45" layout="prev, pager, next" class="pager" />
    </section>

    <section class="rtc-card block">
      <h2>反馈</h2>
      <div class="row">
        <el-button @click="ElMessage.success('操作成功')">Message</el-button>
        <el-button @click="dialog = true">Dialog</el-button>
        <el-button @click="confirmBox">MessageBox</el-button>
      </div>
      <el-dialog v-model="dialog" title="示例弹窗" width="420px">弹窗内容示例。</el-dialog>
    </section>

    <section class="block focus-world fw">
      <h2>FOCUS WORLD 独立配色</h2>
      <div class="swatches">
        <div v-for="[name, v] in fwSwatches" :key="name" class="swatch">
          <span class="swatch__chip" :style="{ background: `var(${v})` }" />
          <span class="mono">{{ name }}</span>
        </div>
      </div>
    </section>
  </main>
</template>

<style scoped lang="scss">
.preview {
  max-width: 880px;
  margin: 0 auto;
  padding: 32px 24px 64px;
  display: grid;
  gap: 20px;

  h1 {
    font-size: 28px;
  }
  h2 {
    font-size: 16px;
    margin-bottom: 14px;
  }
  &__note {
    color: var(--rtc-steel);
    margin: 6px 0 0;
  }
}
.block {
  padding: 20px 24px;
}
.row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}
.swatches {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
}
.swatch {
  display: grid;
  gap: 4px;
  font-size: 12px;
  &__chip {
    width: 64px;
    height: 40px;
    border: var(--rtc-border-strong);
  }
}
.form {
  max-width: 360px;
}
.pager {
  margin-top: 14px;
}
.fw {
  background: var(--fw-cream);
  border: 2px solid var(--fw-navy);
  border-radius: 16px;
  color: var(--fw-navy);
}
</style>
