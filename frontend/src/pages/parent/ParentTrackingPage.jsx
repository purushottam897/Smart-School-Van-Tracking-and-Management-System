import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { parentApi } from '../../api/services';
import { createStompClient } from '../../utils/websocket';
import RouteMapView from '../../components/RouteMapView';

export default function ParentTrackingPage() {
  const [params, setParams] = useSearchParams();
  const [children, setChildren] = useState([]);
  const [selectedId, setSelectedId] = useState(params.get('studentId') ? Number(params.get('studentId')) : null);
  const [tracking, setTracking] = useState(null);
  const [livePos, setLivePos] = useState(null);
  const [err, setErr] = useState('');

  useEffect(() => {
    parentApi.children().then((list) => {
      setChildren(list);
      if (!selectedId && list.length > 0) setSelectedId(list[0].studentId);
    }).catch((e) => setErr(e.message));
  }, []);

  const loadTracking = async (id) => {
    if (!id) return;
    setErr('');
    try {
      const data = await parentApi.tracking(id);
      setTracking(data);
      if (data.trackingActive && data.ride?.lastLatitude != null) {
        setLivePos({ lat: Number(data.ride.lastLatitude), lng: Number(data.ride.lastLongitude) });
      } else {
        setLivePos(null);
      }
    } catch (e) { setErr(e.message); }
  };

  useEffect(() => {
    if (selectedId) loadTracking(selectedId);
  }, [selectedId]);

  // Real-time WebSocket subscription authorized strictly per ride on the server
  useEffect(() => {
    const rideId = tracking?.trackingActive ? tracking?.ride?.id : null;
    if (!rideId) return;
    const client = createStompClient((stomp) => {
      stomp.subscribe(`/topic/rides/${rideId}`, (frame) => {
        try {
          const evt = JSON.parse(frame.body);
          if (evt.status === 'COMPLETED' || evt.status === 'CANCELLED') {
            setLivePos(null);
            loadTracking(selectedId);
            return;
          }
          if (evt.latitude != null && evt.longitude != null) {
            setLivePos({ lat: Number(evt.latitude), lng: Number(evt.longitude) });
          }
          if (evt.stopEtas) {
            setTracking((prev) => {
              if (!prev) return prev;
              const childEta = evt.stopEtas.find((e) => e.routeStopId === prev.childPickupStopId) || prev.childStopEta;
              return { ...prev, allStopEtas: evt.stopEtas, childStopEta: childEta };
            });
          }
        } catch {
          // Ignore malformed frame
        }
      });
    });
    return () => { client.deactivate(); };
  }, [tracking?.trackingActive, tracking?.ride?.id, selectedId]);

  const handleSelect = (val) => {
    const id = Number(val);
    setSelectedId(id);
    setParams({ studentId: String(id) });
  };

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Live Van Tracking &amp; ETA</h1>
          <p className="page-subtitle">Updates automatically while the ride is active. Stops immediately once the driver ends the ride.</p>
        </div>
        {children.length > 0 && (
          <select className="select" style={{ maxInlineSize: '18rem' }} value={selectedId || ''} onChange={(e) => handleSelect(e.target.value)}>
            {children.map((c) => <option key={c.studentId} value={c.studentId}>{c.fullName} ({c.studentCode})</option>)}
          </select>
        )}
      </div>

      {err && <div className="alert alert-error">{err}</div>}

      {tracking && (
        <>
          <div className={`alert ${tracking.trackingActive ? 'alert-info' : 'alert-warn'}`}>
            <span>
              <strong>{tracking.trackingActive ? 'Live Tracking Active' : 'Live Tracking Stopped / Inactive'}:</strong>{' '}
              {tracking.etaDisclaimer}
            </span>
          </div>

          <section className="kpi-grid">
            <article className="kpi-card"><span className="kpi-label">Ride Status</span><span className="kpi-value">{tracking.trackingActive ? 'ACTIVE' : 'OFFLINE'}</span></article>
            <article className="kpi-card"><span className="kpi-label">Van / Driver</span><span className="kpi-value" style={{ fontSize: '1.1rem' }}>{tracking.vanRegistration || '—'}</span><span className="muted">{tracking.driverName || '—'}</span></article>
            <article className="kpi-card">
              <span className="kpi-label">Remaining Distance</span>
              <span className="kpi-value">{tracking.childStopEta ? `${(tracking.childStopEta.remainingDistanceMeters / 1000).toFixed(2)} km` : '—'}</span>
            </article>
            <article className="kpi-card">
              <span className="kpi-label">Estimated Arrival</span>
              <span className="kpi-value">{tracking.childStopEta ? `~${Math.max(1, Math.round(tracking.childStopEta.estimatedDurationSeconds / 60))} min` : '—'}</span>
              <span className="muted">{tracking.childStopEta?.source || ''}</span>
            </article>
          </section>

          <article className="card">
            <div className="page-header">
              <h3>Route Map</h3>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => loadTracking(selectedId)}>Refresh</button>
            </div>
            <RouteMapView
              stops={tracking.stops}
              encodedPolyline={tracking.encodedPolyline}
              stopEtas={tracking.allStopEtas || []}
              liveLocation={tracking.trackingActive ? livePos : null}
              height={420}
            />
          </article>

          <article className="card">
            <h3>Upcoming Stops &amp; Estimates</h3>
            {tracking.stops.length === 0 ? <p className="muted">No stops configured yet.</p> : (
              <ul className="stop-list">
                {tracking.stops.map((st) => {
                  const eta = tracking.allStopEtas?.find((e) => e.routeStopId === st.id);
                  const isMine = st.id === tracking.childPickupStopId;
                  return (
                    <li key={st.id} className="stop-item" style={isMine ? { borderColor: 'var(--accent-primary)', background: '#fffbeb' } : undefined}>
                      <div className="flex-row">
                        <span className="stop-index">{st.stopOrder}</span>
                        <div>
                          <strong>{st.stopName}</strong> {isMine && <span className="badge badge-amber">Your Child&apos;s Stop</span>}
                          <div className="muted">{st.address}</div>
                        </div>
                      </div>
                      {eta && (
                        <div className="text-right">
                          <strong>~{Math.max(1, Math.round(eta.estimatedDurationSeconds / 60))} min</strong>
                          <div className="muted">{(eta.remainingDistanceMeters / 1000).toFixed(2)} km · {eta.stopStatus}</div>
                        </div>
                      )}
                    </li>
                  );
                })}
              </ul>
            )}
          </article>
        </>
      )}
    </div>
  );
}
