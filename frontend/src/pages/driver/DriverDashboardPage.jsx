import { useCallback, useEffect, useRef, useState } from 'react';
import { driverApi } from '../../api/services';
import { createStompClient } from '../../utils/websocket';
import RouteMapView from '../../components/RouteMapView';
import ConfirmDialog from '../../components/ConfirmDialog';

function formatDist(meters) {
  if (meters == null) return '—';
  return meters >= 1000 ? `${(meters / 1000).toFixed(2)} km` : `${Math.round(meters)} m`;
}

function formatMins(seconds) {
  if (seconds == null) return '—';
  return `~${Math.max(1, Math.round(seconds / 60))} min`;
}

export default function DriverDashboardPage() {
  const [dash, setDash] = useState(null);
  const [gpsStatus, setGpsStatus] = useState('Stopped');
  const [wsStatus, setWsStatus] = useState('Idle');
  const [lastPos, setLastPos] = useState(null);
  const [stopEtas, setStopEtas] = useState([]);
  const [roadSummary, setRoadSummary] = useState(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [confirmEnd, setConfirmEnd] = useState(false);
  const watchIdRef = useRef(null);

  const load = useCallback(async () => {
    try {
      const d = await driverApi.dashboard();
      setDash(d);
      setStopEtas(d.activeRideEtas || []);
      if (d.activeRide?.lastLatitude != null && d.activeRide?.lastLongitude != null) {
        setLastPos({
          lat: Number(d.activeRide.lastLatitude),
          lng: Number(d.activeRide.lastLongitude),
        });
      }
    } catch (e) {
      setErr(e.message);
    }
  }, []);

  useEffect(() => {
    load();
    return () => stopGpsWatch();
  }, [load]);

  const stopGpsWatch = () => {
    if (watchIdRef.current != null && navigator.geolocation) {
      navigator.geolocation.clearWatch(watchIdRef.current);
      watchIdRef.current = null;
    }
    setGpsStatus('Stopped');
  };

  const startGpsWatch = (rideId) => {
    if (!navigator.geolocation) {
      setGpsStatus('Geolocation unavailable in this browser');
      return;
    }
    setGpsStatus('Acquiring GPS…');
    watchIdRef.current = navigator.geolocation.watchPosition(
      async (pos) => {
        const lat = pos.coords.latitude;
        const lng = pos.coords.longitude;
        setLastPos({
          lat,
          lng,
          headingDeg: pos.coords.heading ?? null,
          speedMps: pos.coords.speed ?? null,
        });
        setGpsStatus(`Streaming live (${lat.toFixed(5)}, ${lng.toFixed(5)})`);
        try {
          const event = await driverApi.sendLocation({
            rideId,
            latitude: lat,
            longitude: lng,
            speedMps: pos.coords.speed ?? null,
            headingDeg: pos.coords.heading ?? null,
            accuracyMeters: pos.coords.accuracy ?? null,
            recordedAt: new Date(pos.timestamp).toISOString(),
          });
          if (event?.stopEtas) {
            setStopEtas(event.stopEtas);
          }
        } catch (e) {
          if (e.status === 409) {
            stopGpsWatch();
            setErr('Ride is no longer active; GPS tracking stopped automatically.');
          }
        }
      },
      (geoErr) => {
        setGpsStatus(`GPS unavailable: ${geoErr.message}`);
      },
      { enableHighAccuracy: true, maximumAge: 5000, timeout: 15000 }
    );
  };

  useEffect(() => {
    if (dash?.activeRide?.id && watchIdRef.current == null) {
      startGpsWatch(dash.activeRide.id);
    }
    if (!dash?.activeRide && watchIdRef.current != null) {
      stopGpsWatch();
    }
  }, [dash?.activeRide?.id]);

  // Real-time WebSocket subscription on existing /topic/rides/{rideId} channel
  useEffect(() => {
    const rideId = dash?.activeRide?.id;
    if (!rideId) {
      setWsStatus('Idle');
      return undefined;
    }
    setWsStatus('Connecting…');
    const client = createStompClient((stomp) => {
      setWsStatus('Connected');
      stomp.subscribe(`/topic/rides/${rideId}`, (frame) => {
        try {
          const evt = JSON.parse(frame.body);
          if (evt.status === 'COMPLETED' || evt.status === 'CANCELLED') {
            stopGpsWatch();
            setLastPos(null);
            setStopEtas([]);
            load();
            return;
          }
          if (evt.latitude != null && evt.longitude != null) {
            setLastPos((prev) => ({
              ...prev,
              lat: Number(evt.latitude),
              lng: Number(evt.longitude),
            }));
          }
          if (Array.isArray(evt.stopEtas)) {
            setStopEtas(evt.stopEtas);
          }
        } catch {
          // Ignore malformed WS frame
        }
      });
    });

    client.onWebSocketClose = () => setWsStatus('Disconnected');
    return () => {
      client.deactivate();
      setWsStatus('Idle');
    };
  }, [dash?.activeRide?.id, load]);

  const handleRoadSummary = useCallback((summary) => {
    setRoadSummary(summary);
  }, []);

  const handleStart = async () => {
    setErr(''); setMsg('');
    try {
      const ride = await driverApi.startRide({ routeId: dash.assignedRoute?.id });
      setMsg('Ride started! Live GPS tracking activated and linked parents notified.');
      startGpsWatch(ride.id);
      load();
    } catch (e) { setErr(e.message); }
  };

  const handleEnd = async () => {
    setConfirmEnd(false); setErr(''); setMsg('');
    try {
      stopGpsWatch();
      await driverApi.endRide({ rideId: dash.activeRide.id });
      setMsg('Ride completed. GPS stopped and parents notified.');
      setLastPos(null);
      setStopEtas([]);
      load();
    } catch (e) { setErr(e.message); }
  };

  const handleSchoolArrived = async () => {
    setErr(''); setMsg('');
    try {
      await driverApi.markSchoolArrived(dash.activeRide.id);
      setMsg('Parents notified that the van arrived at school.');
      load();
    } catch (e) { setErr(e.message); }
  };

  if (!dash) {
    return (
      <div className="muted">
        {err ? <div className="alert alert-error">{err}</div> : 'Loading driver dashboard…'}
      </div>
    );
  }

  const upcomingEta =
    stopEtas.find((e) => e.stopType !== 'ORIGIN' && e.stopStatus !== 'ARRIVED' && e.stopStatus !== 'DEPARTED') ||
    stopEtas[stopEtas.length - 1] ||
    null;

  const displayDistance =
    upcomingEta?.remainingDistanceMeters ??
    roadSummary?.distanceMeters ??
    dash.assignedRoute?.totalDistanceMeters ??
    null;
  const displayDuration =
    upcomingEta?.estimatedDurationSeconds ??
    roadSummary?.durationSeconds ??
    dash.assignedRoute?.estimatedDurationSeconds ??
    null;
  const etaSourceLabel =
    upcomingEta?.source ||
    roadSummary?.source ||
    (dash.assignedRoute?.trafficAware ? 'GOOGLE_ROUTES_TRAFFIC' : 'PLANNED_ESTIMATE');

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Driver Dashboard</h1>
          <p className="page-subtitle">
            {dash.driverName} · Rating: <strong>{Number(dash.averageRating || 0).toFixed(2)}</strong> ({dash.ratingCount} reviews)
          </p>
        </div>
        <div className="row-actions">
          {!dash.activeRide ? (
            <button type="button" className="btn btn-success btn-lg" onClick={handleStart} disabled={!dash.assignedRoute}>
              Start Ride
            </button>
          ) : (
            <>
              <button type="button" className="btn btn-navy" onClick={handleSchoolArrived}>Mark School Arrived</button>
              <button type="button" className="btn btn-danger btn-lg" onClick={() => setConfirmEnd(true)}>End Ride</button>
            </>
          )}
        </div>
      </div>

      {err && <div className="alert alert-error">{err}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}

      <section className="kpi-grid">
        <article className="kpi-card">
          <span className="kpi-label">Ride / Live Feed</span>
          <span className="kpi-value">{dash.activeRide ? 'ACTIVE' : 'IDLE'}</span>
          <span className="muted">GPS: {gpsStatus}</span>
          <span className="muted">WebSocket: {wsStatus}</span>
        </article>
        <article className="kpi-card">
          <span className="kpi-label">{upcomingEta ? `Next Stop ETA (${upcomingEta.stopName})` : 'Estimated Route Time'}</span>
          <span className="kpi-value">{formatMins(displayDuration)}</span>
          <span className="muted">
            {upcomingEta?.trafficDelaySeconds > 60
              ? `+${Math.round(upcomingEta.trafficDelaySeconds / 60)} min traffic · `
              : ''}
            {etaSourceLabel}
          </span>
        </article>
        <article className="kpi-card">
          <span className="kpi-label">{upcomingEta ? 'Remaining Distance' : 'Route Distance'}</span>
          <span className="kpi-value">{formatDist(displayDistance)}</span>
          <span className="muted">Van: {dash.assignedVanReg || 'None'}</span>
        </article>
        <article className="kpi-card">
          <span className="kpi-label">Assigned Route &amp; Students</span>
          <span className="kpi-value" style={{ fontSize: '1.15rem' }}>{dash.assignedRoute?.routeCode || 'None'}</span>
          <span className="muted">{dash.students.length} students · {dash.assignedRoute?.stops?.length || 0} stops</span>
        </article>
      </section>

      {dash.assignedRoute && (
        <article className="card">
          <div className="page-header">
            <div>
              <h3>Live Navigation Map</h3>
              <p className="muted">
                {dash.etaDisclaimer || 'ETA is an estimate and may change due to traffic, signals, or route delays.'}
              </p>
            </div>
            <span className="badge badge-sky">{dash.assignedRoute.routeCode}</span>
          </div>

          <RouteMapView
            stops={dash.assignedRoute.stops}
            encodedPolyline={dash.assignedRoute.encodedPolyline}
            stopEtas={stopEtas}
            liveLocation={lastPos}
            height={460}
            onRoadSummary={handleRoadSummary}
          />

          <ul className="stop-list">
            {dash.assignedRoute.stops.map((st) => {
              const eta = stopEtas.find((e) => e.routeStopId === st.id);
              return (
                <li key={st.id} className="stop-item">
                  <div className="flex-row" style={{ alignItems: 'flex-start' }}>
                    <span className="stop-index">{st.stopOrder}</span>
                    <div>
                      <strong>{st.stopName}</strong> <span className="badge badge-gray">{st.stopType}</span>
                      <div className="muted">{st.address}</div>
                      {Array.isArray(st.assignedStudents) && st.assignedStudents.length > 0 && (
                        <div className="muted" style={{ marginBlockStart: '0.2rem' }}>
                          <strong>Student(s):</strong> {st.assignedStudents.join(', ')}
                        </div>
                      )}
                    </div>
                  </div>
                  {eta && (
                    <div className="text-right">
                      <strong>{formatMins(eta.estimatedDurationSeconds)}</strong>
                      <div className="muted">{formatDist(eta.remainingDistanceMeters)} · {eta.stopStatus}</div>
                    </div>
                  )}
                </li>
              );
            })}
          </ul>
        </article>
      )}

      <ConfirmDialog
        open={confirmEnd}
        title="End Active Ride?"
        message="This will stop GPS tracking, reject any further location updates on the server, notify parents, and enable post-ride driver ratings."
        danger
        confirmLabel="End Ride"
        onConfirm={handleEnd}
        onCancel={() => setConfirmEnd(false)}
      />
    </div>
  );
}
