import { useEffect, useState } from 'react';
import { parentApi } from '../../api/services';
import { createStompClient } from '../../utils/websocket';

export default function ParentNotificationsPage() {
  const [items, setItems] = useState([]);
  const [err, setErr] = useState('');

  const load = async () => {
    try { setItems(await parentApi.notifications()); } catch (e) { setErr(e.message); }
  };

  useEffect(() => {
    load();
    const client = createStompClient((stomp) => {
      stomp.subscribe('/user/queue/notifications', (frame) => {
        try {
          const incoming = JSON.parse(frame.body);
          setItems((prev) => [incoming, ...prev.filter((i) => i.id !== incoming.id)]);
        } catch {}
      });
    });
    return () => { client.deactivate(); };
  }, []);

  const markRead = async (id) => {
    try {
      await parentApi.markRead(id);
      setItems((prev) => prev.map((i) => (i.id === id ? { ...i, read: true } : i)));
    } catch (e) { setErr(e.message); }
  };

  const markAll = async () => {
    try {
      await parentApi.markAllRead();
      setItems((prev) => prev.map((i) => ({ ...i, read: true })));
    } catch (e) { setErr(e.message); }
  };

  return (
    <div className="form-stack">
      <div className="page-header">
        <div>
          <h1 className="page-title">Notifications</h1>
          <p className="page-subtitle">Real-time ride start, approaching, arrival, pickup, and completion alerts.</p>
        </div>
        <button type="button" className="btn btn-secondary btn-sm" onClick={markAll}>Mark All Read</button>
      </div>
      {err && <div className="alert alert-error">{err}</div>}
      <article className="card">
        {items.length === 0 ? <p className="muted">No notifications yet.</p> : (
          <ul className="stop-list">
            {items.map((n) => (
              <li key={n.id} className="stop-item" style={!n.read ? { borderColor: 'var(--accent-primary)', background: '#fffbeb' } : undefined}>
                <div className="flex-row" style={{ alignItems: 'flex-start' }}>
                  {!n.read && <span className="unread-dot" aria-label="Unread" style={{ marginBlockStart: '0.4rem' }} />}
                  <div>
                    <strong>{n.title}</strong> <span className="badge badge-gray">{n.notificationType}</span>
                    <div>{n.message}</div>
                    <div className="muted">{new Date(n.createdAt).toLocaleString()}</div>
                  </div>
                </div>
                {!n.read && <button type="button" className="btn btn-secondary btn-sm" onClick={() => markRead(n.id)}>Mark Read</button>}
              </li>
            ))}
          </ul>
        )}
      </article>
    </div>
  );
}
