import { api } from '../lib/api'
import type { CreateOrderRequest, OrderResponse } from '../types/api'

export async function createOrder(payload: CreateOrderRequest, idempotencyKey: string) {
  const response = await api.post<OrderResponse>('/orders', payload, {
    headers: { 'Idempotency-Key': idempotencyKey },
  })
  return response.data
}

export async function getOrder(id: string) {
  const response = await api.get<OrderResponse>(`/orders/${id}`)
  return response.data
}

export async function updateOrderStatus(id: string, status: string) {
  const response = await api.post<OrderResponse>(`/orders/${id}/status`, { status })
  return response.data
}
