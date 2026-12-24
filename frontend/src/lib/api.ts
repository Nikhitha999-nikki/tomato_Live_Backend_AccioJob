import axios from 'axios'

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  headers: { 'Content-Type': 'application/json' },
})

api.interceptors.request.use((config) => {
  const stored = localStorage.getItem('tomato-auth')
  if (stored) {
    try {
      const auth = JSON.parse(stored)
      if (auth.state?.token) {
        config.headers.Authorization = `Bearer ${auth.state.token}`
      }
    } catch {
      localStorage.removeItem('tomato-auth')
    }
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('tomato-auth')
    }
    return Promise.reject(error)
  },
)
