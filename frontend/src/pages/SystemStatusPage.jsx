import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { fetchSystemHealth } from '../api/healthApi';

export default function SystemStatusPage() {
  const [state, setState] = useState({ loading: true, data: null, error: null, checkedAt: null });

  const check = useCallback(async () => {
    setState((prev) => ({ ...prev, loading: true, error: null }));
    try {
      const data = await fetchSystemHealth();
      setState({ loading: false, data, error: null, checkedAt: new Date().toLocaleTimeString() });
    } catch (err) {
      setState({
        loading: false,
        data: err.data && typeof err.data === 'object' ? err.data : null,
        error: err.message,
        checkedAt: new Date().toLocaleTimeString(),
      });
    }
  }, []);

  useEffect(() => { check(); }, [check]);

  const dbUp = state.data?.database === 'UP';

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">System Health &amp; Status</h1>
          <p className="page-subtitle">Live check against <code>GET /api/health</code> and MySQL 8.0.</p>
        </div>
        <div className="row-actions">
          <button type="button" className="btn btn-primary btn-sm" onClick={check} disabled={state.loading}>
            {state.loading ? 'Checking…' : 'Re-check'}
          </button>
          <Link to="/login" className="btn btn-secondary btn-sm">Go to Login</Link>
        </div>
      </div>

      {state.error && !state.data && <div className="alert alert-warn">Backend API offline: {state.error}</div>}
      {dbUp && <div className="alert alert-success">Frontend ↔ Backend ↔ MySQL 8.0 verified live at {state.checkedAt}.</div>}

      <section className="kpi-grid">
        <article className="kpi-card">
          <span className="kpi-label">Frontend</span>
          <span className="kpi-value" style={{ fontSize: '1.35rem' }}>React + Vite</span>
          <span className="badge badge-green">RUNNING</span>
        </article>
        <article className="kpi-card">
          <span className="kpi-label">Backend API</span>
          <span className="kpi-value" style={{ fontSize: '1.35rem' }}>{state.data ? state.data.status : 'OFFLINE'}</span>
          <span className={`badge ${state.data ? 'badge-green' : 'badge-red'}`}>{state.data?.phase || 'WAITING'}</span>
        </article>
        <article className="kpi-card">
          <span className="kpi-label">MySQL 8.0</span>
          <span className="kpi-value" style={{ fontSize: '1.35rem' }}>{dbUp ? 'UP' : 'DOWN'}</span>
          <span className={`badge ${dbUp ? 'badge-green' : 'badge-amber'}`}>19 Tables (Flyway V1)</span>
        </article>
      </section>
    </div>
  );
}
