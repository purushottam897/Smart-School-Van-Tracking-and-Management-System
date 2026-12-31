import { useEffect, useState } from 'react';
import { adminApi } from '../../api/services';

const EMPTY = {
  fullName: '', className: '', section: '', admissionNumber: '', admissionDate: '', dateOfBirth: '',
  pickupAddress: '', pickupLat: '', pickupLng: '', dropoffAddress: '', dropoffLat: '', dropoffLng: '',
  expectedParentName: '', expectedParentEmail: '', expectedParentMobile: '',
  secondaryParentEmail: '', secondaryParentMobile: '',
};

export default function AdminStudentsPage() {
  const [students, setStudents] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null);
  const [search, setSearch] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = async () => {
    try { setStudents(await adminApi.listStudents()); } catch (e) { setErr(e.message); }
  };
  useEffect(() => { load(); }, []);

  const toPayload = () => ({
    ...form,
    admissionDate: form.admissionDate || null,
    dateOfBirth: form.dateOfBirth || null,
    pickupLat: form.pickupLat === '' ? null : Number(form.pickupLat),
    pickupLng: form.pickupLng === '' ? null : Number(form.pickupLng),
    dropoffLat: form.dropoffLat === '' ? null : Number(form.dropoffLat),
    dropoffLng: form.dropoffLng === '' ? null : Number(form.dropoffLng),
  });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setMsg(''); setErr('');
    try {
      if (editingId) {
        await adminApi.updateStudent(editingId, toPayload());
        setMsg('Student record updated.');
      } else {
        const s = await adminApi.createStudent(toPayload());
        setMsg(`Student created with auto-generated Student ID: ${s.studentCode}`);
      }
      setForm(EMPTY); setEditingId(null); load();
    } catch (e2) {
      setErr(e2.message);
    }
  };

  const handleGeocode = async (id) => {
    setMsg(''); setErr('');
    try {
      const s = await adminApi.geocodeStudent(id);
      setMsg(`Geocoded ${s.studentCode}: ${s.pickupLat}, ${s.pickupLng}`);
      load();
    } catch (e2) {
      setErr(e2.message);
    }
  };

  const toggleActive = async (s) => {
    setMsg(''); setErr('');
    try {
      await adminApi.updateStudent(s.id, {
        fullName: s.fullName, className: s.className, section: s.section,
        admissionNumber: s.admissionNumber, admissionDate: s.admissionDate, dateOfBirth: s.dateOfBirth,
        pickupAddress: s.pickupAddress, pickupLat: s.pickupLat, pickupLng: s.pickupLng,
        dropoffAddress: s.dropoffAddress, dropoffLat: s.dropoffLat, dropoffLng: s.dropoffLng,
        expectedParentName: s.expectedParentName, expectedParentEmail: s.expectedParentEmail,
        expectedParentMobile: s.expectedParentMobile, secondaryParentEmail: s.secondaryParentEmail,
        secondaryParentMobile: s.secondaryParentMobile, active: !s.active,
      });
      setMsg(`Student ${s.studentCode} ${s.active ? 'deactivated' : 'activated'}.`);
      load();
    } catch (e2) {
      setErr(e2.message);
    }
  };

  const filtered = students.filter((s) =>
    `${s.studentCode} ${s.fullName} ${s.className} ${s.section} ${s.expectedParentEmail || ''}`.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Student Management</h1>
          <p className="page-subtitle">Student IDs (e.g. <code>KL20271001</code>) are generated automatically. Pre-register authorized primary &amp; secondary parent contacts for registration verification.</p>
        </div>
      </div>

      {err && <div className="alert alert-error">{err}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}

      <article className="card">
        <h3>{editingId ? 'Edit Student' : 'Add New Student'}</h3>
        <form className="form-grid" onSubmit={handleSubmit}>
          <div className="field"><label>Student Name</label><input className="input" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></div>
          <div className="field"><label>Class</label><input className="input" required value={form.className} onChange={(e) => setForm({ ...form, className: e.target.value })} placeholder="e.g. 5" /></div>
          <div className="field"><label>Section</label><input className="input" required value={form.section} onChange={(e) => setForm({ ...form, section: e.target.value })} placeholder="e.g. A" /></div>
          <div className="field"><label>Admission Number</label><input className="input" value={form.admissionNumber} onChange={(e) => setForm({ ...form, admissionNumber: e.target.value })} /></div>
          <div className="field"><label>Admission Date</label><input type="date" className="input" value={form.admissionDate} onChange={(e) => setForm({ ...form, admissionDate: e.target.value })} /></div>
          <div className="field"><label>Date of Birth</label><input type="date" className="input" value={form.dateOfBirth} onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })} /></div>
          <div className="field field-full"><label>Pickup Address</label><input className="input" required value={form.pickupAddress} onChange={(e) => setForm({ ...form, pickupAddress: e.target.value })} /></div>
          <div className="field"><label>Pickup Latitude (optional)</label><input type="number" step="any" className="input" value={form.pickupLat} onChange={(e) => setForm({ ...form, pickupLat: e.target.value })} placeholder="e.g. 12.9716" /></div>
          <div className="field"><label>Pickup Longitude (optional)</label><input type="number" step="any" className="input" value={form.pickupLng} onChange={(e) => setForm({ ...form, pickupLng: e.target.value })} placeholder="e.g. 77.5946" /></div>
          <div className="field field-full"><label>Drop-off Address</label><input className="input" required value={form.dropoffAddress} onChange={(e) => setForm({ ...form, dropoffAddress: e.target.value })} /></div>
          <div className="field"><label>Drop-off Latitude (optional)</label><input type="number" step="any" className="input" value={form.dropoffLat} onChange={(e) => setForm({ ...form, dropoffLat: e.target.value })} /></div>
          <div className="field"><label>Drop-off Longitude (optional)</label><input type="number" step="any" className="input" value={form.dropoffLng} onChange={(e) => setForm({ ...form, dropoffLng: e.target.value })} /></div>
          <div className="field"><label>Primary Parent Name</label><input className="input" value={form.expectedParentName} onChange={(e) => setForm({ ...form, expectedParentName: e.target.value })} /></div>
          <div className="field"><label>Primary Parent Email</label><input type="email" className="input" value={form.expectedParentEmail} onChange={(e) => setForm({ ...form, expectedParentEmail: e.target.value })} /></div>
          <div className="field"><label>Primary Parent Mobile (10 digits)</label><input className="input" type="tel" inputMode="numeric" pattern="[0-9]{10}" maxLength={10} placeholder="9845100001" value={form.expectedParentMobile} onChange={(e) => setForm({ ...form, expectedParentMobile: e.target.value.replace(/\D/g, '').slice(0, 10) })} /></div>
          <div className="field"><label>2nd Authorized Parent Email</label><input type="email" className="input" value={form.secondaryParentEmail} onChange={(e) => setForm({ ...form, secondaryParentEmail: e.target.value })} /></div>
          <div className="field"><label>2nd Authorized Parent Mobile (10 digits)</label><input className="input" type="tel" inputMode="numeric" pattern="[0-9]{10}" maxLength={10} placeholder="9845200001" value={form.secondaryParentMobile} onChange={(e) => setForm({ ...form, secondaryParentMobile: e.target.value.replace(/\D/g, '').slice(0, 10) })} /></div>
          <div className="field-full row-actions">
            <button type="submit" className="btn btn-primary">{editingId ? 'Save Student' : 'Add Student'}</button>
            {editingId && <button type="button" className="btn btn-secondary" onClick={() => { setEditingId(null); setForm(EMPTY); }}>Cancel</button>}
          </div>
        </form>
      </article>

      <article className="card">
        <div className="toolbar">
          <h3>Students ({filtered.length})</h3>
          <input className="input ml-auto" style={{ maxInlineSize: '18rem' }} placeholder="Search ID, name, class…" value={search} onChange={(e) => setSearch(e.target.value)} />
        </div>
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Student ID</th><th>Name / Class</th><th>Authorized Parent</th><th>Geocode</th><th>Route / Van</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
              {filtered.length === 0 && <tr><td colSpan={7} className="muted">No students added yet.</td></tr>}
              {filtered.map((s) => (
                <tr key={s.id}>
                  <td className="mono"><strong>{s.studentCode}</strong></td>
                  <td><strong>{s.fullName}</strong><div className="muted">Class {s.className} - {s.section}</div></td>
                  <td>
                    <div><strong>{s.expectedParentName || 'Primary'}</strong></div>
                    <div>{s.expectedParentEmail || '—'}</div>
                    <div className="muted">{s.expectedParentMobile || ''}</div>
                    {s.secondaryParentEmail && (
                      <div className="muted" style={{ marginBlockStart: '0.25rem' }}>
                        <strong>2nd:</strong> {s.secondaryParentEmail} · {s.secondaryParentMobile || ''}
                      </div>
                    )}
                  </td>
                  <td>
                    <span className={`badge ${s.geocodeStatus === 'GEOCODED' ? 'badge-green' : 'badge-amber'}`}>{s.geocodeStatus}</span>
                    {s.pickupLat != null && <div className="muted mono">{Number(s.pickupLat).toFixed(4)}, {Number(s.pickupLng).toFixed(4)}</div>}
                  </td>
                  <td><div>{s.routeName || 'Unassigned'}</div><div className="muted">{s.vanReg || ''} {s.driverName ? `· ${s.driverName}` : ''}</div></td>
                  <td><span className={`badge ${s.active ? 'badge-green' : 'badge-red'}`}>{s.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
                  <td>
                    <div className="row-actions">
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => {
                        setEditingId(s.id);
                        setForm({
                          fullName: s.fullName, className: s.className, section: s.section,
                          admissionNumber: s.admissionNumber || '', admissionDate: s.admissionDate || '', dateOfBirth: s.dateOfBirth || '',
                          pickupAddress: s.pickupAddress, pickupLat: s.pickupLat ?? '', pickupLng: s.pickupLng ?? '',
                          dropoffAddress: s.dropoffAddress, dropoffLat: s.dropoffLat ?? '', dropoffLng: s.dropoffLng ?? '',
                          expectedParentName: s.expectedParentName || '', expectedParentEmail: s.expectedParentEmail || '',
                          expectedParentMobile: s.expectedParentMobile || '', secondaryParentEmail: s.secondaryParentEmail || '',
                          secondaryParentMobile: s.secondaryParentMobile || '',
                        });
                      }}>Edit</button>
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => handleGeocode(s.id)}>Geocode</button>
                      <button type="button" className={`btn btn-sm ${s.active ? 'btn-danger' : 'btn-success'}`} onClick={() => toggleActive(s)}>
                        {s.active ? 'Deactivate' : 'Activate'}
                      </button>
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
