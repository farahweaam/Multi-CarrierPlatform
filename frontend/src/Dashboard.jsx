import { useEffect, useMemo, useState } from 'react'
import { api, ApiError, friendlyError } from './api'
import Logo from './Logo'

const NAV = [
  { path: '/overview', label: 'Overview', icon: '▦' },
  { path: '/shipments', label: 'Shipments', icon: '▤' },
  { path: '/new-shipment', label: 'New shipment', icon: '＋', need: 'createShipment' },
  { path: '/addresses', label: 'Address book', icon: '⌂' },
]

const TITLES = {
  '/overview': 'Overview',
  '/shipments': 'Shipments',
  '/new-shipment': 'New shipment',
  '/addresses': 'Address book',
}

export default function Dashboard({ session, path, onLogout }) {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [toast, setToast] = useState(null)
  const [pickupFor, setPickupFor] = useState(null)
  const token = session.token

  function notify(text, type = 'ok') {
    setToast({ text, type })
    setTimeout(() => setToast(null), 3500)
  }

  // returns true if it handled an expired session
  function handleError(e, context) {
    if (e instanceof ApiError && e.status === 401) {
      onLogout()
      return true
    }
    notify(friendlyError(e, context), 'error')
    return false
  }

  async function load() {
    setLoading(true)
    setLoadError('')
    try {
      const [actions, shipments, addresses] = await Promise.all([
        api('/api/shipments/actions', { token }),
        api('/api/shipments', { token }),
        api('/api/addresses', { token }),
      ])
      setData({ actions, shipments, addresses })
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) return onLogout()
      setLoadError(friendlyError(e))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [])

  async function refreshAddresses() {
    const addresses = await api('/api/addresses', { token })
    setData((d) => ({ ...d, addresses }))
  }

  async function addAddress(body) {
    try {
      await api('/api/addresses', { method: 'POST', body, token })
      await refreshAddresses()
      notify('Address saved')
      return true
    } catch (e) {
      handleError(e)
      return false
    }
  }

  async function deleteAddress(id) {
    try {
      await api('/api/addresses/' + id, { method: 'DELETE', token })
      await refreshAddresses()
      notify('Address deleted')
    } catch (e) {
      handleError(e)
    }
  }

  async function createShipment(body) {
    try {
      await api('/api/shipments', { method: 'POST', body, token })
      const shipments = await api('/api/shipments', { token })
      setData((d) => ({ ...d, shipments }))
      notify('Shipment created')
      return true
    } catch (e) {
      handleError(e)
      return false
    }
  }

  async function schedulePickup(id, body) {
    try {
      await api(`/api/shipments/${id}/pickup`, { method: 'POST', body, token })
      notify('Pickup scheduled')
      return true
    } catch (e) {
      handleError(e)
      return false
    }
  }

  const initials = session.email.slice(0, 2).toUpperCase()
  const nav = NAV.filter((n) => !n.need || data?.actions?.[n.need])

  return (
    <div className="app">
      <aside className="sidebar">
        <div className="brand">
          <Logo /> ShipHub
        </div>
        <nav>
          {nav.map((n) => (
            <a key={n.path} href={'#' + n.path} className={'nav-link' + (path === n.path ? ' active' : '')}>
              <span className="nav-icon">{n.icon}</span>
              <span className="nav-label">{n.label}</span>
            </a>
          ))}
        </nav>
        <button className="nav-link nav-logout" onClick={onLogout}>
          <span className="nav-icon">⏻</span>
          <span className="nav-label">Log out</span>
        </button>
      </aside>

      <div className="content">
        <header className="topbar">
          <h1>{TITLES[path] || 'Overview'}</h1>
          <div className="user">
            <span className="avatar">{initials}</span>
            <span className="user-email">{session.email}</span>
          </div>
        </header>

        <div className="page">
          {loading && <div className="state">Loading your data…</div>}
          {loadError && (
            <div className="state">
              <div className="alert alert-error">{loadError}</div>
              <button className="btn" onClick={load}>
                Try again
              </button>
            </div>
          )}
          {data && !loading && (
            <>
              {path === '/overview' && <Overview data={data} />}
              {path === '/shipments' && <Shipments data={data} onPickup={setPickupFor} />}
              {path === '/new-shipment' && (
                <NewShipment data={data} onCreate={createShipment} />
              )}
              {path === '/addresses' && (
                <Addresses data={data} onAdd={addAddress} onDelete={deleteAddress} />
              )}
            </>
          )}
        </div>
      </div>

      {pickupFor && (
        <PickupModal
          shipment={pickupFor}
          onClose={() => setPickupFor(null)}
          onSubmit={async (body) => {
            if (await schedulePickup(pickupFor.id, body)) setPickupFor(null)
          }}
        />
      )}
      {toast && <div className={'toast toast-' + toast.type}>{toast.text}</div>}
    </div>
  )
}

