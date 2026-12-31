import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Bus } from 'lucide-react';
import { authApi } from '../../api/services';
import { useAuth } from '../../context/AuthContext';

export default function ParentRegisterPage() {
  const { persistSession } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({
    studentCode: '',
    parentName: '',
    email: '',
    mobileNumber: '',
    password: '',
    confirmPassword: '',
  });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const update = (k) => (e) => setForm((prev) => ({ ...prev, [k]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (form.password !== form.confirmPassword) {
      setError('Password and confirm password must match.');
      return;
    }
    setBusy(true);
    try {
      const auth = await authApi.registerParent(form);
      persistSession(auth);
      navigate('/parent', { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-shell" style={{ gridTemplateColumns: 'minmax(0, 1fr)' }}>
      <section className="auth-form-panel">
        <div className="auth-card" style={{ inlineSize: 'min(100%, 34rem)' }}>
          <div className="brand">
            <div className="brand-mark"><Bus size={18} /></div>
            <div>
              <div className="brand-title">Parent Registration</div>
              <div className="brand-subtitle">Verify with Student ID, Registered Email &amp; Mobile</div>
            </div>
          </div>

          <div className="alert alert-info">
            Student ID alone never grants access. Your email and mobile number must match the authorized parent contact entered by the school administrator.
          </div>

          {error && <div className="alert alert-error" role="alert">{error}</div>}

          <form className="form-grid" onSubmit={handleSubmit}>
            <div className="field">
              <label htmlFor="studentCode">Student ID</label>
              <input id="studentCode" className="input" required placeholder="e.g. KL20271001" value={form.studentCode} onChange={update('studentCode')} />
            </div>
            <div className="field">
              <label htmlFor="parentName">Parent Full Name</label>
              <input id="parentName" className="input" required value={form.parentName} onChange={update('parentName')} />
            </div>
            <div className="field">
              <label htmlFor="email">Registered Email</label>
              <input id="email" type="email" className="input" required value={form.email} onChange={update('email')} />
            </div>
            <div className="field">
              <label htmlFor="mobileNumber">Registered Mobile Number (10 digits)</label>
              <input id="mobileNumber" className="input" type="tel" inputMode="numeric" pattern="[0-9]{10}" maxLength={10} required value={form.mobileNumber} onChange={(e) => setForm((prev) => ({ ...prev, mobileNumber: e.target.value.replace(/\D/g, '').slice(0, 10) }))} placeholder="9845100001" />
            </div>
            <div className="field">
              <label htmlFor="password">Password (min 8 chars)</label>
              <input id="password" type="password" minLength={8} className="input" required value={form.password} onChange={update('password')} />
            </div>
            <div className="field">
              <label htmlFor="confirmPassword">Confirm Password</label>
              <input id="confirmPassword" type="password" minLength={8} className="input" required value={form.confirmPassword} onChange={update('confirmPassword')} />
            </div>
            <div className="field-full">
              <button type="submit" className="btn btn-primary btn-lg" style={{ inlineSize: '100%' }} disabled={busy}>
                {busy ? 'Creating account…' : 'Create Parent Account'}
              </button>
            </div>
          </form>

          <p className="muted">
            Already registered? <Link to="/login" style={{ fontWeight: 700, color: 'var(--color-navy-900)' }}>Sign in</Link>
          </p>
        </div>
      </section>
    </div>
  );
}
