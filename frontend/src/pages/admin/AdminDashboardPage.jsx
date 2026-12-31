import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { adminApi } from '../../api/services';
import { createStompClient } from '../../utils/websocket';
import RouteMapView from '../../components/RouteMapView';

export default function AdminDashboardPage() {
  const [data, setData] = useState(null);
  const [rides, setRides] = useState([]);
  const [routes, setRoutes] = useState([]);
  const [selectedRideId, setSelectedRideId] = useState(null);
  const [livePos, setLivePos] = useState(null);
  const [liveEtas, setLiveEtas] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    try {
      const [dash, rideList, routeList] = await Promise.all([
        adminApi.dashboard(),
        adminApi.listRides(),
        adminApi.listRoutes(),
      ]);
      setData(dash);
      setRides(rideList);
      setRoutes(routeList);
      setError('');
      const active = rideList.filter((r) => r.status === 'ACTIVE');
      setSelectedRideId((prev) => {
        if (prev && active.some((r) => r.id === prev)) return prev;
        return active.length > 0 ? active[0].id : null;
      });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
    const client = createStompClient((stomp) => {
      stomp.subscribe('/topic/admin/rides', () => load());
    });
    return () => {
      client.deactivate();
    };
  }, [load]);

  const activeRides = rides.filter((r) => r.status === 'ACTIVE');
  const selectedRide = activeRides.find((r) => r.id === selectedRideId) || null;
  const selectedRoute = selectedRide
    ? routes.find((rt) => rt.id === selectedRide.routeId) || null
    : null;

  useEffect(() => {
    if (!selectedRide) {
      setLivePos(null);
      setLiveEtas([]);
      return undefined;
    }
    if (selectedRide.lastLatitude != null && selectedRide.lastLongitude != null) {
      setLivePos({ lat: Number(selectedRide.lastLatitude), lng: Number(selectedRide.lastLongitude) });
    } else {
      setLivePos(null);
    }
    const client = createStompClient((stomp) => {
      stomp.subscribe(`/topic/rides/${selectedRide.id}`, (frame) => {
        try {
          const evt = JSON.parse(frame.body);
          if (evt.status === 'COMPLETED' || evt.status === 'CANCELLED') {
            load();
            return;
          }
          if (evt.latitude != null && evt.longitude != null) {
            setLivePos({ lat: Number(evt.latitude), lng: Number(evt.longitude) });
          }
          if (Array.isArray(evt.stopEtas)) {
            setLiveEtas(evt.stopEtas);
          }
        } catch {
          // Ignore malformed WS message
        }
      });
    });
    return () => {
      client.deactivate();
    };
  }, [selectedRide?.id, load]); // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Admin Overview</h1>
          <p className="page-subtitle">Fleet summary, service status, and live ride monitoring.</p>
        </div>
        <button type="button" className="btn btn-secondary btn-sm" onClick={load} disabled={loading}>
          {loading ? 'Refreshing…' : 'Refresh'}
        </button>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {loading && !data && <div className="muted">Loading dashboard metrics…</div>}

      {data && (
        <>
          <section className="kpi-grid" aria-label="System Metrics">
            <article className="kpi-card"><span className="kpi-label">Active Students</span><span className="kpi-value">{data.totalStudents}</span></article>
            <article className="kpi-card"><span className="kpi-label">Active Drivers</span><span className="kpi-value">{data.activeDrivers}</span></article>
            <article className="kpi-card"><span className="kpi-label">Verified Parents</span><span className="kpi-value">{data.registeredParents}</span></article>
            <article className="kpi-card"><span className="kpi-label">Active Vans</span><span className="kpi-value">{data.activeVans}</span></article>
            <article className="kpi-card"><span className="kpi-label">Active Routes</span><span className="kpi-value">{data.activeRoutes}</span></article>
            <article className="kpi-card"><span className="kpi-label">Live Rides Now</span><span className="kpi-value">{data.activeRides}</span></article>
          </section>

          <section className="card-grid">
            <article className="card">
              <h3>Service Configuration</h3>
              <div className="flex-row">
                <span className="badge badge-green">Live Map: OpenStreetMap + OSRM</span>
                <span className={`badge ${data.googleMapsConfigured ? 'badge-green' : 'badge-amber'}`}>
                  Google Routes API: {data.googleMapsConfigured ? 'CONFIGURED' : 'NOT CONFIGURED'}
                </span>
                <span className={`badge ${data.firebaseEnabled ? 'badge-green' : 'badge-amber'}`}>
                  FCM Push: {data.firebaseEnabled ? 'ENABLED' : 'IN-APP / WS ONLY'}
                </span>
              </div>
              <p className="muted">
                {!data.googleMapsConfigured
                  ? 'Add GOOGLE_MAPS_SERVER_API_KEY in backend/.env to enable server-side Google Geocoding and traffic-aware Routes API optimization.'
                  : 'Server-side Google Geocoding and Routes API are enabled.'}
              </p>
            </article>

            <article className="card">
              <h3>Operations</h3>
              <div className="row-actions">
                <Link className="btn btn-primary btn-sm" to="/admin/drivers">Drivers</Link>
                <Link className="btn btn-secondary btn-sm" to="/admin/students">Students</Link>
                <Link className="btn btn-secondary btn-sm" to="/admin/vans">Vans</Link>
                <Link className="btn btn-secondary btn-sm" to="/admin/routes">Routes &amp; Map</Link>
                <Link className="btn btn-secondary btn-sm" to="/admin/attendance">Attendance</Link>
                <Link className="btn btn-secondary btn-sm" to="/admin/reports">Reports</Link>
              </div>
            </article>
          </section>
        </>
      )}

      <article className="card">
        <div className="page-header">
          <h3>Active Rides &amp; Live Tracking ({activeRides.length})</h3>
          {activeRides.length > 0 && (
            <select
              className="select"
              style={{ maxInlineSize: '20rem' }}
              value={selectedRideId || ''}
              onChange={(e) => setSelectedRideId(Number(e.target.value))}
            >
              {activeRides.map((r) => (
                <option key={r.id} value={r.id}>{r.routeCode} — {r.vanRegistration} ({r.driverName})</option>
              ))}
            </select>
          )}
        </div>

        {activeRides.length === 0 ? (
          <p className="muted">No rides are currently active. When a driver clicks Start Ride, the van appears here live.</p>
        ) : (
          <>
            <div className="table-wrap">
              <table className="data-table">
                <thead><tr><th>Route</th><th>Van</th><th>Driver</th><th>Started</th><th>Last GPS</th><th>Track</th></tr></thead>
                <tbody>
                  {activeRides.map((r) => (
                    <tr key={r.id}>
                      <td><strong>{r.routeCode}</strong> — {r.routeName}</td>
                      <td>{r.vanRegistration}</td>
                      <td>{r.driverName}</td>
                      <td>{r.startedAt ? new Date(r.startedAt).toLocaleTimeString() : '—'}</td>
                      <td className="mono">
                        {r.lastLatitude != null ? `${Number(r.lastLatitude).toFixed(5)}, ${Number(r.lastLongitude).toFixed(5)}` : 'Waiting for GPS'}
                      </td>
                      <td>
                        <button
                          type="button"
                          className={`btn btn-sm ${r.id === selectedRideId ? 'btn-primary' : 'btn-secondary'}`}
                          onClick={() => setSelectedRideId(r.id)}
                        >
                          {r.id === selectedRideId ? 'Tracking' : 'Track'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {selectedRoute && (
              <RouteMapView
                stops={selectedRoute.stops}
                encodedPolyline={selectedRoute.encodedPolyline}
                stopEtas={liveEtas}
                liveLocation={livePos}
                height={380}
              />
            )}
          </>
        )}
      </article>
    </div>
  );
}
