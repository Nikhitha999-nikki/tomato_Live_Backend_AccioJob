import { create } from 'zustand'
import type { OrderResponse } from '../types/api'

interface OrderState {
  activeOrder: OrderResponse | null
  history: OrderResponse[]
  setActiveOrder: (order: OrderResponse) => void
  addHistory: (order: OrderResponse) => void
  clear: () => void
}

export const useOrderStore = create<OrderState>((set) => ({
  activeOrder: null,
  history: [],
  setActiveOrder: (order) =>
    set((state) => ({
      activeOrder: order,
      history: state.history.some((entry) => entry.id === order.id)
        ? state.history.map((entry) => (entry.id === order.id ? order : entry))
        : [order, ...state.history],
    })),
  addHistory: (order) =>
    set((state) => ({ history: [order, ...state.history] })),
  clear: () => set({ activeOrder: null, history: [] }),
}))
