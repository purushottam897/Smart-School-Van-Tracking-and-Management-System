import { useState } from 'react';
import { Link } from 'react-router-dom';
import { authApi } from '../../api/services';

export default function ForgotPasswordPage() {
  const [step, setStep] = useState('EMAIL');
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const requestReset = async (e) => {
    e.preventDefault();
    setError(''); setMessage(''); setBusy(true);
    try {
      const res = await authApi.forgotPassword({ email });
      setMessage(res.message);
      setStep('RESET');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  const submitReset = async (e) => {
    e.preventDefault();
    setError(''); setMessage(''); setBusy(true);
    try {
      const res = await authApi.resetPassword({ email, otp, newPassword, confirmPassword });
      setMessage(res.message);
      setStep('DONE');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-shell" style={{ gridTemplateColumns: 'minmax(0, 1fr)' }}>
      <section className="auth-form-panel">
        <div className="auth-card">
          <h2>Reset Password</h2>
          {error && <div className="alert alert-error">{error}</div>}
          {message && <div className="alert alert-success">{message}</div>}

          {step === 'EMAIL' && (
            <form className="form-stack" onSubmit={requestReset}>
              <div className="field">
                <label htmlFor="fp-email">Account Email</label>
                <input id="fp-email" type="email" className="input" required value={email} onChange={(e) => setEmail(e.target.value)} />
              </div>
              <button type="submit" className="btn btn-primary" disabled={busy}>
                {busy ? 'Sending…' : 'Send Reset OTP'}
              </button>
            </form>
          )}

          {step === 'RESET' && (
            <form className="form-stack" onSubmit={submitReset}>
              <div className="field">
                <label htmlFor="fp-otp">6-Digit OTP</label>
                <input id="fp-otp" className="input mono" required pattern="[0-9]{6}" maxLength={6} value={otp} onChange={(e) => setOtp(e.target.value)} />
              </div>
              <div className="field">
                <label htmlFor="fp-pw">New Password</label>
                <input id="fp-pw" type="password" minLength={8} className="input" required value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
              </div>
              <div className="field">
                <label htmlFor="fp-cpw">Confirm Password</label>
                <input id="fp-cpw" type="password" minLength={8} className="input" required value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} />
              </div>
              <button type="submit" className="btn btn-primary" disabled={busy}>
                {busy ? 'Resetting…' : 'Reset Password'}
              </button>
            </form>
          )}

          <p className="muted">
            <Link to="/login" style={{ fontWeight: 700, color: 'var(--color-navy-900)' }}>Back to Sign In</Link>
          </p>
        </div>
      </section>
    </div>
  );
}
