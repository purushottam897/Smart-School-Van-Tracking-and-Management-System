import { useEffect, useState } from 'react';
import { adminApi } from '../../api/services';
import ConfirmDialog from '../../components/ConfirmDialog';

const EMPTY = {
  fullName: '', email: '', mobileNumber: '', address: '', initialPassword: '',
  licenseNumber: '', licenseExpiryDate: '', experienceYears: '0', profilePhotoUrl: '',
  publicContactApproved: false,
};

export default function AdminDriversPage() {
  const [drivers, setDrivers] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null);
  const [search, setSearch] = useState('');
  const [tempCred, setTempCred] = useState(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [confirmToggle, setConfirmToggle] = useState(null);
  const [resetTarget, setResetTarget] = useState(null);
  const [newPassword, setNewPassword] = useState('');
  const [rideHistory, setRideHistory] = useState(null);

  const load = async () => {
    try { setDrivers(await adminApi.listDrivers()); } catch (e) { setErr(e.message); }
  };
  useEffect(() => { load(); }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setMsg(''); setErr(''); setTempCred(null);
    const payload = {
      ...form,
      experienceYears: form.experienceYears === '' ? 0 : Number(form.experienceYears),
      licenseExpiryDate: form.licenseExpiryDate || null,
      initialPassword: form.initialPassword || null,
    };
    try {
      if (editingId) {
        await adminApi.updateDriver(editingId, payload);
        setMsg('Driver updated successfully.');
      } else {
        const created = await adminApi.createDriver(payload);
        if (created.temporaryPassword) {
          setTempCred({ email: created.email, password: created.temporaryPassword });
        }
        setMsg('Driver account created.');
      }
      setForm(EMPTY);
      setEditingId(null);
      load();
    } catch (e2) {
      setErr(e2.message);
    }
  };

  const handleToggle = async () => {
    if (!confirmToggle) return;
    try {
      await adminApi.setDriverStatus(confirmToggle.id, !confirmToggle.active);
      setMsg(`Driver ${confirmToggle.active ? 'deactivated' : 'activated'}.`);
      setConfirmToggle(null);
      load();
    } catch (e2) {
      setErr(e2.message);
      setConfirmToggle(null);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    try {
      await adminApi.resetDriverPassword(resetTarget.id, newPassword);
      setMsg(`Password reset for ${resetTarget.fullName}.`);
      setResetTarget(null); setNewPassword('');
    } catch (e2) {
      setErr(e2.message);
    }
  };

  const viewHistory = async (d) => {
    try {
      const rides = await adminApi.driverRides(d.id);
      setRideHistory({ driver: d, rides });
    } catch (e2) {
      setErr(e2.message);
    }
  };

  const filtered = drivers.filter((d) =>
    `${d.fullName} ${d.email} ${d.mobileNumber} ${d.assignedVanReg || ''}`.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Driver Management</h1>
          <p className="page-subtitle">Only Admin can create driver accounts, reset passwords, or toggle status.</p>
        </div>
      </div>

      {err && <div className="alert alert-error">{err}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}
      {tempCred && (
        <div className="alert alert-warn">
          <span>
            Generated one-time temporary credentials for <strong>{tempCred.email}</strong>:{' '}
            <code className="mono">{tempCred.password}</code>. Share securely and ask the driver to change it after signing in.
          </span>
        </div>
      )}

      <article className="card">
        <h3>{editingId ? 'Edit Driver' : 'Create Driver Account'}</h3>
        <form className="form-grid" onSubmit={handleSubmit}>
          <div className="field"><label>Full Name</label><input className="input" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></div>
          {!editingId && (
            <div className="field"><label>Email</label><input type="email" className="input" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
          )}
          <div className="field"><label>Mobile Number (10 digits)</label><input className="input" type="tel" inputMode="numeric" pattern="[0-9]{10}" maxLength={10} required value={form.mobileNumber} onChange={(e) => setForm({ ...form, mobileNumber: e.target.value.replace(/\D/g, '').slice(0, 10) })} placeholder="9845001001" /></div>
          <div className="field"><label>License Number</label><input className="input" value={form.licenseNumber} onChange={(e) => setForm({ ...form, licenseNumber: e.target.value })} /></div>
          <div className="field"><label>License Expiry</label><input type="date" className="input" value={form.licenseExpiryDate} onChange={(e) => setForm({ ...form, licenseExpiryDate: e.target.value })} /></div>
          <div className="field"><label>Experience (Years)</label><input type="number" step="0.5" min="0" className="input" value={form.experienceYears} onChange={(e) => setForm({ ...form, experienceYears: e.target.value })} /></div>
          {!editingId && (
            <div className="field"><label>Initial Password (blank = auto-generate)</label><input type="password" minLength={8} className="input" value={form.initialPassword} onChange={(e) => setForm({ ...form, initialPassword: e.target.value })} /></div>
          )}
          <div className="field field-full"><label>Address</label><input className="input" required value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} /></div>
          <div className="field field-full">
            <label className="checkbox-row">
              <input type="checkbox" checked={form.publicContactApproved} onChange={(e) => setForm({ ...form, publicContactApproved: e.target.checked })} />
              Approve showing driver email &amp; mobile number to linked parents
            </label>
          </div>
          <div className="field-full row-actions">
            <button type="submit" className="btn btn-primary">{editingId ? 'Save Changes' : 'Create Driver'}</button>
            {editingId && <button type="button" className="btn btn-secondary" onClick={() => { setEditingId(null); setForm(EMPTY); }}>Cancel Edit</button>}
          </div>
        </form>
      </article>

      <article className="card">
        <div className="toolbar">
          <h3>Drivers ({filtered.length})</h3>
          <input className="input" style={{ maxInlineSize: '18rem', marginInlineStart: 'auto' }} placeholder="Search name, email, van…" value={search} onChange={(e) => setSearch(e.target.value)} />
        </div>
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Driver</th><th>Contact</th><th>Van</th><th>Rating</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
              {filtered.length === 0 && <tr><td colSpan={6} className="muted">No drivers registered yet.</td></tr>}
              {filtered.map((d) => (
                <tr key={d.id}>
                  <td><strong>{d.fullName}</strong><div className="muted">{d.experienceYears} yrs · {d.licenseNumber || 'No license'}</div></td>
                  <td><div>{d.email}</div><div className="muted">{d.mobileNumber}</div></td>
                  <td>{d.assignedVanReg || <span className="muted">Unassigned</span>}</td>
                  <td><strong>{Number(d.averageRating || 0).toFixed(2)}</strong> <span className="muted">({d.ratingCount})</span></td>
                  <td><span className={`badge ${d.active ? 'badge-green' : 'badge-red'}`}>{d.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
                  <td>
                    <div className="row-actions">
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => {
                        setEditingId(d.id);
                        setForm({
                          fullName: d.fullName, email: d.email, mobileNumber: d.mobileNumber,
                          address: d.address, initialPassword: '', licenseNumber: d.licenseNumber || '',
                          licenseExpiryDate: d.licenseExpiryDate || '', experienceYears: String(d.experienceYears || 0),
                          profilePhotoUrl: d.profilePhotoUrl || '', publicContactApproved: d.publicContactApproved,
                        });
                      }}>Edit</button>
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => setResetTarget(d)}>Reset PW</button>
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => viewHistory(d)}>Rides</button>
                      <button type="button" className={`btn btn-sm ${d.active ? 'btn-danger' : 'btn-success'}`} onClick={() => setConfirmToggle(d)}>
                        {d.active ? 'Deactivate' : 'Activate'}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </article>

      {resetTarget && (
        <article className="card">
          <h3>Reset Password for {resetTarget.fullName}</h3>
          <form className="toolbar" onSubmit={handleResetPassword}>
            <input type="password" minLength={8} required className="input" style={{ maxInlineSize: '20rem' }} placeholder="New password (min 8 chars)" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
            <button type="submit" className="btn btn-primary btn-sm">Update Password</button>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => setResetTarget(null)}>Cancel</button>
          </form>
        </article>
      )}

      {rideHistory && (
        <article className="card">
          <div className="page-header">
            <h3>Ride History — {rideHistory.driver.fullName}</h3>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => setRideHistory(null)}>Close</button>
          </div>
          {rideHistory.rides.length === 0 ? <p className="muted">No rides yet.</p> : (
            <div className="table-wrap">
              <table className="data-table">
                <thead><tr><th>Date</th><th>Route</th><th>Van</th><th>Status</th><th>Started</th><th>Ended</th></tr></thead>
                <tbody>
                  {rideHistory.rides.map((r) => (
                    <tr key={r.id}>
                      <td>{r.rideDate}</td><td>{r.routeName}</td><td>{r.vanRegistration}</td>
                      <td><span className="badge badge-sky">{r.status}</span></td>
                      <td>{r.startedAt ? new Date(r.startedAt).toLocaleTimeString() : '—'}</td>
                      <td>{r.endedAt ? new Date(r.endedAt).toLocaleTimeString() : '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </article>
      )}

      <ConfirmDialog
        open={Boolean(confirmToggle)}
        title={confirmToggle?.active ? 'Deactivate Driver?' : 'Activate Driver?'}
        message={confirmToggle ? `Are you sure you want to ${confirmToggle.active ? 'deactivate' : 'activate'} ${confirmToggle.fullName}?` : ''}
        danger={confirmToggle?.active}
        confirmLabel={confirmToggle?.active ? 'Deactivate' : 'Activate'}
        onConfirm={handleToggle}
        onCancel={() => setConfirmToggle(null)}
      />
    </div>
  );
}
