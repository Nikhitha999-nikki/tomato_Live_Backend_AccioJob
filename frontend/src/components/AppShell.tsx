import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { ChefHat, LogOut, MapPin, ShoppingBag, UserRound } from 'lucide-react'
import { useAuthStore } from '../stores/authStore'

export function AppShell() {
  const { role, id, logout } = useAuthStore()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/login')
  }

  return (
    <div className="min-h-screen">
      <header className="sticky top-0 z-40 border-b border-slate-200/80 bg-white/90 backdrop-blur-xl">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3 lg:px-6">
          <NavLink to="/" className="flex items-center gap-2">
            <span className="grid h-10 w-10 place-items-center rounded-2xl bg-tomato-500 text-white shadow-lg shadow-red-200">
              <ChefHat size={20} />
            </span>
            <div>
              <p className="font-black tracking-tight text-slate-900">Tomato Live</p>
              <p className="hidden text-xs text-slate-500 sm:block">Good food, moving live</p>
            </div>
          </NavLink>
          <nav className="hidden items-center gap-1 md:flex">
            <NavLink className="nav-link" to="/customer"><ShoppingBag size={17} /> Orders</NavLink>
            {role === 'RIDER' && <NavLink className="nav-link" to="/rider"><MapPin size={17} /> Rider</NavLink>}
            {role === 'RESTAURANT' && <NavLink className="nav-link" to="/restaurant"><ChefHat size={17} /> Restaurant</NavLink>}
            {role === 'ADMIN' && <NavLink className="nav-link" to="/admin"><UserRound size={17} /> Admin</NavLink>}
          </nav>
          {role ? (
            <button className="btn-secondary" onClick={handleLogout}>
              <LogOut size={16} /> <span className="hidden sm:inline">Logout</span>
            </button>
          ) : (
            <NavLink className="btn-primary" to="/login">Sign in</NavLink>
          )}
        </div>
      </header>
      <Outlet />
    </div>
  )
}
