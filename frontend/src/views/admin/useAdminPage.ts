import { onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import type { PageQuery, PageResult } from '@/types'

export function useAdminPage<T, F>(fetchPage: (query: PageQuery, filter: F | undefined) => Promise<PageResult<T>>) {
  const page = ref(1)
  const pageSize = 10
  const filter = shallowRef<F>()
  const rows = shallowRef<T[]>([])
  const total = ref(0)
  const error = ref('')
  const loading = ref(true)
  let revision = 0

  async function load() {
    const request = ++revision
    loading.value = true
    error.value = ''
    try {
      const result = await fetchPage({ pageNum: page.value, pageSize }, filter.value)
      if (request !== revision) return
      const last = Math.max(1, Math.ceil(result.total / pageSize))
      if (page.value > last) {
        page.value = last
        return
      }
      rows.value = result.records
      total.value = result.total
    } catch (failure) {
      if (request === revision) error.value = failure instanceof Error ? failure.message : '加载失败'
    } finally {
      if (request === revision) loading.value = false
    }
  }

  function search(value?: F) {
    filter.value = value
    if (page.value === 1) void load()
    else page.value = 1
  }

  watch(page, () => void load(), { immediate: true })
  onBeforeUnmount(() => { revision++ })
  return { page, pageSize, rows, total, error, loading, load, search }
}
