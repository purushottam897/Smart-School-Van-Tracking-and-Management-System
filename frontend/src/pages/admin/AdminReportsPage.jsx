import { useEffect, useState } from 'react';
import { adminApi } from '../../api/services';

export default function AdminReportsPage() {
  const [drivers, setDrivers] = useState([]);
  const [routes, setRoutes] = useState([]);
  const [logs, setLogs] = useState([]);
  const [err, setErr] = useState('');

  useEffect(() => {
    Promise.all([adminApi.driverReport(), adminApi.routeReport(), adminApi.auditLogs()])
      .then(([d, r, l]) => { setDrivers(d); setRoutes(r); setLogs(l); })
      .catch((e) => setErr(e.message));
  }, []);

  const exportCsv = async () => {
    try {
      const res = await adminApi.downloadDriverCsv();
      const url = URL.createObjectURL(res.data);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'driver-report.csv';
      a.click();
      URL.revokeObjectURL(url);
    } catch (e) { setErr(e.message); }
  };

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Reports &amp; Audit Logs</h1>
          <p className="page-subtitle">Database-driven driver metrics, route utilization, and security audit trail.</p>
        </div>
        <button type="button" className="btn btn-primary btn-sm" onClick={exportCsv}>Export Driver CSV</button>
      </div>
      {err && <div className="alert alert-error">{err}</div>}

      <article className="card">
        <h3>Driver Performance Report</h3>
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Driver</th><th>Van</th><th>Status</th><th>Total Rides</th><th>Completed</th><th>Rating</th></tr></thead>
            <tbody>
              {drivers.length === 0 && <tr><td colSpan={6} className="muted">No drivers yet.</td></tr>}
              {drivers.map((d) => (
                <tr key={d.driverId}>
                  <td><strong>{d.driverName}</strong></td><td>{d.assignedVanReg || '—'}</td>
                  <td><span className={`badge ${d.active ? 'badge-green' : 'badge-red'}`}>{d.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
                  <td>{d.totalRides}</td><td>{d.completedRides}</td>
                  <td>{Number(d.averageRating || 0).toFixed(2)} ({d.ratingCount})</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </article>

      <article className="card">
        <h3>Route Utilization Report</h3>
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Route</th><th>Status</th><th>Van (Cap.)</th><th>Students</th><th>Stops</th><th>Dist / Est. Time</th><th>Rides</th></tr></thead>
            <tbody>
              {routes.length === 0 && <tr><td colSpan={7} className="muted">No routes yet.</td></tr>}
              {routes.map((r) => (
                <tr key={r.routeId}>
                  <td><strong>{r.routeCode}</strong> — {r.routeName}</td>
                  <td><span className="badge badge-sky">{r.approvalStatus}</span></td>
                  <td>{r.vanReg ? `${r.vanReg} (${r.vanCapacity})` : '—'}</td>
                  <td>{r.assignedStudents}</td><td>{r.stopCount}</td>
                  <td>{r.totalDistanceMeters != null ? `${(r.totalDistanceMeters / 1000).toFixed(2)} km / ${Math.round(r.estimatedDurationSeconds / 60)} min` : '—'}</td>
                  <td>{r.totalRides}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </article>

      <article className="card">
        <h3>Security Audit Logs ({logs.length})</h3>
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Time</th><th>Actor</th><th>Action</th><th>Entity</th><th>Summary</th><th>IP</th></tr></thead>
            <tbody>
              {logs.length === 0 && <tr><td colSpan={6} className="muted">No audit events yet.</td></tr>}
              {logs.map((l) => (
                <tr key={l.id}>
                  <td>{new Date(l.createdAt).toLocaleString()}</td>
                  <td>{l.actorName} <span className="muted">{l.actorRole || ''}</span></td>
                  <td className="mono">{l.action}</td>
                  <td>{l.entityType} #{l.entityId ?? '—'}</td>
                  <td>{l.summary}</td>
                  <td className="mono">{l.ipAddress || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </article>
    </div>
  );
}
