import { http } from '@/utils/http'
import type {
  MyTaskListQuery,
  MyTaskVO,
  PageResult,
  TaskListQuery,
  TaskRequest,
  TaskStatusRequest,
  TaskVO,
} from '@/types'

export const taskApi = {
  create: (body: TaskRequest) => http.post<TaskVO>('/tasks', body),
  /** 全量覆盖，所有必填字段都要带上 */
  update: (id: number, body: TaskRequest) => http.put<TaskVO>(`/tasks/${id}`, body),
  list: (query: TaskListQuery) => http.get<PageResult<TaskVO>>('/tasks', query),
  /** 后端新增：指派给我的任务（跨项目），未完成在前，按截止时间升序 */
  mine: (query: MyTaskListQuery) => http.get<PageResult<MyTaskVO>>('/tasks/mine', query),
  updateStatus: (id: number, body: TaskStatusRequest) => http.put<TaskVO>(`/tasks/${id}/status`, body),
}
