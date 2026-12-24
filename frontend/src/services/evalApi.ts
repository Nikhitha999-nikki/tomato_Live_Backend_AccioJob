import { api } from '../lib/api'
import type { EvalActorsResponse } from '../types/api'

export async function createEvalActors(payload: {
  riders: number
  restaurants: number
  customers: number
  near: { lat: number; lng: number }
  rider_capacity: number
}) {
  const response = await api.post<EvalActorsResponse>('/eval/actors', payload)
  return response.data
}
