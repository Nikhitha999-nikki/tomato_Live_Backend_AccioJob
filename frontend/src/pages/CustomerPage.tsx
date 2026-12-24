import { useState } from 'react'
import { motion } from 'framer-motion'
import { Clock3, MapPin, MessageCircle, Minus, Plus, ShoppingBag, Store } from 'lucide-react'
import { createEvalActors } from '../services/evalApi'
import { createOrder, getOrder } from '../services/ordersApi'
import { useAuthStore } from '../stores/authStore'
import { useCartStore } from '../stores/cartStore'
import { useOrderStore } from '../stores/orderStore'
import { useOrderTrack } from '../hooks/useOrderTrack'
import { askSupport } from '../services/supportApi'
import { EvalSetupPage } from './EvalSetupPage'
import { Unavailable } from '../components/Unavailable'

export function CustomerPage() {
  const { id } = useAuthStore()
  const cart = useCartStore()
  const { activeOrder, history, setActiveOrder } = useOrderStore()
  const [restaurantId, setRestaurantId] = useState('')
  const [deliveryAddress, setDeliveryAddress] = useState('')
  const [placing, setPlacing] = useState(false)
  const [error, setError] = useState('')
  const [supportOpen, setSupportOpen] = useState(false)
  const [question, setQuestion] = useState('')
  const [supportAnswer, setSupportAnswer] = useState('')
  const track = useOrderTrack(activeOrder?.id || null)

  const timeline = ['PLACED', 'ACCEPTED', 'READY', 'PICKED_UP', 'DELIVERED']
  const currentStatus = track.snapshot?.status || activeOrder?.status
  const currentStep = timeline.indexOf(currentStatus || '')

  async function setupFromBackend() {
    setError('')
    try {
      const actors = await createEvalActors({
        riders: 2,
        restaurants: 1,
        customers: 1,
        near: { lat: 12.9716, lng: 77.5946 },
        rider_capacity: 2,
      })
      if (!actors.restaurants.length) throw new Error('No restaurant actor was created')
      setRestaurantId(actors.restaurants[0].id)
      cart.setRestaurant(actors.restaurants[0].id)
    } catch (caught: any) {
      setError(caught.response?.data?.error?.message || 'Could not create backend actors')
    }
  }

  async function placeOrder() {
    if (!restaurantId || cart.items.length === 0) {
      setError('Create a backend test restaurant and add at least one item')
      return
    }
    setPlacing(true)
    setError('')
    try {
      const order = await createOrder({
        restaurantId,
        items: cart.items.map((item) => ({ name: item.name, quantity: item.quantity, price: item.price })),
        total: cart.total(),
        deliveryAddress,
        restaurantLocation: { lat: 12.9716, lng: 77.5946 },
        deliveryLocation: { lat: 12.9816, lng: 77.6046 },
      }, `tomato-cart-${crypto.randomUUID()}`)
      setActiveOrder(order)
      cart.clear()
    } catch (caught: any) {
      setError(caught.response?.data?.error?.message || 'Could not place order')
    } finally {
      setPlacing(false)
    }
  }

  async function refreshOrder() {
    if (!activeOrder) return
    try {
      setActiveOrder(await getOrder(activeOrder.id))
    } catch (caught: any) {
      setError(caught.response?.data?.error?.message || 'Could not refresh order')
    }
  }

  async function askQuestion() {
    if (!question.trim()) return
    setSupportAnswer('')
    try {
      const answer = await askSupport({ question, orderId: activeOrder?.id })
      setSupportAnswer(answer.answer)
    } catch (caught: any) {
      setSupportAnswer(caught.response?.data?.error?.message || 'Support is unavailable')
    }
  }

  const addItem = (name: string, price: number) => cart.addItem({ name, quantity: 1, price })

  return (
    <main className="mx-auto max-w-7xl px-4 py-8 lg:px-6">
      <div className="grid gap-6 lg:grid-cols-[1fr_340px]">
        <div className="space-y-6">
          <section>
            <p className="text-sm font-bold text-tomato-500">Customer workspace</p>
            <h1 className="mt-1 text-3xl font-black text-slate-950">Build your order</h1>
          </section>

          {!restaurantId && (
            <button className="w-full rounded-2xl border border-dashed border-red-300 bg-red-50 p-5 text-left" onClick={setupFromBackend}>
              <div className="flex items-center gap-3">
                <span className="grid h-11 w-11 place-items-center rounded-xl bg-white text-red-500"><Store size={20} /></span>
                <div><p className="font-bold">Create a backend test restaurant</p><p className="text-sm text-slate-500">Uses POST /api/eval/actors and real IDs</p></div>
              </div>
            </button>
          )}

          {restaurantId && (
            <div className="grid gap-4 sm:grid-cols-2">
              {[
                { name: 'Tomato Pasta', price: 180 },
                { name: 'Garden Burger', price: 220 },
                { name: 'Margherita Pizza', price: 350 },
                { name: 'Masala Chai', price: 80 },
              ].map((item, index) => (
                <motion.div key={item.name} initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: index * .05 }} className="rounded-3xl border border-slate-200 bg-white p-5 shadow-card">
                  <div className="h-32 rounded-2xl bg-gradient-to-br from-red-100 via-orange-50 to-amber-100" />
                  <div className="mt-4 flex items-start justify-between">
                    <div><h3 className="font-black text-slate-900">{item.name}</h3><p className="mt-1 text-sm text-slate-500">Backend order item</p></div>
                    <p className="font-black">₹{item.price}</p>
                  </div>
                  <button className="btn-secondary mt-4 w-full" onClick={() => addItem(item.name, item.price)}>
                    <Plus size={16} /> Add
                  </button>
                </motion.div>
              ))}
            </div>
          )}

          {activeOrder && (
            <section className="rounded-3xl border border-slate-200 bg-slate-950 p-6 text-white">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <p className="text-xs text-slate-400">Active order</p>
                  <h2 className="mt-1 text-xl font-black">#{activeOrder.id.slice(0, 8)}</h2>
                </div>
                <button className="rounded-xl border border-white/15 px-3 py-2 text-sm" onClick={refreshOrder}>Refresh</button>
              </div>
              <div className="mt-5 grid gap-3 sm:grid-cols-3">
                <div className="rounded-2xl bg-white/10 p-4"><p className="text-xs text-slate-400">Status</p><p className="mt-1 font-bold">{track.snapshot?.status || activeOrder.status}</p></div>
                <div className="rounded-2xl bg-white/10 p-4"><p className="text-xs text-slate-400">ETA</p><p className="mt-1 font-bold">{track.snapshot?.etaSeconds ? `${track.snapshot.etaSeconds}s` : 'Not available'}</p></div>
                <div className="rounded-2xl bg-white/10 p-4"><p className="text-xs text-slate-400">Live</p><p className="mt-1 font-bold">{track.connected ? 'Connected' : track.error || 'Waiting'}</p></div>
              </div>
              <div className="mt-6">
                <p className="mb-3 text-xs font-bold uppercase tracking-widest text-slate-400">Order timeline</p>
                <div className="grid grid-cols-5 gap-2">
                  {timeline.map((status, index) => (
                    <div className="text-center" key={status}>
                      <div className={`mx-auto h-3 w-3 rounded-full ${index <= currentStep ? 'bg-emerald-400 shadow-[0_0_0_5px_rgba(52,211,153,.12)]' : 'bg-slate-700'}`} />
                      <p className={`mt-2 text-[10px] sm:text-xs ${index <= currentStep ? 'text-white' : 'text-slate-500'}`}>{status}</p>
                    </div>
                  ))}
                </div>
              </div>
            </section>
          )}

          {history.length > 1 && (
            <Unavailable title="Full order history unavailable" detail="The backend has GET /api/orders/{id} but no customer order-history list endpoint." />
          )}
        </div>

        <aside className="space-y-5">
          <div className="sticky top-24 rounded-3xl border border-slate-200 bg-white p-5 shadow-card">
            <div className="flex items-center gap-2"><ShoppingBag size={19} /><h2 className="font-black">Your order</h2></div>
            {cart.items.length === 0 ? (
              <p className="mt-5 rounded-2xl bg-slate-50 p-4 text-sm text-slate-500">Your cart is empty.</p>
            ) : (
              <div className="mt-4 space-y-3">
                {cart.items.map((item) => (
                  <div className="flex items-center justify-between" key={item.key}>
                    <div><p className="text-sm font-bold">{item.name}</p><p className="text-xs text-slate-500">₹{item.price} × {item.quantity}</p></div>
                    <button className="grid h-8 w-8 place-items-center rounded-lg bg-slate-100" onClick={() => cart.removeItem(item.key)}><Minus size={14} /></button>
                  </div>
                ))}
              </div>
            )}
            <label className="field-label mt-5">Delivery address
              <input className="field-input" value={deliveryAddress} onChange={(event) => setDeliveryAddress(event.target.value)} placeholder="Apartment, street" />
            </label>
            <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4">
              <span className="text-sm text-slate-500">Total</span><strong className="text-xl">₹{cart.total()}</strong>
            </div>
            {error && <p className="mt-3 text-sm text-red-600">{error}</p>}
            <button className="btn-primary mt-4 w-full py-3" onClick={placeOrder} disabled={placing}>
              {placing ? 'Placing...' : 'Place order'}
            </button>
          </div>
          <EvalSetupPage />
        </aside>
      </div>

      <button className="fixed bottom-5 right-5 grid h-14 w-14 place-items-center rounded-full bg-slate-950 text-white shadow-xl" onClick={() => setSupportOpen(true)} aria-label="Open support">
        <MessageCircle />
      </button>
      {supportOpen && (
        <div className="fixed bottom-24 right-5 z-50 w-[calc(100%-2.5rem)] max-w-sm rounded-3xl border border-slate-200 bg-white p-5 shadow-2xl">
          <div className="flex items-center justify-between"><h3 className="font-black">Tomato AI support</h3><button onClick={() => setSupportOpen(false)}>×</button></div>
          <p className="mt-3 min-h-14 rounded-2xl bg-slate-50 p-3 text-sm text-slate-600">{supportAnswer || 'Ask about this order or a delay.'}</p>
          <div className="mt-3 flex gap-2">
            <input className="field-input flex-1" value={question} onChange={(event) => setQuestion(event.target.value)} placeholder="Where is my order?" />
            <button className="btn-primary" onClick={askQuestion}>Ask</button>
          </div>
        </div>
      )}
    </main>
  )
}
