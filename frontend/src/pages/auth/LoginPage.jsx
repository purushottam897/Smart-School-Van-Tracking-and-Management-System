import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { ShieldCheck, MapPin, Bell, Bus } from 'lucide-react';
import { homePathForRole, useAuth } from '../../context/AuthContext';

export default function LoginPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (user) {
    return <Navigate to={homePathForRole(user.role)} replace />;
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const loggedIn = await login(identifier, password);
      navigate(homePathForRole(loggedIn.role), { replace: true });
    } catch (err) {
      setError(err.message || 'Unable to sign in.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="auth-shell">
      <section className="auth-brand-panel">
        <div className="brand">
          <div className="brand-mark">
            <Bus size={20} />
          </div>
          <div>
            <div className="brand-title" style={{ fontSize: '1.3rem' }}>
              Smart School Van Tracking
            </div>
            <div className="brand-subtitle">Admin · Driver · Parent Unified Portal</div>
          </div>
        </div>

        <h1 style={{ fontSize: 'clamp(1.75rem, 3vw, 2.4rem)', lineHeight: 1.15 }}>
          Safe, live school transport with verified family access.
        </h1>

        <ul className="auth-brand-features">
          <li>
            <ShieldCheck size={20} color="#f59e0b" />
            <span>Role-isolated dashboards with JWT &amp; verified parent access</span>
          </li>
          <li>
            <MapPin size={20} color="#f59e0b" />
            <span>Traffic-aware route optimization &amp; live GPS ride tracking</span>
          </li>
          <li>
            <Bell size={20} color="#f59e0b" />
            <span>Deduplicated pickup, approaching, arrival &amp; completion alerts</span>
          </li>
        </ul>
      </section>

      <section className="auth-form-panel">
        <div className="auth-card">
          <div className="stack-sm">
            <h2 style={{ fontSize: '1.45rem' }}>Sign in</h2>
            <p className="muted">
              One login for Administrators, Drivers, and Parents. You will be redirected to your dashboard automatically.
            </p>
          </div>

          {error && <div className="alert alert-error" role="alert">{error}</div>}

          <form className="form-stack" onSubmit={handleSubmit}>
            <div className="field">
              <label htmlFor="identifier">Email or Mobile Number</label>
              <input
                id="identifier"
                className="input"
                type="text"
                autoComplete="username"
                required
                value={identifier}
                onChange={(e) => setIdentifier(e.target.value)}
                placeholder="email or 10-digit mobile (e.g. 9845100001)"
              />
            </div>

            <div className="field">
              <label htmlFor="password">Password</label>
              <input
                id="password"
                className="input"
                type="password"
                autoComplete="current-password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter your password"
              />
            </div>

            <button type="submit" className="btn btn-primary btn-lg" disabled={submitting}>
              {submitting ? 'Signing in…' : 'Sign In'}
            </button>
          </form>

          <div className="stack-sm" style={{ paddingBlockStart: '0.5rem', borderBlockStart: '1px solid var(--border-subtle)' }}>
            <span className="muted">
              Parent with a new Student ID?{' '}
              <Link to="/register-parent" style={{ fontWeight: 700, color: 'var(--color-navy-900)' }}>
                Register as Parent
              </Link>
            </span>
            <span className="muted">
              <Link to="/forgot-password" style={{ color: 'var(--color-navy-700)' }}>
                Forgot password?
              </Link>
              {' · '}
              <Link to="/status" style={{ color: 'var(--color-slate-600)' }}>
                System health
              </Link>
            </span>
          </div>
        </div>
      </section>
    </div>
  );
}
