import { api } from '../lib/api'
import type { LoginRequest, LoginResponse } from '../types/api'

export async function login(payload: LoginRequest) {
  const response = await api.post<LoginResponse>('/auth/login', payload)
  return response.data
}
