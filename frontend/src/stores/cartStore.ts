import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export interface CartItem {
  key: string
  name: string
  quantity: number
  price: number
}

interface CartState {
  items: CartItem[]
  restaurantId: string | null
  setRestaurant: (id: string) => void
  addItem: (item: Omit<CartItem, 'key'>) => void
  removeItem: (key: string) => void
  clear: () => void
  total: () => number
}

export const useCartStore = create<CartState>()(
  persist(
    (set, get) => ({
      items: [],
      restaurantId: null,
      setRestaurant: (id) => set({ restaurantId: id }),
      addItem: (item) =>
        set((state) => {
          const key = `${item.name}-${item.price}`
          const existing = state.items.find((entry) => entry.key === key)
          return {
            items: existing
              ? state.items.map((entry) =>
                  entry.key === key
                    ? { ...entry, quantity: entry.quantity + item.quantity }
                    : entry,
                )
              : [...state.items, { ...item, key }],
          }
        }),
      removeItem: (key) =>
        set((state) => ({ items: state.items.filter((item) => item.key !== key) })),
      clear: () => set({ items: [], restaurantId: null }),
      total: () => get().items.reduce((sum, item) => sum + item.price * item.quantity, 0),
    }),
    { name: 'tomato-cart' },
  ),
)
