import { http } from '@/utils/http'
import type { AuthInfoVO, CaptchaChallenge, LoginRequest, LoginVO, PasswordRequest, RegisterRequest } from '@/types'

export const authApi = {
  register: (body: RegisterRequest) => http.post<null>('/auth/register', body),
  captcha: () => http.get<CaptchaChallenge>('/auth/captcha'),
  login: (body: LoginRequest) => http.post<LoginVO>('/auth/login', body),
  info: (silent = false) => http.get<AuthInfoVO>('/auth/info', undefined, { silent }),
  updatePassword: (body: PasswordRequest) => http.put<null>('/auth/password', body),
}
