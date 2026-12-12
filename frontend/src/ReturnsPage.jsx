import { useState } from 'react';

async function api(path, token, body) {
  const res = await fetch('/api' + path, {
    method: body ? 'POST' : 'GET',
    headers: { 'Content-Type': 'application/json', ...(token && { Authorization: token }) },
    body: body && JSON.stringify(body),
  });
  if (!res.ok) throw new Error('Request failed: ' + res.status);
  return res.json();
}

export default function ReturnsPage() {
  const [form, setForm] = useState({ email: '', password: '', shipmentId: 'S1', type: 'DAMAGED', value: 500 });
  const [token, setToken] = useState('');
  const [message, setMessage] = useState('');
  const [report, setReport] = useState(null);

  const field = (name, type = 'text') => (
    <input className="form-control w-auto" type={type} placeholder={name} value={form[name]}
      onChange={(e) => setForm({ ...form, [name]: e.target.value })} />
  );
  const run = (task) => task().catch((e) => setMessage(e.message));
  const login = () => run(async () => {
    setToken((await api('/auth/login', '', form)).token);
    setReport(null);
    setMessage('Logged in as ' + form.email);
  });
  const send = (path) => run(async () => setMessage((await api('/aftersales/' + path, token, form)).message));

  return (
    <div className="container py-4">
      <h2>Returns, Claims and Reports</h2>
      <div className="d-flex flex-wrap gap-2 mb-3">
        {field('email')}{field('password', 'password')}
        <button className="btn btn-primary" onClick={login}>Log in</button>
      </div>
      <div className="d-flex flex-wrap gap-2 mb-3">
        {field('shipmentId')}
        <button className="btn btn-warning" disabled={!token} onClick={() => send('return')}>Start return</button>
        <select className="form-select w-auto" value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
          <option>DAMAGED</option><option>LOST</option><option>LATE</option>
        </select>
        {field('value', 'number')}
        <button className="btn btn-danger" disabled={!token} onClick={() => send('claim')}>File claim</button>
      </div>
      <button className="btn btn-dark mb-3" disabled={!token}
        onClick={() => run(async () => setReport(await api('/aftersales/report', token)))}>Show report (staff)</button>
      {message && <div className="alert alert-info">{message}</div>}
      {report && (
        <table className="table table-bordered w-auto">
          <tbody>{Object.entries(report).map(([k, v]) => <tr key={k}><th>{k}</th><td>{v}</td></tr>)}</tbody>
        </table>
      )}
    </div>
  );
}
