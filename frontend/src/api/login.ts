import { http } from './http'

export type LoginStatus = 'WAIT_SCAN' | 'SCANNED' | 'LOGIN_SUCCESS' | 'EXPIRED'

export interface LoginCreateParams {
  clientId?: string
  redirectUri?: string
  state?: string
}

export interface LoginCreateResponse {
  sessionId: string
  qrCodeUrl: string
  clientId?: string
  redirectUri?: string
  state?: string
}

export interface LoginStatusResponse {
  status: LoginStatus
  token?: string
  clientId?: string
  redirectUri?: string
  state?: string
}

export interface LoginVerifyResponse {
  success: boolean
  token: string
  clientId?: string
  redirectUri?: string
  state?: string
}

/**
 * Create a login QR session.
 * Pass clientId/redirectUri/state if integrating from a Shurong Innovation product.
 */
export function createLogin(params?: LoginCreateParams) {
  return http.post<LoginCreateResponse>('/api/login/create', params ?? {}).then((res) => res.data)
}

export function queryLoginStatus(sessionId: string) {
  return http.get<LoginStatusResponse>(`/api/login/status/${sessionId}`).then((res) => res.data)
}

export function verifyLoginCode(sessionId: string, code: string) {
  return http.post<LoginVerifyResponse>('/api/login/verify', { sessionId, code }).then((res) => res.data)
}

export function mockScan(sessionId: string) {
  return http.post('/api/dev/mock-scan', { sessionId, openid: '' }).then((res) => res.data)
}
