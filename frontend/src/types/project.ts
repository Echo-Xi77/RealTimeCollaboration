export interface ProjectCreateRequest {
  teamId: number
  projectName: string
  description?: string | null
}

export interface ProjectUpdateRequest {
  projectName: string
  description?: string | null
}

export interface ProjectVO {
  id: number
  teamId: number
  projectName: string
  description: string | null
  /** 列表只返回进行中项目，恒为 1 */
  status: number
  total: number
  done: number
}
