
import { useState } from 'react'
import { api, friendlyError } from './api'
import Logo from './Logo'

const DEMO = [
  { label: 'Admin', email: 'admin@ship.com', password: 'admin123' },
  { label: 'Dispatcher', email: 'dispatch@ship.com', password: 'dispatch123' },

  { label: 'Merchant', email: 'merchant@merchant.com', password: '123456' },

  { label: 'Customer 1', email: 'test2@test.com', password: '123456' },
  { label: 'Customer 2', email: 'test@test.com', password: '123456' },

  { label: 'Ahmed (Driver)', email: 'ahmed.driver@ship.com', password: 'driver123' },
  { label: 'Omar (Driver)', email: 'omar.driver@ship.com', password: 'driver123' },
  { label: 'Mohamed (Driver)', email: 'mohamed.driver@ship.com', password: 'driver123' },
]

export function AuthShell({ title, subtitle, children, footer }) {
  return (
    <div className="auth">
      <aside className="auth-hero">
        <div className="brand brand-light">
          <Logo /> ShipHub
        </div>

        <h2>One platform for every carrier.</h2>
        <p>
          Create shipments, manage your address book and schedule pickups,
          all in one place.
        </p>

        <ul className="hero-points">
          <li>Role-based access for merchants, customers and staff</li>
          <li>Reusable sender and recipient addresses</li>
          <li>Live view of every shipment you can see</li>
        </ul>
      </aside>

      <main className="auth-panel">
        <div className="auth-card">
          <h1>{title}</h1>
          <p className="muted">{subtitle}</p>
          {children}
          <p className="auth-footer">{footer}</p>
        </div>
      </main>
    </div>
  )
}

export default function Login({ onLogin, registered }) {
  const [form, setForm] = useState({ email: '', password: '' })
  const [show, setShow] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const set = (field) => (e) =>
    setForm({ ...form, [field]: e.target.value })

  async function submit(e) {
    e.preventDefault()
    setError('')
    setBusy(true)

    try {
      const result = await api('/api/auth/login', {
        method: 'POST',
        body: form,
      })

      onLogin({
        token: result.token,
        email: result.email,
        role: result.role
      })
    } catch (err) {
      setError(friendlyError(err, 'login'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <AuthShell
      title="Welcome back"
      subtitle="Sign in to your shipping account."
      footer={
        <>
          New here? <a href="#/register">Create an account</a>
        </>
      }
    >
      {registered && (
        <div className="alert alert-ok">
          Account created. You can sign in now.
        </div>
      )}

      {error && <div className="alert alert-error">{error}</div>}

      <form onSubmit={submit} className="form">
        <label>
          Email
          <input
            type="email"
            placeholder="you@company.com"
            value={form.email}
            onChange={set('email')}
            required
            autoFocus
          />
        </label>

        <label>
          Password
          <div className="input-wrap">
            <input
              type={show ? 'text' : 'password'}
              placeholder="Your password"
              value={form.password}
              onChange={set('password')}
              required
            />

            <button
              type="button"
              className="link-btn"
              onClick={() => setShow(!show)}
            >
              {show ? 'Hide' : 'Show'}
            </button>
          </div>
        </label>

        <button
          className="btn btn-primary btn-block"
          disabled={busy}
        >
          {busy ? 'Signing in…' : 'Sign in'}
        </button>
      </form>

      <div className="demo">
        <span className="muted">Demo accounts — click to autofill</span>

        <div className="demo-row">
          {DEMO.map((d) => (
            <button
              key={d.email}
              type="button"
              className="chip"
              onClick={() => {
                setForm({ email: d.email, password: d.password })
                setError('')
              }}
            >
              {d.label}
            </button>
          ))}
        </div>
      </div>
    </AuthShell>
  )
}
