import { http } from '@/utils/http'
import type { FocusFinishRequest, FocusMyVO, FocusStartRequest, FocusVO } from '@/types'

export const focusApi = {
  start: (body: FocusStartRequest) => http.post<FocusVO>('/focus/start', body),
  /** 重复结束会返回已有结果，不会报错 */
  finish: (body: FocusFinishRequest) => http.post<FocusVO>('/focus/finish', body),
  my: () => http.get<FocusMyVO>('/focus/my', undefined, { silent: true }),
}
