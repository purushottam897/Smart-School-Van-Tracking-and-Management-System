import { useEffect, useState } from 'react';
import { adminApi } from '../../api/services';
import ConfirmDialog from '../../components/ConfirmDialog';

export default function AdminParentsPage() {
  const [parents, setParents] = useState([]);
  const [students, setStudents] = useState([]);
  const [linkForm, setLinkForm] = useState({ parentId: '', studentId: '', relationshipType: 'GUARDIAN', primary: false });
  const [revokeTarget, setRevokeTarget] = useState(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = async () => {
    try {
      const [p, s] = await Promise.all([adminApi.listParents(), adminApi.listStudents()]);
      setParents(p); setStudents(s);
    } catch (e) { setErr(e.message); }
  };
  useEffect(() => { load(); }, []);

  const handleLink = async (e) => {
    e.preventDefault();
    setMsg(''); setErr('');
    try {
      await adminApi.linkParent({
        parentId: Number(linkForm.parentId),
        studentId: Number(linkForm.studentId),
        relationshipType: linkForm.relationshipType,
        primary: linkForm.primary,
      });
      setMsg('Parent linked to student.');
      setLinkForm({ parentId: '', studentId: '', relationshipType: 'GUARDIAN', primary: false });
      load();
    } catch (e2) { setErr(e2.message); }
  };

  const handleRevoke = async () => {
    if (!revokeTarget) return;
    try {
      await adminApi.revokeLink(revokeTarget.linkId);
      setMsg('Parent-student association removed.');
      setRevokeTarget(null);
      load();
    } catch (e2) { setErr(e2.message); setRevokeTarget(null); }
  };

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Parent Management</h1>
          <p className="page-subtitle">Manage registered parent accounts, multi-child links, and authorized associations (max 2 active parents per student).</p>
        </div>
      </div>

      {err && <div className="alert alert-error">{err}</div>}
      {msg && <div className="alert alert-success">{msg}</div>}

      <article className="card">
        <h3>Link Parent to Student</h3>
        <form className="form-grid" onSubmit={handleLink}>
          <div className="field">
            <label>Parent</label>
            <select className="select" required value={linkForm.parentId} onChange={(e) => setLinkForm({ ...linkForm, parentId: e.target.value })}>
              <option value="">Select parent…</option>
              {parents.map((p) => <option key={p.id} value={p.id}>{p.fullName} ({p.email})</option>)}
            </select>
          </div>
          <div className="field">
            <label>Student</label>
            <select className="select" required value={linkForm.studentId} onChange={(e) => setLinkForm({ ...linkForm, studentId: e.target.value })}>
              <option value="">Select student…</option>
              {students.map((s) => <option key={s.id} value={s.id}>{s.studentCode} — {s.fullName}</option>)}
            </select>
          </div>
          <div className="field">
            <label>Relationship</label>
            <select className="select" value={linkForm.relationshipType} onChange={(e) => setLinkForm({ ...linkForm, relationshipType: e.target.value })}>
              <option value="FATHER">Father</option>
              <option value="MOTHER">Mother</option>
              <option value="GUARDIAN">Guardian</option>
              <option value="OTHER">Other</option>
            </select>
          </div>
          <div className="field" style={{ alignSelf: 'end' }}>
            <button type="submit" className="btn btn-primary">Link Student</button>
          </div>
        </form>
      </article>

      <article className="card">
        <h3>Registered Parents ({parents.length})</h3>
        <div className="table-wrap">
          <table className="data-table">
            <thead><tr><th>Parent</th><th>Contact</th><th>Verification</th><th>FCM Push</th><th>Linked Children</th></tr></thead>
            <tbody>
              {parents.length === 0 && <tr><td colSpan={5} className="muted">No parents registered yet. Parents register using Student ID, email, and mobile at <code>/register-parent</code>.</td></tr>}
              {parents.map((p) => (
                <tr key={p.id}>
                  <td><strong>{p.fullName}</strong></td>
                  <td><div>{p.email}</div><div className="muted">{p.mobileNumber}</div></td>
                  <td><span className={`badge ${p.verified ? 'badge-green' : 'badge-amber'}`}>{p.verified ? 'VERIFIED' : 'PENDING'}</span></td>
                  <td><span className={`badge ${p.hasFcmToken ? 'badge-green' : 'badge-gray'}`}>{p.hasFcmToken ? 'TOKEN READY' : 'IN-APP ONLY'}</span></td>
                  <td>
                    {p.linkedChildren.length === 0 ? <span className="muted">None linked</span> : (
                      <div className="stack-sm">
                        {p.linkedChildren.map((c) => (
                          <div key={c.linkId} className="flex-row">
                            <span className="badge badge-sky">{c.studentCode} · {c.fullName}</span>
                            <button type="button" className="btn btn-danger btn-sm" onClick={() => setRevokeTarget(c)}>Unlink</button>
                          </div>
                        ))}
                      </div>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </article>

      <ConfirmDialog
        open={Boolean(revokeTarget)}
        title="Remove Parent-Student Link?"
        message={revokeTarget ? `Revoke access to ${revokeTarget.fullName} (${revokeTarget.studentCode})?` : ''}
        danger
        confirmLabel="Revoke Link"
        onConfirm={handleRevoke}
        onCancel={() => setRevokeTarget(null)}
      />
    </div>
  );
}