/* ---------- Overview ---------- */

function Overview({ data }) {
  const { actions, shipments, addresses } = data
  const senders = addresses.filter((a) => a.type === 'SENDER').length
  const recipients = addresses.length - senders
  const recent = shipments.slice(0, 5)

  return (
    <>
      <div className="stats">
        <Stat label="Shipments" value={shipments.length} hint="visible to you" />
        <Stat label="Saved addresses" value={addresses.length} hint={`${senders} sender · ${recipients} recipient`} />
        <Stat label="Create shipments" pill={actions.createShipment} />
        <Stat label="Schedule pickups" pill={actions.schedulePickup} />
      </div>

      <div className="card">
        <div className="card-head">
          <h2>Recent shipments</h2>
          <a href="#/shipments">View all</a>
        </div>
        {recent.length === 0 ? (
          <Empty title="No shipments yet" text="Shipments you can access will show up here." />
        ) : (
          <ShipmentTable rows={recent} />
        )}
      </div>
    </>
  )
}

function Stat({ label, value, hint, pill }) {
  return (
    <div className="stat">
      <span className="stat-label">{label}</span>
      {pill === undefined ? (
        <strong className="stat-value">{value}</strong>
      ) : (
        <span className={'pill ' + (pill ? 'pill-yes' : 'pill-no')}>{pill ? 'Allowed' : 'Not allowed'}</span>
      )}
      {hint && <span className="stat-hint">{hint}</span>}
    </div>
  )
}

/* ---------- Shipments ---------- */

