import { api } from '../lib/api'
import type { SupportRequest, SupportResponse } from '../types/api'

export async function askSupport(payload: SupportRequest) {
  const response = await api.post<SupportResponse>('/support/ask', payload)
  return response.data
}
