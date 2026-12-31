import { useEffect, useState } from 'react';
import { adminApi } from '../../api/services';

const EMPTY = { registrationNumber: '', model: '', manufacturer: '', capacity: '14', assignedDriverId: '', active: true, notes: '' };

export default function AdminVansPage() {
  const [vans, setVans] = useState([]);
  const [drivers, setDrivers] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = async () => {
    try {
      const [v, d] = await Promise.all([adminApi.listVans(), adminApi.listDrivers()]);
      setVans(v); setDrivers(d);
    } catch (e) { setErr(e.message); }
  };
  useEffect(() => { load(); }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setMsg(''); setErr('');
    const payload = {
      ...form,
      capacity: Number(form.capacity),
      assignedDriverId: form.assignedDriverId ? Number(form.assignedDriverId) : null,
    };
    try {
      if (editingId) {
        await adminApi.updateVan(editingId, payload);
        setMsg('Van updated.');
      } else {
        await adminApi.createVan(payload);
        setMsg('Van registered.');
      }
      setForm(EMPTY); setEditingId(null); load();
    } catch (e2) { setErr(e2.message); }
  };

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Van Management</h1>
          <p className="page-subtitle">Register school vehicles, manage seating capacity, and assign drivers.</p>
        </div>
      </div>

      {err && <div className="alert alert-error">{err}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}

      <article className="card">
        <h3>{editingId ? 'Edit Van' : 'Register Van'}</h3>
        <form className="form-grid" onSubmit={handleSubmit}>
          <div className="field"><label>Registration Number</label><input className="input" required value={form.registrationNumber} onChange={(e) => setForm({ ...form, registrationNumber: e.target.value })} placeholder="KA-01-SV-1004" /></div>
          <div className="field"><label>Model</label><input className="input" required value={form.model} onChange={(e) => setForm({ ...form, model: e.target.value })} placeholder="Traveller 14-Seater" /></div>
          <div className="field"><label>Manufacturer</label><input className="input" value={form.manufacturer} onChange={(e) => setForm({ ...form, manufacturer: e.target.value })} placeholder="Force Motors" /></div>
          <div className="field"><label>Seating Capacity</label><input type="number" min="1" max="100" className="input" required value={form.capacity} onChange={(e) => setForm({ ...form, capacity: e.target.value })} /></div>
          <div className="field">
            <label>Assigned Driver</label>
            <select className="select" value={form.assignedDriverId} onChange={(e) => setForm({ ...form, assignedDriverId: e.target.value })}>
              <option value="">Unassigned</option>
              {drivers.filter((d) => d.active).map((d) => <option key={d.id} value={d.id}>{d.fullName}</option>)}
            </select>
          </div>
          <div className="field" style={{ alignSelf: 'end' }}>
            <label className="checkbox-row"><input type="checkbox" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} /> Active Vehicle</label>
          </div>
          <div className="field field-full"><label>Notes</label><input className="input" value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} /></div>
          <div className="field-full row-actions">
            <button type="submit" className="btn btn-primary">{editingId ? 'Save Van' : 'Register Van'}</button>
            {editingId && <button type="button" className="btn btn-secondary" onClick={() => { setEditingId(null); setForm(EMPTY); }}>Cancel</button>}
          </div>
        </form>
      </article>

      <article className="card">
        <h3>Fleet ({vans.length})</h3>
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Registration</th><th>Model</th><th>Capacity</th><th>Assigned Driver</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>
              {vans.length === 0 && <tr><td colSpan={6} className="muted">No vans registered yet.</td></tr>}
              {vans.map((v) => (
                <tr key={v.id}>
                  <td className="mono"><strong>{v.registrationNumber}</strong></td>
                  <td>{v.model} <span className="muted">{v.manufacturer || ''}</span></td>
                  <td>{v.capacity} seats</td>
                  <td>{v.assignedDriverName || <span className="muted">Unassigned</span>}</td>
                  <td><span className={`badge ${v.active ? 'badge-green' : 'badge-red'}`}>{v.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
                  <td>
                    <button type="button" className="btn btn-secondary btn-sm" onClick={() => {
                      setEditingId(v.id);
                      setForm({
                        registrationNumber: v.registrationNumber, model: v.model, manufacturer: v.manufacturer || '',
                        capacity: String(v.capacity), assignedDriverId: v.assignedDriverId ? String(v.assignedDriverId) : '',
                        active: v.active, notes: v.notes || '',
                      });
                    }}>Edit</button>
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
