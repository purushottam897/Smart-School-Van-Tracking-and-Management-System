import { useEffect, useState } from 'react';
import { adminApi } from '../../api/services';

export default function AdminAttendancePage() {
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10));
  const [records, setRecords] = useState([]);
  const [students, setStudents] = useState([]);
  const [rides, setRides] = useState([]);
  const [form, setForm] = useState({ studentId: '', schoolStatus: 'PRESENT', pickupStatus: 'PICKED_UP', remarks: '' });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = async (targetDate = date) => {
    try {
      const [att, st, ri] = await Promise.all([adminApi.listAttendance(targetDate), adminApi.listStudents(), adminApi.listRides()]);
      setRecords(att); setStudents(st); setRides(ri);
    } catch (e) { setErr(e.message); }
  };
  useEffect(() => { load(date); }, [date]);

  const mark = async (e) => {
    e.preventDefault(); setMsg(''); setErr('');
    try {
      await adminApi.markAttendance({ studentId: Number(form.studentId), attendanceDate: date, schoolStatus: form.schoolStatus, pickupStatus: form.pickupStatus, remarks: form.remarks });
      setMsg('Attendance updated.'); setForm({ ...form, remarks: '' }); load(date);
    } catch (e2) { setErr(e2.message); }
  };

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Attendance &amp; Ride History</h1>
          <p className="page-subtitle">Tracks school attendance separately from van pickup confirmation.</p>
        </div>
        <input type="date" className="input" style={{ maxInlineSize: '12rem' }} value={date} onChange={(e) => setDate(e.target.value)} />
      </div>

      {err && <div className="alert alert-error">{err}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}

      <article className="card">
        <h3>Record / Update Attendance ({date})</h3>
        <form className="form-grid" onSubmit={mark}>
          <div className="field">
            <label>Student</label>
            <select className="select" required value={form.studentId} onChange={(e) => setForm({ ...form, studentId: e.target.value })}>
              <option value="">Select student…</option>
              {students.map((s) => <option key={s.id} value={s.id}>{s.studentCode} — {s.fullName}</option>)}
            </select>
          </div>
          <div className="field">
            <label>School Attendance</label>
            <select className="select" value={form.schoolStatus} onChange={(e) => setForm({ ...form, schoolStatus: e.target.value })}>
              <option value="PRESENT">Present</option><option value="ABSENT">Absent</option><option value="EXCUSED">Excused</option><option value="UNMARKED">Unmarked</option>
            </select>
          </div>
          <div className="field">
            <label>Van Pickup Status</label>
            <select className="select" value={form.pickupStatus} onChange={(e) => setForm({ ...form, pickupStatus: e.target.value })}>
              <option value="WAITING">Waiting</option><option value="PICKED_UP">Picked Up</option><option value="DROPPED_OFF">Dropped Off</option><option value="ABSENT_SKIPPED">Absent / Skipped</option><option value="NOT_APPLICABLE">N/A</option>
            </select>
          </div>
          <div className="field"><label>Remarks</label><input className="input" value={form.remarks} onChange={(e) => setForm({ ...form, remarks: e.target.value })} /></div>
          <div className="field-full"><button type="submit" className="btn btn-primary btn-sm">Save Attendance</button></div>
        </form>
      </article>

      <article className="card">
        <h3>Attendance Records ({records.length})</h3>
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Student</th><th>School</th><th>Van Pickup</th><th>Marked By</th><th>Remarks</th></tr></thead>
            <tbody>
              {records.length === 0 && <tr><td colSpan={5} className="muted">No attendance records for {date}.</td></tr>}
              {records.map((a) => (
                <tr key={a.id}>
                  <td><strong className="mono">{a.studentCode}</strong> — {a.studentName}</td>
                  <td><span className={`badge ${a.schoolStatus === 'PRESENT' ? 'badge-green' : a.schoolStatus === 'ABSENT' ? 'badge-red' : 'badge-gray'}`}>{a.schoolStatus}</span></td>
                  <td><span className={`badge ${a.pickupStatus === 'PICKED_UP' || a.pickupStatus === 'DROPPED_OFF' ? 'badge-sky' : 'badge-amber'}`}>{a.pickupStatus}</span></td>
                  <td>{a.markedByName}</td>
                  <td>{a.remarks || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </article>

      <article className="card">
        <h3>All Rides ({rides.length})</h3>
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Date</th><th>Route</th><th>Van</th><th>Driver</th><th>Status</th><th>Started</th><th>Ended</th></tr></thead>
            <tbody>
              {rides.length === 0 && <tr><td colSpan={7} className="muted">No rides recorded yet.</td></tr>}
              {rides.map((r) => (
                <tr key={r.id}>
                  <td>{r.rideDate}</td><td>{r.routeCode} — {r.routeName}</td><td>{r.vanRegistration}</td><td>{r.driverName}</td>
                  <td><span className={`badge ${r.status === 'ACTIVE' ? 'badge-green' : r.status === 'COMPLETED' ? 'badge-sky' : 'badge-gray'}`}>{r.status}</span></td>
                  <td>{r.startedAt ? new Date(r.startedAt).toLocaleTimeString() : '—'}</td>
                  <td>{r.endedAt ? new Date(r.endedAt).toLocaleTimeString() : '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </article>
    </div>
  );
}
