import { useState } from 'react';
import fastship from './samples/fastship.json';
import nile from './samples/nile.json';

async function api(path, token, body) {
  const res = await fetch('/api' + path, {
    method: body ? 'POST' : 'GET',
    headers: { 'Content-Type': 'application/json', ...(token && { Authorization: token }) },
    body: body && JSON.stringify(body),
  });
  if (!res.ok) throw new Error('Request failed: ' + res.status);
  const text = await res.text();
  return text ? JSON.parse(text) : null;
}

export default function TrackingPage() {
  const [email, setEmail] = useState('dispatch@ship.com');
  const [password, setPassword] = useState('dispatch123');
  const [token, setToken] = useState('');
  const [shipments, setShipments] = useState([]);
  const [notes, setNotes] = useState([]);
  const [message, setMessage] = useState('');

  async function load(t) {
    setShipments(await api('/tracking', t));
    setNotes(await api('/tracking/notifications', t));
  }
  const run = (task) => task().catch((e) => setMessage(e.message));

  const login = () => run(async () => {
    const { token: t } = await api('/auth/login', '', { email, password });
    setToken(t);
    setMessage('Logged in');
    await load(t);
  });
  const register = () => run(async () => {
    await api('/auth/register', '', { email, password, role: 'CUSTOMER' });
    setMessage('Registered, now log in');
  });
  const importEvents = (carrier, events) => run(async () => {
    setMessage((await api('/tracking/import/' + carrier, token, events)).join(' | '));
    await load(token);
  });

  return (
    <div className="container py-4">
      <h2>Tracking</h2>
      <div className="d-flex flex-wrap gap-2 mb-3">
        <input className="form-control w-auto" value={email} onChange={(e) => setEmail(e.target.value)} />
        <input className="form-control w-auto" type="password" value={password} onChange={(e) => setPassword(e.target.value)} />
        <button className="btn btn-primary" onClick={login}>Log in</button>
        <button className="btn btn-outline-secondary" onClick={register}>Register customer</button>
      </div>
      <div className="d-flex gap-2 mb-3">
        <button className="btn btn-dark" disabled={!token} onClick={() => importEvents('fastship', fastship)}>Import FastShip</button>
        <button className="btn btn-dark" disabled={!token} onClick={() => importEvents('nile', nile)}>Import Nile Express</button>
      </div>
      {message && <div className="alert alert-info">{message}</div>}
      {shipments.map((s) => (
        <div className="card mb-3" key={s.id}>
          <div className="card-header">
            {s.id} <span className={'badge ' + (s.status === 'EXCEPTION' ? 'bg-danger' : 'bg-success')}>{s.status}</span>
          </div>
          <ul className="list-group list-group-flush">
            {s.history.map((h, i) => (
              <li className="list-group-item" key={i}>
                <strong>{h.status}</strong>: {h.note}
                <div className="small text-muted">{new Date(h.time).toLocaleString()}</div>
              </li>
            ))}
          </ul>
        </div>
      ))}
      <h4>Notifications</h4>
      {notes.map((n, i) => (
        <div className={'alert ' + (n.exception ? 'alert-danger' : 'alert-secondary')} key={i}>{n.message}</div>
      ))}
    </div>
  );
}
