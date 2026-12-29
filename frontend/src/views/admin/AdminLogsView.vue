<script setup lang="ts">
import { computed, ref } from 'vue'
import { logApi } from '@/api'
import type { OperationLogVO } from '@/types'
import { formatDateTime } from '@/utils/datetime'
import { useAdminPage } from './useAdminPage'

const userId = ref<number>()
const target = ref<OperationLogVO>()
const open = ref(false)
const { page, pageSize, rows, total, error, loading, load, search } = useAdminPage<OperationLogVO, number>(
  (query, filter) => logApi.page({ ...query, userId: filter }, true),
)

const detail = computed(() => {
  const raw = target.value?.detail
  if (!raw) return '暂无事件详情'
  try {
    return JSON.stringify(JSON.parse(raw), null, 2)
  } catch {
    return raw
  }
})

function showDetails(row: OperationLogVO) {
  target.value = row
  open.value = true
}
</script>

<template>
  <div class="rtc-page admin-page">
    <form class="rtc-toolbar admin-page__search" @submit.prevent="search(userId || undefined)">
      <label class="admin-page__field">
        用户 ID
        <el-input-number v-model="userId" :min="1" :precision="0" :controls="false" placeholder="全部用户" />
      </label>
      <el-button type="primary" native-type="submit">筛选</el-button>
      <el-button @click="userId = undefined; search()">重置</el-button>
    </form>
    <div v-loading="loading" :aria-busy="loading" class="rtc-card admin-page__table">
      <div v-if="error" class="rtc-empty" role="status">
        <p>{{ error }}</p><el-button @click="load">重试</el-button>
      </div>
      <el-table class="rtc-records" v-else :data="rows" row-key="id" :scrollbar-tabindex="0" :empty-text="loading ? '正在加载日志…' : '没有符合条件的记录'">
        <el-table-column prop="id" label="ID" class-name="field-ID" width="70" />
        <el-table-column prop="userId" label="用户 ID" class-name="field-用户ID" width="95" />
        <el-table-column prop="action" label="事件" class-name="field-事件" min-width="165" show-overflow-tooltip />
        <el-table-column label="发生时间" class-name="field-发生时间" min-width="155">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="详情" class-name="record-actions" width="105">
          <template #default="{ row }">
            <el-button type="primary" link @click="showDetails(row as OperationLogVO)">查看详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <el-pagination
      v-if="!error && total > pageSize" v-model:current-page="page" :page-size="pageSize"
      :total="total" :pager-count="5" layout="total, prev, pager, next" class="admin-page__pager"
    />
    <el-dialog v-model="open" title="事件详情" width="min(640px, calc(100vw - 24px))" class="admin-page">
      <p v-if="target"><code>{{ target.action }}</code> · 用户 {{ target.userId }} · {{ formatDateTime(target.createTime) }}</p>
      <pre class="admin-page__details" tabindex="0">{{ detail }}</pre>
    </el-dialog>
  </div>
</template>

<style src="./admin.scss" lang="scss"></style>
