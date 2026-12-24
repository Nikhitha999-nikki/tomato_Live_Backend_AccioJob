import { useEffect, useState } from 'react'
import { Clock3, MapPin, PackageCheck, Radio } from 'lucide-react'
import { Unavailable } from '../components/Unavailable'
import { useAuthStore } from '../stores/authStore'
import { acceptOffer, getOffers, updateLocation } from '../services/ridersApi'
import { getOrder, updateOrderStatus } from '../services/ordersApi'
import type { OrderResponse } from '../types/api'
import type { RiderOffer } from '../types/api'
import { EvalSetupPage } from './EvalSetupPage'

export function RestaurantPage() {
  const [orderId, setOrderId] = useState('')
  const [order, setOrder] = useState<OrderResponse | null>(null)
  const [message, setMessage] = useState('')
  const [loading, setLoading] = useState(false)

  async function loadOrder() {
    if (!orderId.trim()) {
      setMessage('Enter an order ID')
      return
    }
    setLoading(true)
    setMessage('')
    try {
      setOrder(await getOrder(orderId.trim()))
    } catch (caught: any) {
      setOrder(null)
      setMessage(caught.response?.data?.error?.message || 'Could not load order')
    } finally {
      setLoading(false)
    }
  }

  async function markReady() {
    if (!order) return
    setLoading(true)
    setMessage('')
    try {
      setOrder(await updateOrderStatus(order.id, 'READY'))
      setMessage('Order marked READY')
    } catch (caught: any) {
      setMessage(caught.response?.data?.error?.message || 'Could not update order')
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="mx-auto max-w-5xl px-4 py-10">
      <h1 className="text-3xl font-black">Restaurant dashboard</h1>
      <div className="mt-6 space-y-4">
        <div className="rounded-3xl border border-slate-200 bg-white p-6">
          <h2 className="font-black">Order lookup</h2>
          <div className="mt-4 flex flex-col gap-3 sm:flex-row">
            <input
              className="field-input mt-0 flex-1"
              value={orderId}
              onChange={(event) => setOrderId(event.target.value)}
              placeholder="Order ID"
            />
            <button className="btn-secondary" onClick={loadOrder} disabled={loading}>
              <PackageCheck size={17} /> Load order
            </button>
          </div>
          {message && <p className="mt-3 text-sm text-slate-600">{message}</p>}
          {order && (
            <div className="mt-5 rounded-2xl bg-slate-50 p-5">
              <div className="grid gap-3 sm:grid-cols-3">
                <div><p className="text-xs text-slate-500">Order</p><p className="font-bold">{order.id}</p></div>
                <div><p className="text-xs text-slate-500">Status</p><p className="font-bold">{order.status}</p></div>
                <div><p className="text-xs text-slate-500">Payment</p><p className="font-bold">{order.paymentStatus}</p></div>
              </div>
              {order.status === 'ACCEPTED' && (
                <button className="btn-primary mt-5" onClick={markReady} disabled={loading}>
                  Mark READY
                </button>
              )}
            </div>
          )}
        </div>
        <Unavailable title="Incoming order list unavailable" detail="The backend has no restaurant order-list endpoint." />
        <Unavailable title="Restaurant accept/reject unavailable" detail="The backend only exposes order status updates; reject and menu CRUD endpoints do not exist." />
      </div>
    </main>
  )
}

export function RiderPage() {
  const { id } = useAuthStore()
  const [offers, setOffers] = useState<RiderOffer[]>([])
  const [activeOrder, setActiveOrder] = useState<OrderResponse | null>(null)
  const [message, setMessage] = useState('')
  const [autoPing, setAutoPing] = useState(false)

  async function refresh() {
    if (!id) return
    try { setOffers(await getOffers(id)); setMessage('') }
    catch (caught: any) { setMessage(caught.response?.data?.error?.message || 'Could not load offers') }
  }

  async function sendLocation() {
    if (!id) return
    try {
      await updateLocation(id, { lat: 12.9716, lng: 77.5946 })
      setMessage('Location updated')
      await refresh()
    } catch (caught: any) { setMessage(caught.response?.data?.error?.message || 'Could not update location') }
  }

  async function accept(offerId: string) {
    if (!id) return
    try {
      const accepted = await acceptOffer(id, offerId)
      setActiveOrder(await getOrder(accepted.order_id))
      await refresh()
      setMessage('Delivery offer accepted')
    }
    catch (caught: any) { setMessage(caught.response?.data?.error?.message || 'Could not accept offer') }
  }

  async function updateDeliveryStatus(status: 'PICKED_UP' | 'DELIVERED') {
    if (!activeOrder) return
    try {
      setActiveOrder(await updateOrderStatus(activeOrder.id, status))
      setMessage(`Order marked ${status}`)
    } catch (caught: any) {
      setMessage(caught.response?.data?.error?.message || 'Could not update delivery status')
    }
  }

  useEffect(() => { refresh() }, [id])
  useEffect(() => {
    if (!autoPing) return
    const interval = window.setInterval(() => {
      sendLocation()
    }, 5000)
    return () => window.clearInterval(interval)
  }, [autoPing, id])

  return (
    <main className="mx-auto max-w-5xl px-4 py-10">
      <div className="flex items-center justify-between">
        <div><p className="text-sm font-bold text-tomato-500">Rider workspace</p><h1 className="text-3xl font-black">Deliveries</h1></div>
        <div className="flex gap-2">
          <button className="btn-secondary" onClick={() => setAutoPing((value) => !value)}>
            <Radio size={17} /> {autoPing ? 'Stop pings' : 'Start pings'}
          </button>
          <button className="btn-primary" onClick={sendLocation}><MapPin size={17} /> Send location</button>
        </div>
      </div>
      {message && <p className="mt-4 text-sm text-slate-600">{message}</p>}
      {activeOrder && (
        <div className="mt-6 rounded-3xl border border-slate-200 bg-white p-5">
          <p className="text-xs text-slate-500">Active delivery</p>
          <h2 className="mt-1 font-black">{activeOrder.id}</h2>
          <div className="mt-4 grid gap-3 sm:grid-cols-3">
            <div className="rounded-2xl bg-slate-50 p-4"><p className="text-xs text-slate-500">Status</p><p className="font-bold">{activeOrder.status}</p></div>
            <div className="rounded-2xl bg-slate-50 p-4"><p className="text-xs text-slate-500">Delivery address</p><p className="font-bold">{activeOrder.deliveryAddress || 'Not provided'}</p></div>
            <div className="rounded-2xl bg-slate-50 p-4"><p className="text-xs text-slate-500">Customer</p><p className="font-bold">Contact details unavailable</p></div>
          </div>
          <div className="mt-4 flex gap-2">
            {activeOrder.status === 'READY' && (
              <button className="btn-primary" onClick={() => updateDeliveryStatus('PICKED_UP')}>
                Mark PICKED_UP
              </button>
            )}
            {activeOrder.status === 'PICKED_UP' && (
              <button className="btn-primary" onClick={() => updateDeliveryStatus('DELIVERED')}>
                Mark DELIVERED
              </button>
            )}
          </div>
        </div>
      )}
      <div className="mt-6 grid gap-4">
        {offers.length === 0 ? (
          <div className="rounded-3xl border border-slate-200 bg-white p-8 text-center text-slate-500"><Radio className="mx-auto text-slate-300" /><p className="mt-3">No pending offers</p></div>
        ) : offers.map((offer) => (
          <div className="rounded-3xl border border-slate-200 bg-white p-5" key={offer.offer_id}>
            <p className="text-xs text-slate-500">Order {offer.order_id}</p>
            <button className="btn-primary mt-4" onClick={() => accept(offer.offer_id)}><PackageCheck size={17} /> Accept delivery</button>
          </div>
        ))}
      </div>
    </main>
  )
}

export function AdminPage() {
  return (
    <main className="mx-auto max-w-5xl px-4 py-10">
      <h1 className="text-3xl font-black">Admin dashboard</h1>
      <div className="mt-6 grid gap-4 lg:grid-cols-2">
        <EvalSetupPage />
        <Unavailable title="Admin statistics unavailable" detail="The backend has no admin overview, order-list, customer-list, rider-list or dispatch-monitor endpoint." />
        <Unavailable title="Orders unavailable" detail="There is no admin order-list endpoint. Use a known order ID through the customer or restaurant flows." />
        <Unavailable title="Dispatch monitoring unavailable" detail="The backend exposes dispatch internally but provides no admin dispatch-monitor API." />
      </div>
    </main>
  )
}
