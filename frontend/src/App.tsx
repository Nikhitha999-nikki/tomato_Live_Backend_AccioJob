import { Navigate, Route, Routes } from 'react-router-dom'
import { AppShell } from './components/AppShell'
import { ProtectedRoute } from './components/ProtectedRoute'
import { LandingPage } from './pages/LandingPage'
import { LoginPage } from './pages/LoginPage'
import { CustomerPage } from './pages/CustomerPage'
import { AdminPage, RestaurantPage, RiderPage } from './pages/RolePages'

export default function App() {
  return (
    <Routes>
      <Route element={<AppShell />}>
        <Route path="/" element={<LandingPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route element={<ProtectedRoute />}>
          <Route path="/customer" element={<CustomerPage />} />
        </Route>
        <Route element={<ProtectedRoute roles={['RESTAURANT']} />}>
          <Route path="/restaurant" element={<RestaurantPage />} />
        </Route>
        <Route element={<ProtectedRoute roles={['RIDER']} />}>
          <Route path="/rider" element={<RiderPage />} />
        </Route>
        <Route element={<ProtectedRoute roles={['ADMIN']} />}>
          <Route path="/admin" element={<AdminPage />} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  )
}