function ShipmentTable({ rows, onPickup }) {
  const hasStatus = rows.some((s) => s.status)
  return (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            <th className="col-id">ID</th>
            <th>Merchant</th>
            <th>Customer</th>
            {hasStatus && <th className="col-status">Status</th>}
            {onPickup && <th className="col-action"></th>}
          </tr>
        </thead>
        <tbody>
          {rows.map((s) => (
            <tr key={s.id}>
              <td className="mono" title={s.id}>{s.id}</td>
              <td title={s.merchantEmail}>{s.merchantEmail}</td>
              <td title={s.customerEmail}>{s.customerEmail}</td>
              {hasStatus && (
                <td>
                  <span className="badge">{s.status || '—'}</span>
                </td>
              )}
              {onPickup && (
                <td className="right">
                  <button className="btn btn-small" onClick={() => onPickup(s)}>
                    Schedule pickup
                  </button>
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

function Shipments({ data, onPickup }) {
  const [query, setQuery] = useState('')
  const q = query.trim().toLowerCase()

  const rows = useMemo(
    () =>
      data.shipments.filter(
        (s) =>
          !q ||
          String(s.id).toLowerCase().includes(q) ||
          (s.merchantEmail || '').toLowerCase().includes(q) ||
          (s.customerEmail || '').toLowerCase().includes(q)
      ),
    [data.shipments, q]
  )

  return (
    <div className="card">
      <div className="card-head">
        <h2>
          All shipments <span className="count">{rows.length}</span>
        </h2>
        <input
          className="search"
          type="search"
          placeholder="Search by ID or email"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
      </div>
      {rows.length === 0 ? (
        <Empty
          title={data.shipments.length === 0 ? 'No shipments yet' : 'No matches'}
          text={data.shipments.length === 0 ? 'Shipments you can access will show up here.' : 'Try a different search.'}
        />
      ) : (
        <ShipmentTable rows={rows} onPickup={data.actions.schedulePickup ? onPickup : null} />
      )}
    </div>
  )
}

/* ---------- New shipment ---------- */

function NewShipment({ data, onCreate }) {
  const senders = data.addresses.filter((a) => a.type === 'SENDER')
  const recipients = data.addresses.filter((a) => a.type === 'RECIPIENT')
  const [form, setForm] = useState({
    customerEmail: '',
    senderAddressId: '',
    recipientAddressId: '',
    weightKg: '',
    service: 'STANDARD',
  })
  const [busy, setBusy] = useState(false)
  const set = (f) => (e) => setForm({ ...form, [f]: e.target.value })

  if (senders.length === 0 || recipients.length === 0) {
    return (
      <div className="card">
        <Empty
          title="Add your addresses first"
          text="You need at least one sender and one recipient address before creating a shipment."
          action={<a className="btn btn-primary" href="#/addresses">Go to address book</a>}
        />
      </div>
    )
  }

  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    const ok = await onCreate({ ...form, weightKg: Number(form.weightKg) })
    setBusy(false)
    if (ok) {
      setForm({ ...form, customerEmail: '', weightKg: '' })
      window.location.hash = '/shipments'
    }
  }

  return (
    <div className="card narrow">
      <form onSubmit={submit} className="form">
        <label>
          Customer email
          <input type="email" value={form.customerEmail} onChange={set('customerEmail')} placeholder="customer@example.com" required />
        </label>
        <div className="two-col">
          <label>
            Ship from
            <select value={form.senderAddressId} onChange={set('senderAddressId')} required>
              <option value="">Choose a sender</option>
              {senders.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.name} · {a.city}
                </option>
              ))}
            </select>
          </label>
          <label>
            Ship to
            <select value={form.recipientAddressId} onChange={set('recipientAddressId')} required>
              <option value="">Choose a recipient</option>
              {recipients.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.name} · {a.city}
                </option>
              ))}
            </select>
          </label>
        </div>
        <div className="two-col">
          <label>
            Weight (kg)
            <input type="number" min="0.1" step="0.1" value={form.weightKg} onChange={set('weightKg')} required />
          </label>
          <label>
            Service
            <select value={form.service} onChange={set('service')}>
              <option value="STANDARD">Standard</option>
              <option value="EXPRESS">Express</option>
              <option value="OVERNIGHT">Overnight</option>
            </select>
          </label>
        </div>
        <button className="btn btn-primary" disabled={busy}>
          {busy ? 'Creating…' : 'Create shipment'}
        </button>
      </form>
    </div>
  )
}

/* ---------- Address book ---------- */

