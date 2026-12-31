import { useEffect, useState } from 'react';
import { adminApi } from '../../api/services';
import RouteMapView from '../../components/RouteMapView';

const EMPTY_ROUTE = {
  routeCode: '', name: '', routeType: 'MORNING_PICKUP',
  originLabel: 'Depot', originAddress: '', originLat: '', originLng: '',
  destinationLabel: 'School Campus', destinationAddress: '', destinationLat: '', destinationLng: '',
  scheduledStartTime: '07:15',
};

export default function AdminRoutesPage() {
  const [routes, setRoutes] = useState([]);
  const [students, setStudents] = useState([]);
  const [vans, setVans] = useState([]);
  const [drivers, setDrivers] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [routeForm, setRouteForm] = useState(EMPTY_ROUTE);
  const [stopForm, setStopForm] = useState({ stopOrder: '1', stopName: '', stopType: 'PICKUP', address: '', latitude: '', longitude: '', geofenceRadiusMeters: '100' });
  const [assignStudentIds, setAssignStudentIds] = useState([]);
  const [assignRes, setAssignRes] = useState({ vanId: '', driverId: '' });
  const [trafficAware, setTrafficAware] = useState(true);
  const [delayMsg, setDelayMsg] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = async () => {
    try {
      const [r, s, v, d] = await Promise.all([adminApi.listRoutes(), adminApi.listStudents(), adminApi.listVans(), adminApi.listDrivers()]);
      setRoutes(r); setStudents(s.filter((x) => x.active)); setVans(v.filter((x) => x.active)); setDrivers(d.filter((x) => x.active));
      if (!selectedId && r.length > 0) setSelectedId(r[0].id);
    } catch (e) { setErr(e.message); }
  };
  useEffect(() => { load(); }, []);

  const selected = routes.find((r) => r.id === selectedId) || null;

  const createRoute = async (e) => {
    e.preventDefault(); setMsg(''); setErr('');
    try {
      const created = await adminApi.createRoute({
        ...routeForm,
        originLat: routeForm.originLat === '' ? null : Number(routeForm.originLat),
        originLng: routeForm.originLng === '' ? null : Number(routeForm.originLng),
        destinationLat: routeForm.destinationLat === '' ? null : Number(routeForm.destinationLat),
        destinationLng: routeForm.destinationLng === '' ? null : Number(routeForm.destinationLng),
        scheduledStartTime: routeForm.scheduledStartTime || null,
      });
      setRouteForm(EMPTY_ROUTE); setSelectedId(created.id); setMsg(`Route ${created.routeCode} created.`);
      load();
    } catch (e2) { setErr(e2.message); }
  };

  const addStop = async (e) => {
    e.preventDefault(); if (!selected) return; setMsg(''); setErr('');
    try {
      await adminApi.addStop(selected.id, {
        stopOrder: Number(stopForm.stopOrder), stopName: stopForm.stopName, stopType: stopForm.stopType,
        address: stopForm.address, latitude: Number(stopForm.latitude), longitude: Number(stopForm.longitude),
        geofenceRadiusMeters: Number(stopForm.geofenceRadiusMeters || 100),
      });
      setStopForm({ ...stopForm, stopName: '', address: '', stopOrder: String((selected.stops?.length || 0) + 2) });
      setMsg('Stop added.'); load();
    } catch (e2) { setErr(e2.message); }
  };

  const assignStudents = async () => {
    if (!selected || assignStudentIds.length === 0) return; setMsg(''); setErr('');
    try {
      await adminApi.assignStudents(selected.id, { studentIds: assignStudentIds.map(Number), direction: selected.routeType });
      setAssignStudentIds([]); setMsg('Students assigned to route.'); load();
    } catch (e2) { setErr(e2.message); }
  };

  const optimize = async () => {
    if (!selected) return; setMsg(''); setErr('');
    try {
      const updated = await adminApi.optimizeRoute({ routeId: selected.id, trafficAware });
      setMsg(`Route optimized (${(updated.totalDistanceMeters / 1000).toFixed(2)} km, ~${Math.round(updated.estimatedDurationSeconds / 60)} min). Review and approve before assigning to driver.`);
      load();
    } catch (e2) { setErr(e2.message); }
  };

  const approve = async () => {
    if (!selected) return; setMsg(''); setErr('');
    try { await adminApi.approveRoute(selected.id); setMsg('Route approved and ready for driver rides.'); load(); }
    catch (e2) { setErr(e2.message); }
  };

  const assignVanAndDriver = async (e) => {
    e.preventDefault(); if (!selected) return; setMsg(''); setErr('');
    try {
      await adminApi.assignResources(selected.id, { vanId: Number(assignRes.vanId), driverId: Number(assignRes.driverId) });
      setMsg('Van and driver assigned.'); load();
    } catch (e2) { setErr(e2.message); }
  };

  const sendDelay = async (e) => {
    e.preventDefault(); if (!selected || !delayMsg.trim()) return; setMsg(''); setErr('');
    try { await adminApi.delayAlert(selected.id, delayMsg); setDelayMsg(''); setMsg('Delay alert sent to linked parents.'); }
    catch (e2) { setErr(e2.message); }
  };

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Routes &amp; Automatic Optimization</h1>
          <p className="page-subtitle">Create routes, assign students, optimize stop order (uses Google Routes API when configured, or Haversine sequence with OSRM road map), approve, and assign driver/van.</p>
        </div>
      </div>

      {err && <div className="alert alert-error">{err}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}

      <article className="card">
        <h3>Create New Route</h3>
        <form className="form-grid" onSubmit={createRoute}>
          <div className="field"><label>Route Code</label><input className="input" required value={routeForm.routeCode} onChange={(e) => setRouteForm({ ...routeForm, routeCode: e.target.value })} placeholder="RT-NORTH-01" /></div>
          <div className="field"><label>Route Name</label><input className="input" required value={routeForm.name} onChange={(e) => setRouteForm({ ...routeForm, name: e.target.value })} placeholder="North Corridor Morning" /></div>
          <div className="field">
            <label>Type</label>
            <select className="select" value={routeForm.routeType} onChange={(e) => setRouteForm({ ...routeForm, routeType: e.target.value })}>
              <option value="MORNING_PICKUP">Morning Pickup</option>
              <option value="AFTERNOON_DROPOFF">Afternoon Drop-off</option>
              <option value="BOTH">Both</option>
            </select>
          </div>
          <div className="field"><label>Scheduled Start</label><input type="time" className="input" value={routeForm.scheduledStartTime} onChange={(e) => setRouteForm({ ...routeForm, scheduledStartTime: e.target.value })} /></div>
          <div className="field"><label>Origin Label</label><input className="input" required value={routeForm.originLabel} onChange={(e) => setRouteForm({ ...routeForm, originLabel: e.target.value })} /></div>
          <div className="field"><label>Origin Address</label><input className="input" required value={routeForm.originAddress} onChange={(e) => setRouteForm({ ...routeForm, originAddress: e.target.value })} /></div>
          <div className="field"><label>Origin Lat</label><input type="number" step="any" className="input" value={routeForm.originLat} onChange={(e) => setRouteForm({ ...routeForm, originLat: e.target.value })} placeholder="13.0358" /></div>
          <div className="field"><label>Origin Lng</label><input type="number" step="any" className="input" value={routeForm.originLng} onChange={(e) => setRouteForm({ ...routeForm, originLng: e.target.value })} placeholder="77.5970" /></div>
          <div className="field"><label>School / Destination Label</label><input className="input" required value={routeForm.destinationLabel} onChange={(e) => setRouteForm({ ...routeForm, destinationLabel: e.target.value })} /></div>
          <div className="field"><label>Destination Address</label><input className="input" required value={routeForm.destinationAddress} onChange={(e) => setRouteForm({ ...routeForm, destinationAddress: e.target.value })} /></div>
          <div className="field"><label>Dest Lat</label><input type="number" step="any" className="input" value={routeForm.destinationLat} onChange={(e) => setRouteForm({ ...routeForm, destinationLat: e.target.value })} placeholder="12.9716" /></div>
          <div className="field"><label>Dest Lng</label><input type="number" step="any" className="input" value={routeForm.destinationLng} onChange={(e) => setRouteForm({ ...routeForm, destinationLng: e.target.value })} placeholder="77.5946" /></div>
          <div className="field-full"><button type="submit" className="btn btn-primary">Create Route</button></div>
        </form>
      </article>

      {routes.length > 0 && (
        <div className="toolbar">
          <label htmlFor="route-select"><strong>Manage Route:</strong></label>
          <select id="route-select" className="select" style={{ maxInlineSize: '24rem' }} value={selectedId || ''} onChange={(e) => setSelectedId(Number(e.target.value))}>
            {routes.map((r) => (
              <option key={r.id} value={r.id}>{r.routeCode} — {r.name} ({r.approvalStatus})</option>
            ))}
          </select>
        </div>
      )}

      {selected && (
        <>
          <article className="card">
            <div className="page-header">
              <div>
                <h3>{selected.routeCode} — {selected.name}</h3>
                <div className="flex-row" style={{ marginBlockStart: '0.35rem' }}>
                  <span className={`badge ${selected.approvalStatus === 'APPROVED' ? 'badge-green' : 'badge-amber'}`}>{selected.approvalStatus}</span>
                  <span className="badge badge-sky">Van: {selected.vanReg || 'Unassigned'}</span>
                  <span className="badge badge-sky">Driver: {selected.driverName || 'Unassigned'}</span>
                  {selected.totalDistanceMeters != null && (
                    <span className="badge badge-gray">{(selected.totalDistanceMeters / 1000).toFixed(2)} km · ~{Math.round(selected.estimatedDurationSeconds / 60)} min</span>
                  )}
                </div>
              </div>
              <div className="row-actions">
                <label className="checkbox-row"><input type="checkbox" checked={trafficAware} onChange={(e) => setTrafficAware(e.target.checked)} /> Traffic-aware</label>
                <button type="button" className="btn btn-navy btn-sm" onClick={optimize}>Optimize Route</button>
                <button type="button" className="btn btn-success btn-sm" onClick={approve}>Approve Route</button>
              </div>
            </div>

            {selected.optimizationNotes && <div className="alert alert-warn">{selected.optimizationNotes}</div>}
            <RouteMapView stops={selected.stops} encodedPolyline={selected.encodedPolyline} height={340} />
          </article>

          <div className="card-grid">
            <article className="card">
              <h3>Assign Van &amp; Driver</h3>
              <form className="form-stack" onSubmit={assignVanAndDriver}>
                <select className="select" required value={assignRes.vanId} onChange={(e) => setAssignRes({ ...assignRes, vanId: e.target.value })}>
                  <option value="">Select van…</option>
                  {vans.map((v) => <option key={v.id} value={v.id}>{v.registrationNumber} ({v.capacity} seats)</option>)}
                </select>
                <select className="select" required value={assignRes.driverId} onChange={(e) => setAssignRes({ ...assignRes, driverId: e.target.value })}>
                  <option value="">Select driver…</option>
                  {drivers.map((d) => <option key={d.id} value={d.id}>{d.fullName}</option>)}
                </select>
                <button type="submit" className="btn btn-primary btn-sm">Assign Resources</button>
              </form>

              <h3 style={{ marginBlockStart: '0.75rem' }}>Send Delay / Route Change Alert</h3>
              <form className="form-stack" onSubmit={sendDelay}>
                <input className="input" placeholder="e.g. Van delayed by 10 min due to rain" value={delayMsg} onChange={(e) => setDelayMsg(e.target.value)} />
                <button type="submit" className="btn btn-secondary btn-sm">Notify Linked Parents</button>
              </form>
            </article>

            <article className="card">
              <h3>Assign Students ({selected.students.length} assigned)</h3>
              <div style={{ maxBlockSize: '12rem', overflowY: 'auto', display: 'grid', gap: '0.35rem' }}>
                {students.map((s) => (
                  <label key={s.id} className="checkbox-row">
                    <input
                      type="checkbox"
                      checked={assignStudentIds.includes(s.id)}
                      onChange={(e) => setAssignStudentIds((prev) => e.target.checked ? [...prev, s.id] : prev.filter((id) => id !== s.id))}
                    />
                    <span><strong className="mono">{s.studentCode}</strong> {s.fullName} {s.pickupLat == null ? '(no coords)' : ''}</span>
                  </label>
                ))}
              </div>
              <button type="button" className="btn btn-primary btn-sm" onClick={assignStudents} disabled={assignStudentIds.length === 0}>
                Assign Selected ({assignStudentIds.length})
              </button>
            </article>
          </div>

          <div className="card-grid">
            <article className="card">
              <h3>Ordered Route Stops ({selected.stops.length})</h3>
              {selected.stops.length === 0 ? <p className="muted">Add stops manually or click Optimize Route after assigning students with coordinates.</p> : (
                <ul className="stop-list">
                  {selected.stops.map((st) => (
                    <li key={st.id} className="stop-item">
                      <div className="flex-row" style={{ alignItems: 'flex-start' }}>
                        <span className="stop-index">{st.stopOrder}</span>
                        <div>
                          <strong>{st.stopName}</strong> <span className="badge badge-gray">{st.stopType}</span>
                          <div className="muted">{st.address}</div>
                          <div className="muted mono">{Number(st.latitude).toFixed(5)}, {Number(st.longitude).toFixed(5)} · geofence {st.geofenceRadiusMeters}m</div>
                        </div>
                      </div>
                      <button type="button" className="btn btn-danger btn-sm" onClick={async () => { await adminApi.deleteStop(selected.id, st.id); load(); }}>Remove</button>
                    </li>
                  ))}
                </ul>
              )}
            </article>

            <article className="card">
              <h3>Add Manual Stop</h3>
              <form className="form-grid" onSubmit={addStop}>
                <div className="field"><label>Order</label><input type="number" min="1" required className="input" value={stopForm.stopOrder} onChange={(e) => setStopForm({ ...stopForm, stopOrder: e.target.value })} /></div>
                <div className="field">
                  <label>Type</label>
                  <select className="select" value={stopForm.stopType} onChange={(e) => setStopForm({ ...stopForm, stopType: e.target.value })}>
                    <option value="ORIGIN">Origin</option><option value="PICKUP">Pickup</option><option value="DROPOFF">Drop-off</option><option value="SCHOOL">School</option>
                  </select>
                </div>
                <div className="field field-full"><label>Stop Name</label><input className="input" required value={stopForm.stopName} onChange={(e) => setStopForm({ ...stopForm, stopName: e.target.value })} /></div>
                <div className="field field-full"><label>Address</label><input className="input" required value={stopForm.address} onChange={(e) => setStopForm({ ...stopForm, address: e.target.value })} /></div>
                <div className="field"><label>Latitude</label><input type="number" step="any" required className="input" value={stopForm.latitude} onChange={(e) => setStopForm({ ...stopForm, latitude: e.target.value })} /></div>
                <div className="field"><label>Longitude</label><input type="number" step="any" required className="input" value={stopForm.longitude} onChange={(e) => setStopForm({ ...stopForm, longitude: e.target.value })} /></div>
                <div className="field-full"><button type="submit" className="btn btn-secondary btn-sm">Add Stop</button></div>
              </form>
            </article>
          </div>
        </>
      )}
    </div>
  );
}
