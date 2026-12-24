import { useState } from 'react'
import { createEvalActors } from '../services/evalApi'
import type { EvalActorsResponse } from '../types/api'

export function EvalSetupPage() {
  const [result, setResult] = useState<EvalActorsResponse | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function setup() {
    setLoading(true)
    setError('')
    try {
      setResult(await createEvalActors({
        riders: 2,
        restaurants: 2,
        customers: 2,
        near: { lat: 12.9716, lng: 77.5946 },
        rider_capacity: 2,
      }))
    } catch (caught: any) {
      setError(caught.response?.data?.error?.message || 'Eval actors unavailable')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="rounded-3xl border border-slate-200 bg-white p-6">
      <h2 className="text-xl font-black">Backend test actors</h2>
      <p className="mt-2 text-sm text-slate-500">Creates actual actor IDs and JWT tokens only when EVAL_ENABLED=true.</p>
      <button className="btn-primary mt-5" onClick={setup} disabled={loading}>{loading ? 'Creating...' : 'Create test actors'}</button>
      {error && <p className="mt-4 text-sm text-red-600">{error}</p>}
      {result && (
        <div className="mt-5 grid gap-3">
          {result.customers.map((customer) => (
            <div className="rounded-xl bg-slate-50 p-3 text-xs" key={customer.id}>
              <b>Customer</b> {customer.id}
            </div>
          ))}
          {result.restaurants.map((restaurant) => (
            <div className="rounded-xl bg-slate-50 p-3 text-xs" key={restaurant.id}>
              <b>Restaurant</b> {restaurant.id}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
