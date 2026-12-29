<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { notificationApi } from '@/api'
import { useNotificationStore } from '@/stores/notification'
import type { NotificationType, NotificationVO } from '@/types'
import { formatDateTime } from '@/utils/datetime'

const notifications = useNotificationStore()
const rows = ref<NotificationVO[]>([])
const total = ref(0)
const filter = ref<'all' | 'unread' | 'read'>('all')
const page = ref(1)
const pageSize = 10
const loading = ref(true)
const error = ref(false)
const marking = ref<number | 'all' | null>(null)
let lastRequest = 0

const emptyText = {
  all: '暂无通知',
  unread: '没有未读通知',
  read: '没有已读通知',
}

const typeLabels: Record<NotificationType, string> = {
  TASK_ASSIGNED: '任务指派',
  TASK_STATUS_CHANGED: '状态变更',
  DUE_SOON: '到期提醒',
}

async function load(): Promise<void> {
  const request = ++lastRequest
  loading.value = true
  error.value = false
  try {
    const result = await notificationApi.list({
      unread: filter.value === 'all' ? undefined : filter.value === 'unread',
      pageNum: page.value,
      pageSize,
    })
    if (request !== lastRequest) return
    total.value = result.total
    const lastPage = Math.max(1, Math.ceil(result.total / pageSize))
    if (page.value > lastPage) {
      page.value = lastPage
      return
    }
    rows.value = result.records
  } catch {
    if (request === lastRequest) error.value = true
  } finally {
    if (request === lastRequest) loading.value = false
  }
}

async function markRead(id: number | 'all'): Promise<void> {
  if (marking.value !== null) return
  marking.value = id
  try {
    if (id === 'all') await notificationApi.readAll()
    else await notificationApi.read(id)
    notifications.refresh()
  } catch {
    // 更新失败由统一请求拦截器提示。
  } finally {
    marking.value = null
  }
}

watch(filter, () => { page.value = 1 }, { flush: 'sync' })
watch([filter, page, () => notifications.revision], () => void load(), { immediate: true })
onBeforeUnmount(() => { lastRequest++ })
</script>

<template>
  <div class="rtc-page inbox">
    <div class="rtc-heading">
      <h2>通知中心</h2>
      <p>任务被指派、状态变化时会出现在这里。</p>
    </div>
    <div class="rtc-toolbar inbox__toolbar">
      <el-radio-group v-model="filter" aria-label="通知筛选">
        <el-radio-button value="all">全部</el-radio-button>
        <el-radio-button value="unread">未读</el-radio-button>
        <el-radio-button value="read">已读</el-radio-button>
      </el-radio-group>
      <el-button
        :loading="marking === 'all'"
        :disabled="notifications.unreadCount === 0 || marking !== null"
        @click="markRead('all')"
      >
        全部标为已读
      </el-button>
    </div>

    <div v-loading="loading" :aria-busy="loading" class="rtc-card inbox__panel">
      <div v-if="error" class="rtc-empty" role="status">
        <p>通知加载失败</p>
        <el-button @click="load">重试</el-button>
      </div>
      <div v-else-if="!rows.length" class="rtc-empty" role="status">
        {{ loading ? '正在加载通知…' : emptyText[filter] }}
      </div>
      <ul v-else class="inbox__list" aria-label="通知列表">
        <li v-for="item in rows" :key="item.id" class="inbox__row" :class="{ 'is-unread': item.isRead === 0 }">
          <div class="inbox__info">
            <div class="inbox__meta">
              <span class="inbox__type">{{ typeLabels[item.type] ?? item.title }}</span>
              <span v-if="item.isRead === 0" class="inbox__unread">未读</span>
              <time :datetime="item.createTime">{{ formatDateTime(item.createTime) }}</time>
            </div>
            <h2>{{ item.title }}</h2>
            <p v-if="item.content">{{ item.content }}</p>
          </div>
          <el-button
            v-if="item.isRead === 0"
            link
            type="primary"
            :loading="marking === item.id"
            :disabled="marking !== null"
            @click="markRead(item.id)"
          >
            标为已读
          </el-button>
        </li>
      </ul>
    </div>

    <el-pagination
      v-if="!error && total > pageSize"
      v-model:current-page="page"
      :page-size="pageSize"
      :total="total"
      layout="total, prev, pager, next"
      class="inbox__pager"
    />
  </div>
</template>

<style scoped lang="scss">
.inbox {
  &__toolbar {
    flex-wrap: wrap;
  }

  &__panel {
    overflow: hidden;
  }

  &__list {
    list-style: none;
    padding: 0;
    margin: 0;
  }

  &__row {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 16px 20px 16px 36px;

    & + & {
      border-top: var(--rtc-border);
    }

    // 未读：左侧强调线，底色加深
    &.is-unread {
      background: rgba(223, 195, 145, 0.04);
      border-left: 2px solid var(--rtc-primary);
      padding-left: 34px;

      &::before {
        content: '';
        position: absolute;
        left: 16px;
        top: 50%;
        transform: translateY(-50%);
        width: 5px;
        height: 5px;
        border-radius: 0;
        background: var(--rtc-primary);
      }
    }
  }

  &__info {
    min-width: 0;
    overflow-wrap: anywhere;

    h2 {
      font-family: var(--rtc-font-mono);
      font-size: 13px;
      letter-spacing: 0.02em;
    }

    p {
      margin: 2px 0 0;
      font-size: 11px;
      color: var(--rtc-text-dim);
    }
  }

  &__meta {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 4px 8px;
    margin-bottom: 4px;
    color: var(--rtc-text-dim);
    font-family: var(--rtc-font-mono);
    font-size: 10px;
    letter-spacing: 0.06em;
  }

  &__type,
  &__unread {
    padding: 0 8px;
    line-height: 18px;
    border-radius: 0;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
  }

  &__type {
    border: 1px solid var(--rtc-primary);
    color: var(--rtc-primary);
    background: var(--rtc-primary-soft);
  }

  &__unread {
    border: 1px solid var(--rtc-text-dim);
    color: var(--rtc-text-dim);
    background: transparent;
  }

  &__pager {
    justify-content: flex-end;
    margin-top: 16px;
  }
}
</style>
