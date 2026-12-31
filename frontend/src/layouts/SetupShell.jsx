import { Link } from 'react-router-dom';
import { Bus } from 'lucide-react';

export default function SetupShell({ children }) {
  return (
    <div className="portal-shell" style={{ gridTemplateRows: 'auto 1fr auto' }}>
      <header className="portal-header">
        <div className="portal-header-inner">
          <Link to="/login" className="brand">
            <div className="brand-mark" aria-hidden="true">
              <Bus size={18} />
            </div>
            <div>
              <div className="brand-title">Smart School Van Tracking System</div>
              <div className="brand-subtitle">Admin · Driver · Parent Platform</div>
            </div>
          </Link>
          <Link to="/login" className="btn btn-primary btn-sm">Sign In</Link>
        </div>
      </header>

      <main className="portal-main">{children}</main>

      <footer style={{ borderBlockStart: '1px solid var(--border-subtle)', background: 'var(--surface-card)', padding: '1rem' }}>
        <div className="portal-header-inner muted">
          <span>Smart School Van Tracking &amp; Management System</span>
          <span>React · Spring Boot 3 · MySQL 8.0</span>
        </div>
      </footer>
    </div>
  );
}
