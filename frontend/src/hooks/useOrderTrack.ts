import { useEffect, useRef, useState } from 'react'
import { useAuthStore } from '../stores/authStore'

export interface TrackSnapshot {
  orderId: string
  status: string
  riderId?: string
  etaSeconds?: number
  lat?: number
  lng?: number
}

export function useOrderTrack(orderId: string | null) {
  const token = useAuthStore((state) => state.token)
  const [snapshot, setSnapshot] = useState<TrackSnapshot | null>(null)
  const [connected, setConnected] = useState(false)
  const [error, setError] = useState('')
  const controllerRef = useRef<AbortController | null>(null)

  useEffect(() => {
    if (!orderId || !token) return
    const controller = new AbortController()
    controllerRef.current = controller
    setError('')

    async function connect() {
      try {
        const response = await fetch(`/api/orders/${orderId}/track`, {
          headers: { Authorization: `Bearer ${token}` },
          signal: controller.signal,
        })
        if (!response.ok || !response.body) {
          const status = response.status
          if (status === 401 || status === 403 || status === 404) {
            throw new Error(`Tracking unavailable (${status})`)
          }
          throw new Error(`Tracking disconnected (${status})`)
        }
        setConnected(true)
        const reader = response.body.getReader()
        const decoder = new TextDecoder()
        let buffer = ''
        while (true) {
          const { done, value } = await reader.read()
          if (done) break
          buffer += decoder.decode(value, { stream: true })
          const blocks = buffer.split('\n\n')
          buffer = blocks.pop() || ''
          for (const block of blocks) {
            const dataLine = block
              .split('\n')
              .find((line) => line.startsWith('data:'))
            if (!dataLine) continue
            try {
              const payload = JSON.parse(dataLine.slice(5).trim())
              setSnapshot((current) => ({ ...current, ...payload }))
            } catch {
              // Ignore incomplete SSE frames.
            }
          }
        }
      } catch (caught) {
        if (!controller.signal.aborted) {
          setConnected(false)
          const message = caught instanceof Error ? caught.message : 'Tracking disconnected'
          setError(message)
          if (!/(401|403|404)/.test(message)) {
            window.setTimeout(() => {
              if (!controller.signal.aborted) connect()
            }, 3000)
          }
        }
      }
    }
    connect()
    return () => controller.abort()
  }, [orderId, token])

  return { snapshot, connected, error }
}
