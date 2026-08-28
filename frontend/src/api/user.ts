import { http } from './http'

export interface CurrentUser {
  openid: string
  sessionId?: string
  loginTime: string
}

export function fetchCurrentUser() {
  return http.get<CurrentUser>('/api/user/me').then((res) => res.data)
}
