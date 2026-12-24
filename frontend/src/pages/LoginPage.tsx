import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useNavigate } from 'react-router-dom'
import { login } from '../services/authApi'
import { useAuthStore } from '../stores/authStore'
import { LoaderCircle } from 'lucide-react'

const schema = z.object({
  id: z.string().min(1, 'Actor ID is required'),
  password: z.string().min(1, 'Password is required'),
})
type FormValues = z.infer<typeof schema>

export function LoginPage() {
  const navigate = useNavigate()
  const setAuth = useAuthStore((state) => state.setAuth)
  const [error, setError] = useState('')
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<FormValues>({
    resolver: zodResolver(schema),
  })

  async function submit(values: FormValues) {
    setError('')
    try {
      const result = await login(values)
      setAuth(result.id, result.role, result.token)
      navigate(result.role === 'CUSTOMER' ? '/customer' : result.role === 'RIDER' ? '/rider' : result.role === 'RESTAURANT' ? '/restaurant' : '/admin')
    } catch (caught: any) {
      setError(caught.response?.data?.error?.message || 'Unable to sign in')
    }
  }

  return (
    <main className="grid min-h-[calc(100vh-73px)] place-items-center px-4 py-10">
      <form onSubmit={handleSubmit(submit)} className="w-full max-w-md rounded-[2rem] border border-slate-200 bg-white p-7 shadow-card">
        <p className="text-sm font-bold text-tomato-500">Tomato Live</p>
        <h1 className="mt-1 text-3xl font-black text-slate-950">Sign in</h1>
        <p className="mt-2 text-sm text-slate-500">Use an actor ID and password accepted by the backend.</p>
        {error && <div className="mt-5 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}
        <label className="field-label mt-6">Actor ID
          <input className="field-input" placeholder="customer-id" {...register('id')} />
          {errors.id && <span className="field-error">{errors.id.message}</span>}
        </label>
        <label className="field-label mt-4">Password
          <input type="password" className="field-input" placeholder="Password" {...register('password')} />
          {errors.password && <span className="field-error">{errors.password.message}</span>}
        </label>
        <button className="btn-primary mt-6 w-full py-3" disabled={isSubmitting}>
          {isSubmitting ? <LoaderCircle className="animate-spin" size={18} /> : null}
          Sign in
        </button>
      </form>
    </main>
  )
}
