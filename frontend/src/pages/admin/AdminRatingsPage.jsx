import { useEffect, useState } from 'react';
import { adminApi } from '../../api/services';

export default function AdminRatingsPage() {
  const [ratings, setRatings] = useState([]);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = async () => {
    try { setRatings(await adminApi.listRatings()); } catch (e) { setErr(e.message); }
  };
  useEffect(() => { load(); }, []);

  const moderate = async (id, moderationStatus, flagged) => {
    setMsg(''); setErr('');
    try {
      await adminApi.moderateRating(id, { moderationStatus, flagged });
      setMsg('Rating moderation updated and driver average recalculated.');
      load();
    } catch (e) { setErr(e.message); }
  };

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Driver Ratings &amp; Moderation</h1>
          <p className="page-subtitle">Review parent feedback and hide inappropriate reviews. Hidden reviews are excluded from the driver's average.</p>
        </div>
      </div>
      {err && <div className="alert alert-error">{err}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}

      <article className="card">
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Ride</th><th>Driver</th><th>Parent</th><th>Rating</th><th>Feedback</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
              {ratings.length === 0 && <tr><td colSpan={7} className="muted">No ratings submitted yet.</td></tr>}
              {ratings.map((r) => (
                <tr key={r.id}>
                  <td>{r.rideDate}<div className="muted">{r.routeName}</div></td>
                  <td>{r.driverName}</td>
                  <td>{r.parentName}</td>
                  <td><strong>{'★'.repeat(r.rating)}</strong> ({r.rating}/5)</td>
                  <td>{r.feedback || <span className="muted">No written comment</span>}</td>
                  <td><span className={`badge ${r.moderationStatus === 'VISIBLE' ? 'badge-green' : r.moderationStatus === 'HIDDEN_BY_ADMIN' ? 'badge-red' : 'badge-amber'}`}>{r.moderationStatus}</span></td>
                  <td>
                    <div className="row-actions">
                      {r.moderationStatus !== 'VISIBLE' && (
                        <button type="button" className="btn btn-success btn-sm" onClick={() => moderate(r.id, 'VISIBLE', false)}>Show</button>
                      )}
                      {r.moderationStatus !== 'HIDDEN_BY_ADMIN' && (
                        <button type="button" className="btn btn-danger btn-sm" onClick={() => moderate(r.id, 'HIDDEN_BY_ADMIN', true)}>Hide</button>
                      )}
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
