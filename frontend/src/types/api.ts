export type Role = 'CUSTOMER' | 'RESTAURANT' | 'RIDER' | 'ADMIN'

export interface LoginRequest {
  id: string
  password: string
}

export interface LoginResponse {
  id: string
  role: Role
  token: string
}

export interface LocationRequest {
  lat: number
  lng: number
}

export interface CreateOrderRequest {
  restaurantId: string
  items: unknown[]
  total: number
  deliveryAddress?: string
  restaurantLocation?: LocationRequest
  deliveryLocation?: LocationRequest
}

export interface OrderResponse {
  id: string
  customerId: string
  restaurantId: string
  status: string
  paymentStatus: string
  total: number
  items: unknown[]
  deliveryAddress?: string
  riderId?: string
  etaSeconds?: number
  createdAt: string
  updatedAt: string
}

export interface RiderOffer {
  offer_id: string
  order_id: string
}

export interface EvalActorsResponse {
  riders: Array<{ id: string; token: string; capacity: number }>
  restaurants: Array<{ id: string; token: string }>
  customers: Array<{ id: string; token: string }>
}

export interface SupportRequest {
  question: string
  orderId?: string
}

export interface SupportResponse {
  answer: string
  toolsUsed: string[]
  orderId?: string
  status?: string
}

export interface ApiError {
  error: {
    code: string
    message: string
  }
}
