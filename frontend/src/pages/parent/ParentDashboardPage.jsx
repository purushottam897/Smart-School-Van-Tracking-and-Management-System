import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { parentApi } from '../../api/services';
import { requestBrowserFcmToken } from '../../utils/firebaseClient';

export default function ParentDashboardPage() {
  const [dash, setDash] = useState(null);
  const [showLinkForm, setShowLinkForm] = useState(false);
  const [linkForm, setLinkForm] = useState({ studentCode: '', mobileNumber: '' });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = async () => {
    try { setDash(await parentApi.dashboard()); } catch (e) { setErr(e.message); }
  };
  useEffect(() => { load(); }, []);

  const enablePush = async () => {
    setMsg(''); setErr('');
    try {
      const token = await requestBrowserFcmToken();
      await parentApi.saveFcmToken({ fcmToken: token, notificationsEnabled: true });
      setMsg('Browser push notifications enabled via Firebase Cloud Messaging.');
      load();
    } catch (e) { setErr(e.message); }
  };

  const handleLinkChild = async (e) => {
    e.preventDefault(); setMsg(''); setErr('');
    try {
      const res = await parentApi.requestLinkChild({
        studentCode: linkForm.studentCode,
        email: dash.email,
        mobileNumber: linkForm.mobileNumber,
      });
      setMsg(res.message);
      setShowLinkForm(false);
      setLinkForm({ studentCode: '', mobileNumber: '' });
      load();
    } catch (e2) { setErr(e2.message); }
  };

  if (!dash) return <div className="muted">{err ? <div className="alert alert-error">{err}</div> : 'Loading parent portal…'}</div>;

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Welcome, {dash.fullName}</h1>
          <p className="page-subtitle">
            {dash.children.length} linked student(s) · {dash.unreadNotifications} unread notification(s)
          </p>
        </div>
        <div className="row-actions">
          <button type="button" className="btn btn-secondary btn-sm" onClick={enablePush}>
            {dash.hasFcmToken ? 'Push Active' : 'Enable Push Alerts'}
          </button>
          <button type="button" className="btn btn-primary btn-sm" onClick={() => setShowLinkForm((v) => !v)}>
            + Link Another Child
          </button>
        </div>
      </div>

      {err && <div className="alert alert-error">{err}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}

      {showLinkForm && (
        <article className="card">
          <h3>Link Another Child</h3>
          <form className="form-grid" onSubmit={handleLinkChild}>
            <div className="field"><label>Student ID</label><input className="input" required placeholder="e.g. KL20271002" value={linkForm.studentCode} onChange={(e) => setLinkForm({ ...linkForm, studentCode: e.target.value })} /></div>
            <div className="field"><label>Registered Mobile Number (10 digits)</label><input className="input" type="tel" inputMode="numeric" pattern="[0-9]{10}" maxLength={10} required placeholder="9845100001" value={linkForm.mobileNumber} onChange={(e) => setLinkForm({ ...linkForm, mobileNumber: e.target.value.replace(/\D/g, '').slice(0, 10) })} /></div>
            <div className="field" style={{ alignSelf: 'end' }}><button type="submit" className="btn btn-primary">Link Child</button></div>
          </form>
        </article>
      )}

      {dash.children.length === 0 ? (
        <article className="card empty-state">
          <strong>No students linked yet</strong>
          <span className="muted">Use &ldquo;+ Link Another Child&rdquo; above or contact the school administrator.</span>
        </article>
      ) : (
        <section className="card-grid">
          {dash.children.map((child) => (
            <article key={child.studentId} className="card">
              <div className="page-header">
                <div>
                  <h3>{child.fullName}</h3>
                  <span className="muted mono">{child.studentCode} · Class {child.className}-{child.section}</span>
                </div>
                <span className={`badge ${child.currentRideStatus === 'ACTIVE' ? 'badge-green' : 'badge-gray'}`}>
                  {child.currentRideStatus === 'ACTIVE' ? 'VAN LIVE' : 'NO ACTIVE RIDE'}
                </span>
              </div>

              <div className="stack-sm" style={{ fontSize: '0.88rem' }}>
                <div><strong>Route:</strong> {child.routeName || 'Unassigned'}</div>
                <div><strong>Van:</strong> {child.vanRegistration || 'Unassigned'} · <strong>Driver:</strong> {child.driverName || 'Unassigned'}</div>
                <div><strong>Pickup:</strong> {child.pickupAddress}</div>
                <div className="flex-row" style={{ marginBlockStart: '0.25rem' }}>
                  <span className="badge badge-sky">School: {child.todaySchoolStatus}</span>
                  <span className="badge badge-amber">Van: {child.todayPickupStatus}</span>
                </div>
              </div>

              <div className="row-actions">
                <Link className="btn btn-primary btn-sm" to={`/parent/tracking?studentId=${child.studentId}`}>Live Tracking</Link>
                <Link className="btn btn-secondary btn-sm" to={`/parent/driver?studentId=${child.studentId}`}>Driver &amp; Rate</Link>
                <Link className="btn btn-secondary btn-sm" to={`/parent/attendance?studentId=${child.studentId}`}>Attendance</Link>
              </div>
            </article>
          ))}
        </section>
      )}
    </div>
  );
}
