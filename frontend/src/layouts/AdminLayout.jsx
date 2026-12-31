import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Users,
  GraduationCap,
  UserCheck,
  Bus,
  Route,
  CalendarCheck,
  Star,
  BarChart3,
  ShieldCheck,
  Settings,
  LogOut,
  Menu,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const LINKS = [
  { to: '/admin', end: true, label: 'Dashboard', icon: LayoutDashboard },
  { to: '/admin/drivers', label: 'Drivers', icon: Users },
  { to: '/admin/students', label: 'Students', icon: GraduationCap },
  { to: '/admin/parents', label: 'Parents', icon: UserCheck },
  { to: '/admin/vans', label: 'Vans', icon: Bus },
  { to: '/admin/routes', label: 'Routes & Maps', icon: Route },
  { to: '/admin/attendance', label: 'Attendance & Rides', icon: CalendarCheck },
  { to: '/admin/ratings', label: 'Ratings', icon: Star },
  { to: '/admin/reports', label: 'Reports & Audit', icon: BarChart3 },
  { to: '/admin/profile', label: 'Profile', icon: Settings },
];

export default function AdminLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="admin-shell">
      <aside className={`admin-sidebar ${sidebarOpen ? 'is-open' : ''}`} aria-label="Admin Navigation">
        <div className="flex-row" style={{ justifyContent: 'space-between' }}>
          <div className="brand">
            <div className="brand-mark">SV</div>
            <div>
              <div className="brand-title">School Van</div>
              <div className="brand-subtitle">Admin Console</div>
            </div>
          </div>
          <button
            type="button"
            className="btn btn-ghost mobile-menu-btn"
            onClick={() => setSidebarOpen(false)}
            aria-label="Close navigation"
          >
            <X size={18} />
          </button>
        </div>

        <nav className="sidebar-nav">
          {LINKS.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}
                onClick={() => setSidebarOpen(false)}
              >
                <Icon size={18} />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="sidebar-footer">
          <div className="stack-sm">
            <span style={{ fontSize: '0.85rem', fontWeight: 600 }}>{user?.fullName}</span>
            <span className="brand-subtitle" style={{ display: 'inline-flex', alignItems: 'center', gap: '0.3rem' }}>
              <ShieldCheck size={13} /> ADMIN
            </span>
          </div>
          <button type="button" className="btn btn-secondary btn-sm" onClick={handleLogout}>
            <LogOut size={15} /> Sign Out
          </button>
        </div>
      </aside>

      <div className="admin-main">
        <header className="app-topbar">
          <div className="flex-row">
            <button
              type="button"
              className="btn btn-secondary btn-sm mobile-menu-btn"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open navigation"
            >
              <Menu size={18} />
            </button>
            <strong>Smart School Van Tracking &amp; Management</strong>
          </div>
          <span className="badge badge-sky">{user?.email}</span>
        </header>

        <main className="page-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
