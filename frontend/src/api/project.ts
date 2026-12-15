import { http } from '@/utils/http'
import type { ProjectCreateRequest, ProjectUpdateRequest, ProjectVO } from '@/types'

export const projectApi = {
  /** 后端新增：单个进行中项目，需为所属团队成员；不存在或已归档为 404 */
  get: (id: number, silent = false) => http.get<ProjectVO>(`/projects/${id}`, undefined, { silent }),
  create: (body: ProjectCreateRequest) => http.post<ProjectVO>('/projects', body),
  /** 只返回进行中项目 */
  list: (teamId: number, silent = false) => http.get<ProjectVO[]>('/projects', { teamId }, { silent }),
  update: (id: number, body: ProjectUpdateRequest) => http.put<ProjectVO>(`/projects/${id}`, body),
  /** 归档后不可见也不可恢复 */
  archive: (id: number) => http.put<null>(`/projects/${id}/archive`),
}
