
import { useEffect, useState } from 'react'
import { api, friendlyError } from './api'
import fastship from './samples/fastship.json'
import nile from './samples/nile.json'

export default function TrackingPage({ session }) {
  const [shipments, setShipments] = useState([])
  const [notes, setNotes] = useState([])
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)

  const token = session.token
  const canImport = ['ADMIN', 'DISPATCHER'].includes(session.role)

  async function load() {
    const [shipmentData, notificationData] = await Promise.all([
      api('/api/tracking', { token }),
      api('/api/tracking/notifications', { token }),
    ])

    setShipments(shipmentData)
    setNotes(notificationData)
  }

  useEffect(() => {
    load().catch((e) => setMessage(friendlyError(e)))
  }, [token])

  async function importEvents(carrier, events) {
    setBusy(true)
    setMessage('')

    try {
      const result = await api(`/api/tracking/import/${carrier}`, {
        method: 'POST',
        token,
        body: events,
      })

      setMessage(result.join(' | '))
      await load()
    } catch (e) {
      setMessage(friendlyError(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="container py-4">
      <h2>Shipment Tracking</h2>

      <p className="text-muted">
        Logged in as {session.email} ({session.role})
      </p>

      {canImport && (
        <div className="d-flex gap-2 mb-3">
          <button
            className="btn btn-dark"
            disabled={busy}
            onClick={() => importEvents('fastship', fastship)}
          >
            Import FastShip
          </button>

          <button
            className="btn btn-dark"
            disabled={busy}
            onClick={() => importEvents('nile', nile)}
          >
            Import Nile Express
          </button>
        </div>
      )}

      {message && (
        <div className="alert alert-info">{message}</div>
      )}

      <h4>Shipments</h4>

      {shipments.length === 0 ? (
        <p className="text-muted">No shipments available.</p>
      ) : (
        shipments.map((shipment) => (
          <div className="card mb-3" key={shipment.id}>
            <div className="card-header">
              {shipment.reference || shipment.id}

              <span className={
                'badge ms-2 ' +
                (shipment.status === 'EXCEPTION'
                  ? 'bg-danger'
                  : 'bg-success')
              }>
                {shipment.status}
              </span>
            </div>

            <ul className="list-group list-group-flush">
              {shipment.history.map((event, index) => (
                <li className="list-group-item" key={index}>
                  <strong>{event.status}</strong>: {event.note}

                  <div className="small text-muted">
                    {new Date(event.time).toLocaleString()}
                  </div>
                </li>
              ))}
            </ul>
          </div>
        ))
      )}

      <h4>Notifications</h4>

      {notes.length === 0 ? (
        <p className="text-muted">No notifications available.</p>
      ) : (
        notes.map((note, index) => (
          <div
            className={
              'alert ' +
              (note.exception ? 'alert-danger' : 'alert-secondary')
            }
            key={index}
          >
            {note.message}
          </div>
        ))
      )}
    </div>
  )
}
