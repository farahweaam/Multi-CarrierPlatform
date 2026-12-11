import { useState } from 'react'
import { api, friendlyError } from './api'
import { go } from './router'
import { AuthShell } from './Login'

const ROLES = [
  { value: 'MERCHANT', title: 'Merchant', text: 'Ship goods to your customers.' },
  { value: 'CUSTOMER', title: 'Customer', text: 'Track parcels sent to you.' },
]

export default function Register() {
  const [form, setForm] = useState({ email: '', password: '', confirm: '', role: 'MERCHANT' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value })

  async function submit(e) {
    e.preventDefault()
    setError('')
    if (form.password.length < 6) return setError('Password must be at least 6 characters.')
    if (form.password !== form.confirm) return setError('Passwords do not match.')

    setBusy(true)
    try {
      await api('/api/auth/register', {
        method: 'POST',
        body: { email: form.email, password: form.password, role: form.role },
      })
      go('/login?registered=1')
    } catch (err) {
      setError(friendlyError(err, 'register'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <AuthShell
      title="Create your account"
      subtitle="It only takes a minute."
      footer={
        <>
          Already have an account? <a href="#/login">Sign in</a>
        </>
      }
    >
      {error && <div className="alert alert-error">{error}</div>}

      <form onSubmit={submit} className="form">
        <div className="field-label">I am a</div>
        <div className="role-grid">
          {ROLES.map((r) => (
            <button
              type="button"
              key={r.value}
              className={'role-card' + (form.role === r.value ? ' active' : '')}
              onClick={() => setForm({ ...form, role: r.value })}
            >
              <strong>{r.title}</strong>
              <span>{r.text}</span>
            </button>
          ))}
        </div>

        <label>
          Email
          <input type="email" placeholder="you@company.com" value={form.email} onChange={set('email')} required />
        </label>
        <label>
          Password
          <input type="password" placeholder="At least 6 characters" value={form.password} onChange={set('password')} required />
        </label>
        <label>
          Confirm password
          <input type="password" placeholder="Repeat your password" value={form.confirm} onChange={set('confirm')} required />
        </label>

        <button className="btn btn-primary btn-block" disabled={busy}>
          {busy ? 'Creating account…' : 'Create account'}
        </button>
      </form>
    </AuthShell>
  )
}
