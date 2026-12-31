import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { parentApi } from '../../api/services';

export default function ParentAttendancePage() {
  const [params, setParams] = useSearchParams();
  const [children, setChildren] = useState([]);
  const [selectedId, setSelectedId] = useState(params.get('studentId') ? Number(params.get('studentId')) : null);
  const [records, setRecords] = useState([]);
  const [err, setErr] = useState('');

  useEffect(() => {
    parentApi.children().then((list) => {
      setChildren(list);
      if (!selectedId && list.length > 0) setSelectedId(list[0].studentId);
    }).catch((e) => setErr(e.message));
  }, []);

  useEffect(() => {
    if (!selectedId) return;
    parentApi.attendance(selectedId).then(setRecords).catch((e) => setErr(e.message));
  }, [selectedId]);

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Attendance History</h1>
          <p className="page-subtitle">View school attendance separately from van pickup confirmation.</p>
        </div>
        {children.length > 0 && (
          <select className="select" style={{ maxInlineSize: '18rem' }} value={selectedId || ''} onChange={(e) => {
            const id = Number(e.target.value); setSelectedId(id); setParams({ studentId: String(id) });
          }}>
            {children.map((c) => <option key={c.studentId} value={c.studentId}>{c.fullName} ({c.studentCode})</option>)}
          </select>
        )}
      </div>
      {err && <div className="alert alert-error">{err}</div>}
      <article className="card">
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Date</th><th>School Status</th><th>Van Pickup</th><th>Picked Up At</th><th>Remarks</th></tr></thead>
            <tbody>
              {records.length === 0 && <tr><td colSpan={5} className="muted">No attendance records yet.</td></tr>}
              {records.map((a) => (
                <tr key={a.id}>
                  <td>{a.attendanceDate}</td>
                  <td><span className={`badge ${a.schoolStatus === 'PRESENT' ? 'badge-green' : a.schoolStatus === 'ABSENT' ? 'badge-red' : 'badge-gray'}`}>{a.schoolStatus}</span></td>
                  <td><span className={`badge ${a.pickupStatus === 'PICKED_UP' || a.pickupStatus === 'DROPPED_OFF' ? 'badge-sky' : 'badge-amber'}`}>{a.pickupStatus}</span></td>
                  <td>{a.pickedUpAt ? new Date(a.pickedUpAt).toLocaleTimeString() : '—'}</td>
                  <td>{a.remarks || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </article>
    </div>
  );
}
