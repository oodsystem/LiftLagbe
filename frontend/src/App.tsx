import { Navigate, Route, Routes } from 'react-router-dom'
import ProtectedRoute from './routes/ProtectedRoute'
import PublicLayout from './layouts/PublicLayout'
import DashboardLayout from './layouts/DashboardLayout'
import HomePage from './pages/public/HomePage'
import LoginPage from './pages/public/LoginPage'
import RegisterPage from './pages/public/RegisterPage'
import AboutPage from './pages/public/AboutPage'
import PassengerDashboard from './pages/passenger/PassengerDashboard'
import CreateRidePage from './pages/passenger/CreateRidePage'
import SharingPage from './pages/passenger/SharingPage'
import ProfilePage from './pages/shared/ProfilePage'
import RideHistoryPage from './pages/shared/RideHistoryPage'
import PaymentsPage from './pages/shared/PaymentsPage'
import DriverDashboard from './pages/driver/DriverDashboard'
import AvailableRidesPage from './pages/driver/AvailableRidesPage'
import AdminDashboard from './pages/admin/AdminDashboard'
import ApprovedUsersPage from './pages/admin/ApprovedUsersPage'
import PendingRegistrationsPage from './pages/admin/PendingRegistrationsPage'
import NotificationsPage from './pages/shared/NotificationsPage'

function App() {
  return (
    <Routes>
      <Route element={<PublicLayout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/about" element={<AboutPage />} />
      </Route>

      <Route element={<ProtectedRoute allowedRoles={['PASSENGER']} />}>
        <Route element={<DashboardLayout />}>
          <Route path="/passenger" element={<PassengerDashboard />} />
          <Route path="/passenger/create-ride" element={<CreateRidePage />} />
          <Route path="/passenger/rides" element={<Navigate to="/rides" replace />} />
          <Route path="/passenger/sharing" element={<SharingPage />} />
          <Route path="/passenger/payments" element={<Navigate to="/payments" replace />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute allowedRoles={['DRIVER']} />}>
        <Route element={<DashboardLayout />}>
          <Route path="/driver" element={<DriverDashboard />} />
          <Route path="/driver/available" element={<AvailableRidesPage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
        <Route element={<DashboardLayout />}>
          <Route path="/admin" element={<AdminDashboard />} />
          <Route path="/admin/users" element={<ApprovedUsersPage />} />
          <Route path="/admin/pending" element={<PendingRegistrationsPage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute allowedRoles={['PASSENGER', 'DRIVER', 'ADMIN']} />}>
        <Route element={<DashboardLayout />}>
          <Route path="/payments" element={<PaymentsPage />} />
          <Route path="/rides" element={<RideHistoryPage />} />
          <Route path="/profile" element={<ProfilePage />} />
          <Route path="/notifications" element={<NotificationsPage />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default App
