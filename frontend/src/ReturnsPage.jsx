
import { useState } from 'react'
import { api, friendlyError } from './api'

export default function ReturnsPage({ session }) {
  const [shipmentId, setShipmentId] = useState('')
  const [type, setType] = useState('DAMAGED')
  const [value, setValue] = useState(500)
  const [message, setMessage] = useState('')
  const [report, setReport] = useState(null)
  const [busy, setBusy] = useState(false)

  const token = session.token
  const isStaff = ['ADMIN', 'DISPATCHER'].includes(session.role)

  async function run(task) {
    setBusy(true)
    setMessage('')
    try {
      await task()
    } catch (e) {
      setMessage(friendlyError(e))
    } finally {
      setBusy(false)
    }
  }

  function send(path) {
    if (!shipmentId.trim()) {
      setMessage('Enter a shipment ID first.')
      return
    }

    run(async () => {
      const result = await api(`/api/aftersales/${path}`, {
        method: 'POST',
        token,
        body: {
          shipmentId: shipmentId.trim(),
          type,
          value: Number(value),
        },
      })

      setMessage(result.message)
    })
  }

  function loadReport() {
    run(async () => {
      const result = await api('/api/aftersales/report', { token })
      setReport(result)
      setMessage('Report loaded successfully.')
    })
  }

  return (
    <div className="container py-4">
      <h2>Returns, Claims and Reports</h2>

      <p className="text-muted">
        Logged in as {session.email} ({session.role})
      </p>

      <div className="d-flex flex-wrap gap-2 mb-3">
        <input
          className="form-control w-auto"
          placeholder="Shipment ID"
          value={shipmentId}
          onChange={(e) => setShipmentId(e.target.value)}
        />

        <button
          className="btn btn-warning"
          disabled={busy}
          onClick={() => send('return')}
        >
          Start return
        </button>
      </div>

      <div className="d-flex flex-wrap gap-2 mb-3">
        <select
          className="form-select w-auto"
          value={type}
          onChange={(e) => setType(e.target.value)}
        >
          <option value="DAMAGED">DAMAGED</option>
          <option value="LOST">LOST</option>
          <option value="LATE">LATE</option>
        </select>

        <input
          className="form-control w-auto"
          type="number"
          min="0"
          value={value}
          onChange={(e) => setValue(e.target.value)}
        />

        <button
          className="btn btn-danger"
          disabled={busy}
          onClick={() => send('claim')}
        >
          File claim
        </button>
      </div>

      {isStaff && (
        <button
          className="btn btn-dark mb-3"
          disabled={busy}
          onClick={loadReport}
        >
          Show report
        </button>
      )}

      {message && (
        <div className="alert alert-info">{message}</div>
      )}

      {report && (
        <table className="table table-bordered w-auto">
          <tbody>
            {Object.entries(report).map(([key, val]) => (
              <tr key={key}>
                <th>{key}</th>
                <td>{String(val)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  )
}
