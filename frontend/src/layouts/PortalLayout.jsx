import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { LogOut, Bus } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function PortalLayout({ title, tabs }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="portal-shell">
      <header className="portal-header">
        <div className="portal-header-inner">
          <div className="brand">
            <div className="brand-mark">
              <Bus size={18} />
            </div>
            <div>
              <div className="brand-title">{title}</div>
              <div className="brand-subtitle">
                {user?.fullName} · {user?.role}
              </div>
            </div>
          </div>
          <button type="button" className="btn btn-secondary btn-sm" onClick={handleLogout}>
            <LogOut size={15} /> Sign Out
          </button>
        </div>
      </header>

      <nav className="portal-nav" aria-label={`${title} navigation`}>
        <div className="portal-nav-inner">
          {tabs.map((tab) => {
            const Icon = tab.icon;
            return (
              <NavLink
                key={tab.to}
                to={tab.to}
                end={tab.end}
                className={({ isActive }) => `portal-tab ${isActive ? 'active' : ''}`}
              >
                <Icon size={16} />
                <span>{tab.label}</span>
              </NavLink>
            );
          })}
        </div>
      </nav>

      <main className="portal-main">
        <Outlet />
      </main>
    </div>
  );
}
