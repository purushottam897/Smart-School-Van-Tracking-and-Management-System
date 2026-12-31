import { Navigate, Route, Routes } from 'react-router-dom';
import { LayoutDashboard, Users, History, Settings, MapPin, Star, CalendarCheck, Bell } from 'lucide-react';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import AdminLayout from './layouts/AdminLayout.jsx';
import PortalLayout from './layouts/PortalLayout.jsx';
import SetupShell from './layouts/SetupShell.jsx';
import SystemStatusPage from './pages/SystemStatusPage.jsx';
import ProfileSettingsPage from './pages/ProfileSettingsPage.jsx';
import LoginPage from './pages/auth/LoginPage.jsx';
import ParentRegisterPage from './pages/auth/ParentRegisterPage.jsx';
import ForgotPasswordPage from './pages/auth/ForgotPasswordPage.jsx';
import AdminDashboardPage from './pages/admin/AdminDashboardPage.jsx';
import AdminDriversPage from './pages/admin/AdminDriversPage.jsx';
import AdminStudentsPage from './pages/admin/AdminStudentsPage.jsx';
import AdminParentsPage from './pages/admin/AdminParentsPage.jsx';
import AdminVansPage from './pages/admin/AdminVansPage.jsx';
import AdminRoutesPage from './pages/admin/AdminRoutesPage.jsx';
import AdminAttendancePage from './pages/admin/AdminAttendancePage.jsx';
import AdminRatingsPage from './pages/admin/AdminRatingsPage.jsx';
import AdminReportsPage from './pages/admin/AdminReportsPage.jsx';
import DriverDashboardPage from './pages/driver/DriverDashboardPage.jsx';
import DriverStudentsPage from './pages/driver/DriverStudentsPage.jsx';
import DriverHistoryPage from './pages/driver/DriverHistoryPage.jsx';
import ParentDashboardPage from './pages/parent/ParentDashboardPage.jsx';
import ParentTrackingPage from './pages/parent/ParentTrackingPage.jsx';
import ParentDriverPage from './pages/parent/ParentDriverPage.jsx';
import ParentAttendancePage from './pages/parent/ParentAttendancePage.jsx';
import ParentNotificationsPage from './pages/parent/ParentNotificationsPage.jsx';

const DRIVER_TABS = [
  { to: '/driver', end: true, label: 'Dashboard', icon: LayoutDashboard },
  { to: '/driver/students', label: 'Students & Attendance', icon: Users },
  { to: '/driver/history', label: 'Ride History', icon: History },
  { to: '/driver/profile', label: 'Profile', icon: Settings },
];

const PARENT_TABS = [
  { to: '/parent', end: true, label: 'Overview', icon: LayoutDashboard },
  { to: '/parent/tracking', label: 'Live Tracking', icon: MapPin },
  { to: '/parent/driver', label: 'Driver & Rating', icon: Star },
  { to: '/parent/attendance', label: 'Attendance', icon: CalendarCheck },
  { to: '/parent/notifications', label: 'Notifications', icon: Bell },
  { to: '/parent/profile', label: 'Profile', icon: Settings },
];

export default function App() {
  return (
    <Routes>
      {/* Public Auth Routes */}
      <Route path="/" element={<Navigate to="/login" replace />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register-parent" element={<ParentRegisterPage />} />
      <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      <Route path="/status" element={<SetupShell><SystemStatusPage /></SetupShell>} />

      {/* Admin Portal */}
      <Route
        path="/admin"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <AdminLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<AdminDashboardPage />} />
        <Route path="drivers" element={<AdminDriversPage />} />
        <Route path="students" element={<AdminStudentsPage />} />
        <Route path="parents" element={<AdminParentsPage />} />
        <Route path="vans" element={<AdminVansPage />} />
        <Route path="routes" element={<AdminRoutesPage />} />
        <Route path="attendance" element={<AdminAttendancePage />} />
        <Route path="ratings" element={<AdminRatingsPage />} />
        <Route path="reports" element={<AdminReportsPage />} />
        <Route path="profile" element={<ProfileSettingsPage />} />
      </Route>

      {/* Driver Portal */}
      <Route
        path="/driver"
        element={
          <ProtectedRoute allowedRoles={['DRIVER']}>
            <PortalLayout title="Driver Portal" tabs={DRIVER_TABS} />
          </ProtectedRoute>
        }
      >
        <Route index element={<DriverDashboardPage />} />
        <Route path="students" element={<DriverStudentsPage />} />
        <Route path="history" element={<DriverHistoryPage />} />
        <Route path="profile" element={<ProfileSettingsPage />} />
      </Route>

      {/* Parent Portal */}
      <Route
        path="/parent"
        element={
          <ProtectedRoute allowedRoles={['PARENT']}>
            <PortalLayout title="Parent Portal" tabs={PARENT_TABS} />
          </ProtectedRoute>
        }
      >
        <Route index element={<ParentDashboardPage />} />
        <Route path="tracking" element={<ParentTrackingPage />} />
        <Route path="driver" element={<ParentDriverPage />} />
        <Route path="attendance" element={<ParentAttendancePage />} />
        <Route path="notifications" element={<ParentNotificationsPage />} />
        <Route path="profile" element={<ProfileSettingsPage />} />
      </Route>

      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  );
}
