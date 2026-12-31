import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Star } from 'lucide-react';
import { parentApi } from '../../api/services';

export default function ParentDriverPage() {
  const [params, setParams] = useSearchParams();
  const [children, setChildren] = useState([]);
  const [selectedId, setSelectedId] = useState(params.get('studentId') ? Number(params.get('studentId')) : null);
  const [driver, setDriver] = useState(null);
  const [rides, setRides] = useState([]);
  const [ratingRideId, setRatingRideId] = useState('');
  const [stars, setStars] = useState(5);
  const [feedback, setFeedback] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  useEffect(() => {
    parentApi.children().then((list) => {
      setChildren(list);
      if (!selectedId && list.length > 0) setSelectedId(list[0].studentId);
    }).catch((e) => setErr(e.message));
  }, []);

  const load = async (id) => {
    if (!id) return;
    setErr(''); setDriver(null);
    try {
      const [drv, r] = await Promise.all([parentApi.driver(id), parentApi.rides(id)]);
      setDriver(drv);
      const completed = r.filter((x) => x.status === 'COMPLETED');
      setRides(completed);
      if (completed.length > 0) setRatingRideId(String(completed[0].id));
    } catch (e) { setErr(e.message); }
  };
  useEffect(() => { if (selectedId) load(selectedId); }, [selectedId]);

  const submitRating = async (e) => {
    e.preventDefault(); setMsg(''); setErr('');
    try {
      await parentApi.submitRating({ rideId: Number(ratingRideId), rating: stars, feedback });
      setMsg('Thank you! Your rating has been saved and the driver average updated.');
      setFeedback('');
      load(selectedId);
    } catch (e2) { setErr(e2.message); }
  };

  return (
    <div className="form-stack">
      <div className="page-header">
        <h1 className="page-title">Assigned Driver &amp; Rating</h1>
        {children.length > 0 && (
          <select className="select" style={{ maxInlineSize: '18rem' }} value={selectedId || ''} onChange={(e) => {
            const id = Number(e.target.value); setSelectedId(id); setParams({ studentId: String(id) });
          }}>
            {children.map((c) => <option key={c.studentId} value={c.studentId}>{c.fullName} ({c.studentCode})</option>)}
          </select>
        )}
      </div>

      {err && <div className="alert alert-error">{err}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}

      {driver && (
        <div className="card-grid">
          <article className="card">
            <h3>{driver.fullName}</h3>
            <div className="flex-row">
              <span className="badge badge-amber">★ {Number(driver.averageRating || 0).toFixed(2)} ({driver.ratingCount} reviews)</span>
              <span className="badge badge-sky">{driver.experienceYears} yrs experience</span>
            </div>
            <div className="stack-sm" style={{ fontSize: '0.9rem' }}>
              <div><strong>Van:</strong> {driver.vanRegistration || '—'} ({driver.vanModel || '—'})</div>
              <div>
                <strong>Contact:</strong>{' '}
                {driver.contactApproved
                  ? `${driver.mobileNumber} · ${driver.email}`
                  : <span className="muted">Hidden (pending Admin contact approval)</span>}
              </div>
            </div>
          </article>

          <article className="card">
            <h3>Rate Completed Ride</h3>
            {rides.length === 0 ? (
              <p className="muted">Ratings unlock after a ride is completed by the driver.</p>
            ) : (
              <form className="form-stack" onSubmit={submitRating}>
                <div className="field">
                  <label>Completed Ride</label>
                  <select className="select" required value={ratingRideId} onChange={(e) => setRatingRideId(e.target.value)}>
                    {rides.map((r) => (
                      <option key={r.id} value={r.id}>{r.rideDate} — {r.routeName} ({r.direction})</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Rating (1–5 Stars)</label>
                  <div className="star-row" role="radiogroup" aria-label="Star rating">
                    {[1, 2, 3, 4, 5].map((n) => (
                      <button
                        key={n}
                        type="button"
                        className={`star-btn ${n <= stars ? 'is-active' : ''}`}
                        onClick={() => setStars(n)}
                        aria-label={`${n} star`}
                      >
                        <Star size={26} fill={n <= stars ? 'currentColor' : 'none'} />
                      </button>
                    ))}
                  </div>
                </div>
                <div className="field">
                  <label>Written Feedback (optional)</label>
                  <textarea className="textarea" maxLength={1000} value={feedback} onChange={(e) => setFeedback(e.target.value)} placeholder="Share feedback on punctuality, driving safety, or communication…" />
                </div>
                <button type="submit" className="btn btn-primary">Submit Rating</button>
              </form>
            )}
          </article>
        </div>
      )}

      {driver?.recentReviews?.length > 0 && (
        <article className="card">
          <h3>Recent Parent Reviews</h3>
          <ul className="stop-list">
            {driver.recentReviews.map((rev) => (
              <li key={rev.id} className="stop-item">
                <div>
                  <strong>{'★'.repeat(rev.rating)}</strong> <span className="muted">({rev.rideDate})</span>
                  <div>{rev.feedback || <span className="muted">No written comment.</span>}</div>
                </div>
              </li>
            ))}
          </ul>
        </article>
      )}
    </div>
  );
}
