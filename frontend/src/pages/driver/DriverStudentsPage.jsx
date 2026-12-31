import { useEffect, useState } from 'react';
import { driverApi } from '../../api/services';

export default function DriverStudentsPage() {
  const [dash, setDash] = useState(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = async () => {
    try { setDash(await driverApi.dashboard()); } catch (e) { setErr(e.message); }
  };
  useEffect(() => { load(); }, []);

  const updateStatus = async (studentId, pickupStatus, schoolStatus) => {
    setMsg(''); setErr('');
    try {
      await driverApi.markAttendance({
        studentId,
        rideId: dash?.activeRide?.id || null,
        pickupStatus,
        schoolStatus,
      });
      setMsg('Student pickup/attendance updated.');
      load();
    } catch (e) { setErr(e.message); }
  };

  return (
    <div className="form-stack">
      <div>
        <h1 className="page-title">Assigned Students &amp; Attendance</h1>
        <p className="page-subtitle">Confirm student boarding/drop-off. Marking Picked Up automatically notifies authorized parents.</p>
      </div>
      {err && <div className="alert alert-error">{err}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}

      <article className="card">
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Student</th><th>Pickup Location</th><th>School</th><th>Van Pickup</th><th>Quick Actions</th></tr></thead>
            <tbody>
              {(!dash || dash.students.length === 0) && <tr><td colSpan={5} className="muted">No students assigned to your route yet.</td></tr>}
              {dash?.students.map((s) => (
                <tr key={s.studentId}>
                  <td><strong>{s.fullName}</strong><div className="muted mono">{s.studentCode} · Class {s.className}-{s.section}</div></td>
                  <td><div>{s.pickupStopName || 'Stop pending'}</div><div className="muted">{s.pickupAddress}</div></td>
                  <td><span className="badge badge-gray">{s.schoolStatus}</span></td>
                  <td><span className={`badge ${s.pickupStatus === 'PICKED_UP' || s.pickupStatus === 'DROPPED_OFF' ? 'badge-green' : 'badge-amber'}`}>{s.pickupStatus}</span></td>
                  <td>
                    <div className="row-actions">
                      <button type="button" className="btn btn-success btn-sm" onClick={() => updateStatus(s.studentId, 'PICKED_UP', 'PRESENT')}>Picked Up</button>
                      <button type="button" className="btn btn-navy btn-sm" onClick={() => updateStatus(s.studentId, 'DROPPED_OFF', 'PRESENT')}>Dropped Off</button>
                      <button type="button" className="btn btn-danger btn-sm" onClick={() => updateStatus(s.studentId, 'ABSENT_SKIPPED', 'ABSENT')}>Absent</button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </article>
    </div>
  );
}