function Addresses({ data, onAdd, onDelete }) {
  const [form, setForm] = useState({ type: 'SENDER', name: '', street: '', city: '' })
  const [filter, setFilter] = useState('ALL')
  const [busy, setBusy] = useState(false)
  const set = (f) => (e) => setForm({ ...form, [f]: e.target.value })

  const list = data.addresses.filter((a) => filter === 'ALL' || a.type === filter)

  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    const ok = await onAdd(form)
    setBusy(false)
    if (ok) setForm({ ...form, name: '', street: '', city: '' })
  }

  return (
    <div className="split">
      <div className="card">
        <div className="card-head">
          <h2>Add an address</h2>
        </div>
        <form onSubmit={submit} className="form">
          <div className="segmented">
            {['SENDER', 'RECIPIENT'].map((t) => (
              <button
                type="button"
                key={t}
                className={form.type === t ? 'active' : ''}
                onClick={() => setForm({ ...form, type: t })}
              >
                {t === 'SENDER' ? 'Sender' : 'Recipient'}
              </button>
            ))}
          </div>
          <label>
            Name
            <input value={form.name} onChange={set('name')} placeholder="Full name or company" required />
          </label>
          <label>
            Street
            <input value={form.street} onChange={set('street')} placeholder="Street and number" required />
          </label>
          <label>
            City
            <input value={form.city} onChange={set('city')} placeholder="City" required />
          </label>
          <button className="btn btn-primary" disabled={busy}>
            {busy ? 'Saving…' : 'Save address'}
          </button>
        </form>
      </div>

      <div className="card">
        <div className="card-head">
          <h2>
            Saved addresses <span className="count">{list.length}</span>
          </h2>
          <div className="segmented">
            {[['ALL', 'All'], ['SENDER', 'Senders'], ['RECIPIENT', 'Recipients']].map(([v, l]) => (
              <button key={v} className={filter === v ? 'active' : ''} onClick={() => setFilter(v)}>
                {l}
              </button>
            ))}
          </div>
        </div>
        {list.length === 0 ? (
          <Empty title="No addresses" text="Saved addresses will appear here." />
        ) : (
          <div className="addr-grid">
            {list.map((a) => (
              <AddressCard key={a.id} a={a} onDelete={onDelete} />
            ))}
          </div>
        )}
      </div>
    </div>
  )
}

function AddressCard({ a, onDelete }) {
  const [confirming, setConfirming] = useState(false)
  return (
    <div className="addr">
      <span className={'badge badge-' + a.type.toLowerCase()}>{a.type === 'SENDER' ? 'Sender' : 'Recipient'}</span>
      <strong>{a.name}</strong>
      <span className="muted">
        {a.street}, {a.city}
      </span>
      <div className="addr-actions">
        {confirming ? (
          <>
            <button className="btn btn-small btn-danger" onClick={() => onDelete(a.id)}>
              Confirm delete
            </button>
            <button className="btn btn-small" onClick={() => setConfirming(false)}>
              Cancel
            </button>
          </>
        ) : (
          <button className="btn btn-small" onClick={() => setConfirming(true)}>
            Delete
          </button>
        )}
      </div>
    </div>
  )
}

/* ---------- Pickup modal ---------- */

function PickupModal({ shipment, onClose, onSubmit }) {
  const [form, setForm] = useState({ date: '', window: 'MORNING' })
  const [busy, setBusy] = useState(false)
  const today = new Date().toISOString().slice(0, 10)

  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    await onSubmit(form)
    setBusy(false)
  }

  return (
    <div className="overlay" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <h2>Schedule pickup</h2>
        <p className="muted">
          Shipment <span className="mono">{shipment.id}</span>
        </p>
        <form onSubmit={submit} className="form">
          <label>
            Pickup date
            <input type="date" min={today} value={form.date} onChange={(e) => setForm({ ...form, date: e.target.value })} required />
          </label>
          <label>
            Time window
            <select value={form.window} onChange={(e) => setForm({ ...form, window: e.target.value })}>
              <option value="MORNING">Morning (8:00 – 12:00)</option>
              <option value="AFTERNOON">Afternoon (12:00 – 17:00)</option>
              <option value="EVENING">Evening (17:00 – 20:00)</option>
            </select>
          </label>
          <div className="modal-actions">
            <button type="button" className="btn" onClick={onClose}>
              Cancel
            </button>
            <button className="btn btn-primary" disabled={busy}>
              {busy ? 'Scheduling…' : 'Schedule'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}

function Empty({ title, text, action }) {
  return (
    <div className="empty">
      <div className="empty-icon">▤</div>
      <strong>{title}</strong>
      <p className="muted">{text}</p>
      {action}
    </div>
  )
}
