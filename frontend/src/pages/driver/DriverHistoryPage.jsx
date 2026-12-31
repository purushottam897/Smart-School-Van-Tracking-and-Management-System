import { useEffect, useState } from 'react';
import { driverApi } from '../../api/services';

export default function DriverHistoryPage() {
  const [rides, setRides] = useState([]);
  const [err, setErr] = useState('');

  useEffect(() => {
    driverApi.rides().then(setRides).catch((e) => setErr(e.message));
  }, []);

  return (
    <div className="form-stack">
      <h1 className="page-title">Ride History</h1>
      {err && <div className="alert alert-error">{err}</div>}
      <article className="card">
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Date</th><th>Route</th><th>Van</th><th>Direction</th><th>Status</th><th>Started</th><th>Ended</th></tr></thead>
            <tbody>
              {rides.length === 0 && <tr><td colSpan={7} className="muted">No rides recorded yet.</td></tr>}
              {rides.map((r) => (
                <tr key={r.id}>
                  <td>{r.rideDate}</td><td>{r.routeCode} — {r.routeName}</td><td>{r.vanRegistration}</td>
                  <td>{r.direction}</td>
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
