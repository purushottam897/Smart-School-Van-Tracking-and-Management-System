import { useState } from 'react';
import { authApi } from '../api/services';
import { useAuth } from '../context/AuthContext';

export default function ProfileSettingsPage() {
  const { user, refreshUser } = useAuth();
  const [profile, setProfile] = useState({
    fullName: user?.fullName || '',
    mobileNumber: user?.mobileNumber || '',
    address: '',
  });
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const saveProfile = async (e) => {
    e.preventDefault();
    setMsg(''); setErr('');
    try {
      await authApi.updateProfile(profile);
      await refreshUser();
      setMsg('Profile updated.');
    } catch (error) {
      setErr(error.message);
    }
  };

  const changePw = async (e) => {
    e.preventDefault();
    setMsg(''); setErr('');
    try {
      const res = await authApi.changePassword(pw);
      setPw({ currentPassword: '', newPassword: '', confirmPassword: '' });
      setMsg(res.message);
    } catch (error) {
      setErr(error.message);
    }
  };

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Profile &amp; Account Settings</h1>
          <p className="page-subtitle">Manage your contact details and password ({user?.role}).</p>
        </div>
      </div>

      {msg && <div className="alert alert-success">{msg}</div>}
      {err && <div className="alert alert-error">{err}</div>}

      <div className="card-grid">
        <article className="card">
          <h3>Profile Details</h3>
          <form className="form-stack" onSubmit={saveProfile}>
            <div className="field">
              <label>Email (read-only)</label>
              <input className="input" value={user?.email || ''} disabled />
            </div>
            <div className="field">
              <label>Full Name</label>
              <input className="input" required value={profile.fullName} onChange={(e) => setProfile({ ...profile, fullName: e.target.value })} />
            </div>
            <div className="field">
              <label>Mobile Number (10 digits)</label>
              <input className="input" type="tel" inputMode="numeric" pattern="[0-9]{10}" maxLength={10} placeholder="9845100001" value={profile.mobileNumber} onChange={(e) => setProfile({ ...profile, mobileNumber: e.target.value.replace(/\D/g, '').slice(0, 10) })} />
            </div>
            {user?.role === 'PARENT' && (
              <div className="field">
                <label>Address (optional)</label>
                <input className="input" value={profile.address} onChange={(e) => setProfile({ ...profile, address: e.target.value })} />
              </div>
            )}
            <button type="submit" className="btn btn-primary">Save Profile</button>
          </form>
        </article>

        <article className="card">
          <h3>Change Password</h3>
          <form className="form-stack" onSubmit={changePw}>
            <div className="field">
              <label>Current Password</label>
              <input type="password" className="input" required value={pw.currentPassword} onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })} />
            </div>
            <div className="field">
              <label>New Password (min 8 chars)</label>
              <input type="password" minLength={8} className="input" required value={pw.newPassword} onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} />
            </div>
            <div className="field">
              <label>Confirm New Password</label>
              <input type="password" minLength={8} className="input" required value={pw.confirmPassword} onChange={(e) => setPw({ ...pw, confirmPassword: e.target.value })} />
            </div>
            <button type="submit" className="btn btn-navy">Update Password</button>
          </form>
        </article>
      </div>
    </div>
  );
}
