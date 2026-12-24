import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import type { Role } from '../types/api'

interface AuthState {
  id: string | null
  role: Role | null
  token: string | null
  setAuth: (id: string, role: Role, token: string) => void
  logout: () => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      id: null,
      role: null,
      token: null,
      setAuth: (id, role, token) => set({ id, role, token }),
      logout: () => set({ id: null, role: null, token: null }),
    }),
    { name: 'tomato-auth' },
  ),
)
