import { useEffect, useMemo, useState } from "react";
import { api, ApiError, friendlyError, calculateQuote } from "./api";
import Logo from "./Logo";
import CustomerQuotes from "./CustomerQuotes";
import ReturnsPage from "./ReturnsPage";
import TrackingPage from "./TrackingPage";

/*const NAV = [
  { path: "/overview", label: "Overview", icon: "▦" },
  { path: "/shipments", label: "Shipments", icon: "▤" },
  {
    path: "/new-shipment",
    label: "New shipment",
    icon: "＋",
    need: "createShipment",
  },
  { path: "/addresses", label: "Address book", icon: "⌂" },
  {
    path: "/customer-quotes",
    label: "Carrier Catalogue",
    icon: "▤"
  }
];*/

const NAV = [
  {
    path: "/overview",
    label: "Overview",
    icon: "▦",
    roles: ["ADMIN", "DISPATCHER", "MERCHANT", "CUSTOMER"],
  },
  {
    path: "/shipments",
    label: "Shipments",
    icon: "📦",
    roles: ["ADMIN", "DISPATCHER", "MERCHANT", "CUSTOMER"],
  },
  {
    path: "/new-shipment",
    label: "New shipment",
    icon: "＋",
    roles: ["ADMIN", "MERCHANT"],
  },
  {
    path: "/addresses",
    label: "Address book",
    icon: "⌂",
    roles: ["ADMIN", "MERCHANT", "CUSTOMER"],
  },
  {
    path: "/customer-quotes",
    label: "Carrier Catalogue",
    icon: "⇄",
    roles: ["ADMIN", "MERCHANT"],
  },
  {
    path: "/tracking",
    label: "Track Shipment",
    icon: "⌕",
    roles: ["ADMIN", "DISPATCHER", "MERCHANT", "CUSTOMER"],
  },
  {
    path: "/returns",
    label: "Returns and Claims",
    icon: "↩",
    roles: ["ADMIN", "DISPATCHER", "MERCHANT", "CUSTOMER"],
  },
];

const TITLES = {
  "/overview": "Overview",
  "/shipments": "Shipments",
  "/new-shipment": "New shipment",
  "/addresses": "Address book",
  "/customer-quotes": "Carrier Catalogue",
  "/returns": "Returns and Claims",
  "/tracking": "Shipment Tracking",
};

export default function Dashboard({ session, path, onLogout }) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");
  const [toast, setToast] = useState(null);
  const [pickupFor, setPickupFor] = useState(null);
  const [consolidatedPickupFor, setConsolidatedPickupFor] = useState(null);
  const [labelFor, setLabelFor] = useState(null);
  const [reservations, setReservations] = useState({});
  const [rescheduleFor, setRescheduleFor] = useState(null);
  const [confirmAction, setConfirmAction] = useState(null);
  const [pickupHistory, setPickupHistory] = useState(null);
  const [cloneDraft, setCloneDraft] = useState(null);

  const token = session.token;

  function notify(text, type = "ok") {
    setToast({ text, type });
    setTimeout(() => setToast(null), 1000);
  }

  // returns true if it handled an expired session
  function handleError(e, context) {
    if (e instanceof ApiError && e.status === 401) {
      onLogout();
      return true;
    }
    notify(friendlyError(e, context), "error");
    return false;
  }

  async function load() {
    setLoading(true);
    setLoadError("");

    try {
      // Drivers must only load their own assigned pickups.
      if (session.role === "DRIVER") {
        const driverPickups = await api("/api/pickups/my", { token });

        setData({ driverPickups });
        return;
      }

      const [actions, shipments] = await Promise.all([
        api("/api/shipments/actions", { token }),
        api("/api/shipments", { token }),
      ]);

      const isDispatcher = actions.schedulePickup && !actions.createShipment;

      const addresses = isDispatcher
        ? []
        : await api("/api/addresses", { token });

      const recipientAddresses = actions.createShipment
        ? await api("/api/addresses/recipients", { token })
        : [];

      const consolidations =
        actions.createShipment || actions.schedulePickup
          ? await api("/api/shipments/consolidations", { token })
          : [];

      const reservations = await api("/api/shipments/couriers", { token });

      const pickups = actions.schedulePickup
        ? await api("/api/pickups", { token })
        : [];

      setReservations(reservations);

      setData({
        actions,
        shipments,
        addresses,
        recipientAddresses,
        consolidations,
        pickups,
      });
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) {
        return onLogout();
      }

      setLoadError(friendlyError(e));
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function refreshAddresses() {
    const addresses = await api("/api/addresses", { token });
    const recipientAddresses = data?.actions?.createShipment
      ? await api("/api/addresses/recipients", { token })
      : [];
    setData((d) => ({ ...d, addresses, recipientAddresses }));
  }

  async function addAddress(body) {
    try {
      await api("/api/addresses", { method: "POST", body, token });
      await refreshAddresses();
      notify("Address saved");
      return true;
    } catch (e) {
      handleError(e);
      return false;
    }
  }

  async function deleteAddress(id) {
    try {
      await api("/api/addresses/" + id, { method: "DELETE", token });
      await refreshAddresses();
      notify("Address deleted");
    } catch (e) {
      handleError(e);
    }
  }

  async function createShipment(body) {
    try {
      await api("/api/shipments", { method: "POST", body, token });
      const shipments = await api("/api/shipments", { token });
      setData((d) => ({ ...d, shipments }));
      notify("Shipment created");
      return { success: true };
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) {
        handleError(e);
        return { success: false, message: "Your session has expired." };
      }

      return {
        success: false,
        message: friendlyError(e),
      };
    }
  }

  async function cloneShipment(id) {
    try {
      const draft = await api(`/api/shipments/${id}/clone`, {
        method: "POST",
        token,
      });
      setCloneDraft(draft);
      window.location.hash = "/new-shipment";
      notify("Details copied. Enter the price and choose a carrier.");
      return true;
    } catch (e) {
      handleError(e);
      return false;
    }
  }

  async function consolidateShipments(shipmentIds) {
    try {
      await api("/api/shipments/consolidate", {
        method: "POST",
        body: { shipmentIds },
        token,
      });

      const consolidations = await api("/api/shipments/consolidations", {
        token,
      });

      setData((d) => ({ ...d, consolidations }));

      notify("Shipments consolidated successfully");
      return true;
    } catch (e) {
      console.error("CONSOLIDATION ERROR:", e);
      notify(e.message || friendlyError(e), "error");
      return false;
    }
  }

  async function schedulePickup(id, body) {
    try {
      const pickup = await api(`/api/pickups/${id}`, {
        method: "POST",
        body,
        token,
      });
      console.log("Pickup request has token:", Boolean(token));
      const pickups = await api("/api/pickups", { token });

      setData((d) => ({ ...d, pickups }));

      notify(`Pickup scheduled! Assigned driver: ${pickup.driverName}`);

      return true;
    } catch (e) {
      handleError(e);
      return false;
    }
  }

  async function scheduleConsolidatedPickup(id, body) {
    try {
      const pickup = await api(`/api/pickups/consolidations/${id}`, {
        method: "POST",
        body,
        token,
      });

      const pickups = await api("/api/pickups", { token });

      setData((d) => ({ ...d, pickups }));

      notify(
        `Consolidated pickup scheduled! Assigned driver: ${pickup.driverName}`,
      );

      return { success: true };
    } catch (e) {
      return {
        success: false,
        message: friendlyError(e),
      };
    }
  }

  async function refreshPickupData() {
    const [pickups, shipments] = await Promise.all([
      api("/api/pickups", { token }),
      api("/api/shipments", { token }),
    ]);

    setData((d) => ({ ...d, pickups, shipments }));
  }

  async function reschedulePickup(id, body) {
    try {
      await api(`/api/pickups/${id}`, {
        method: "PUT",
        body,
        token,
      });

      await refreshPickupData();
      setRescheduleFor(null);
      notify("Pickup rescheduled successfully");
      return true;
    } catch (e) {
      handleError(e);
      return false;
    }
  }

  async function cancelPickup(id) {
    try {
      await api(`/api/pickups/${id}/cancel`, {
        method: "POST",
        token,
      });
      await refreshPickupData();
      notify("Pickup cancelled successfully");
      setConfirmAction(null);
    } catch (e) {
      handleError(e);
    }
  }

  async function confirmPickup(id) {
    try {
      await api(`/api/pickups/${id}/confirm`, {
        method: "POST",
        token,
      });

      await refreshPickupData();
      notify("Pickup confirmed successfully");
      setConfirmAction(null);
    } catch (e) {
      handleError(e);
    }
  }

 async function loadPickupHistory(shipmentId) {
   try {
     const history = await api(
       `/api/pickups/shipment/${shipmentId}/history`,
       { token }
     );

     setPickupHistory({
       shipmentId,
       entries: history
     });
   } catch (e) {
     handleError(e, "Could not load pickup history");
   }
 }

  async function completePickup(id) {
    try {
      await api(`/api/pickups/${id}/complete`, {
        method: "POST",
        token,
      });
      await refreshPickupData();
      notify("Pickup completed successfully");
      setConfirmAction(null);
    } catch (e) {
      handleError(e);
    }
  }

  async function completeDriverPickup(id) {
    try {
      await api(`/api/pickups/${id}/driver-complete`, {
        method: "POST",
        token,
      });

      const driverPickups = await api("/api/pickups/my", { token });

      setData({ driverPickups });

      notify("Pickup completed successfully");
    } catch (e) {
      handleError(e);
    }
  }

  async function generateShipmentLabel(id) {
    try {
      const label = await api(`/api/shipments/${id}/label`, {
        method: "POST",
        token,
      });
      setLabelFor(label);
      return true;
    } catch (e) {
      handleError(e, "Could not generate shipment label");
      return false;
    }
  }

  async function reserveCourier(id, courierName) {
    try {
      const reservation = await api(`/api/shipments/${id}/courier`, {
        method: "POST",
        body: { courierName },
        token,
      });
      setReservations((current) => ({ ...current, [id]: reservation }));
      notify(`${reservation.courierName} reserved successfully`);
      return true;
    } catch (e) {
      handleError(e, "Could not reserve courier");
      return false;
    }
  }

  const initials = session.email.slice(0, 2).toUpperCase();

  const isDriver = session.role === "DRIVER";
  const isDispatcher = session.role === "DISPATCHER";
  const isCustomer = session.role === "CUSTOMER";
  const isMerchant = session.role === "MERCHANT";

  /*const nav = isDriver
    ? []
    : NAV.filter((n) => {
        if (n.need && !data?.actions?.[n.need]) return false;
        if (n.path === "/addresses" && isDispatcher) return false;
        return true;
      });*/

  const nav = NAV.filter((n) => {
    // Check whether the user's role is allowed
    if (!n.roles.includes(session.role)) return false;

    return true;
  });

  return (
    <div className="app">
      <aside className="sidebar">
        <div className="brand">
          <Logo /> ShipHub
        </div>
        <nav>
          {nav.map((n) => (
            <a
              key={n.path}
              href={"#" + n.path}
              className={"nav-link" + (path === n.path ? " active" : "")}
            >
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
          <h1>{TITLES[path] || "Overview"}</h1>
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
              {isDriver ? (
                <DriverDashboard
                  pickups={data.driverPickups || []}
                  onComplete={completeDriverPickup}
                />
              ) : (
                <>
                  {path === "/overview" && <Overview data={data} />}
                  {path === "/shipments" && (
                    <Shipments
                      data={data}
                      onPickup={setPickupFor}
                      onClone={cloneShipment}
                      onConsolidate={consolidateShipments}
                      onGenerateLabel={generateShipmentLabel}
                      onReserveCourier={reserveCourier}
                      reservations={reservations}
                      onReschedule={setRescheduleFor}
                      onCancelPickup={cancelPickup}
                      onCompletePickup={completePickup}
                      onConfirmPickup={(type, id) =>
                        setConfirmAction({ type, id })
                      }
                      onLoadPickupHistory={loadPickupHistory}
                      onScheduleConsolidatedPickup={setConsolidatedPickupFor}
                    />
                  )}
                  {path === "/new-shipment" && (
                    <NewShipment
                      data={data}
                      onCreate={createShipment}
                      token={token}
                      draft={cloneDraft}
                      onDraftUsed={() => setCloneDraft(null)}
                    />
                  )}
                  {path === "/addresses" && (
                    <Addresses
                      session={session}
                      data={data}
                      onAdd={addAddress}
                      onDelete={deleteAddress}
                      isCustomer={isCustomer}
                    />
                  )}
                  {path === "/customer-quotes" && isMerchant && (
                    <CustomerQuotes />
                  )}
                  {path === "/returns" && <ReturnsPage session={session} />}
                  {path === "/tracking" && <TrackingPage session={session} />}
                </>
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
            if (await schedulePickup(pickupFor.id, body)) setPickupFor(null);
          }}
        />
      )}
      {consolidatedPickupFor && (
        <PickupModal
          shipment={{ id: consolidatedPickupFor.id }}
          onClose={() => setConsolidatedPickupFor(null)}
          onSubmit={async (body) => {
            const result = await scheduleConsolidatedPickup(
              consolidatedPickupFor.id,
              body,
            );

            if (result.success) {
              setConsolidatedPickupFor(null);
            }

            return result;
          }}
        />
      )}
      {rescheduleFor && (
        <ReschedulePickupModal
          pickup={rescheduleFor}
          onClose={() => setRescheduleFor(null)}
          onSubmit={reschedulePickup}
        />
      )}
      {labelFor && (
        <ShipmentLabelModal
          label={labelFor}
          onClose={() => setLabelFor(null)}
        />
      )}

      {confirmAction && (
        <div className="overlay" onClick={() => setConfirmAction(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <h2>
              {confirmAction.type === "cancel"
                ? "Cancel Pickup?"
                : "Complete Pickup?"}
            </h2>

            <p className="muted">
              {confirmAction.type === "confirm"
                ? "Are you sure you want to confirm this pickup? The assigned driver will proceed with the scheduled collection."
                : confirmAction.type === "cancel"
                  ? "Are you sure you want to cancel this pickup? The assigned driver will become available again."
                  : "Are you sure this pickup has been completed? This will update the shipment status."}
            </p>

            <div className="modal-actions">
              <button className="btn" onClick={() => setConfirmAction(null)}>
                Go Back
              </button>

              <button
                className={
                  confirmAction.type === "cancel"
                    ? "btn btn-danger"
                    : "btn btn-primary"
                }
                onClick={() => {
                  if (confirmAction.type === "confirm") {
                    confirmPickup(confirmAction.id);
                  } else if (confirmAction.type === "cancel") {
                    cancelPickup(confirmAction.id);
                  } else if (confirmAction.type === "complete") {
                    completePickup(confirmAction.id);
                  }
                }}
              >
                {confirmAction.type === "confirm"
                  ? "Yes, Confirm Pickup"
                  : confirmAction.type === "cancel"
                    ? "Yes, Cancel Pickup"
                    : "Yes, Complete Pickup"}
              </button>
            </div>
          </div>
        </div>
      )}
      {pickupHistory && (
        <div className="overlay" onClick={() => setPickupHistory(null)}>
          <div
            className="modal pickup-history-modal"
            onClick={(e) => e.stopPropagation()}
          >
            <h2>Pickup Audit History</h2>

            {pickupHistory.entries.length === 0 ? (
              <p className="muted">No history recorded yet.</p>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Operation</th>
                      <th>Performed by</th>
                      <th>Date and time</th>
                      <th>Details</th>
                    </tr>
                  </thead>
                  <tbody>
                    {pickupHistory.entries.map((entry) => (
                      <tr key={entry.id}>
                        <td>{entry.operation}</td>
                        <td>{entry.performedBy}</td>
                        <td>{new Date(entry.timestamp).toLocaleString()}</td>
                        <td>{entry.details}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            <div className="modal-actions">
              <button
                className="btn btn-primary"
                onClick={() => setPickupHistory(null)}
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {toast && (
        <div
          style={{
            position: "fixed",
            bottom: "25px",
            right: "25px",
            zIndex: 999999,
            backgroundColor: toast.type === "error" ? "#dc2626" : "#16a34a",
            color: "white",
            padding: "20px",
            border: "3px solid black",
          }}
        >
          {toast.text}
        </div>
      )}
    </div>
  );
}

function DriverDashboard({ pickups, onComplete }) {
  const [completing, setCompleting] = useState(null);

  const activePickups = pickups.filter(
    (p) => p.status === "SCHEDULED" || p.status === "CONFIRMED",
  );

  async function handleComplete(id) {
    setCompleting(id);
    try {
      await onComplete(id);
    } finally {
      setCompleting(null);
    }
  }

  return (
    <div className="driver-dashboard">
      <div className="card">
        <div className="card-head">
          <h2>My Driver Dashboard</h2>
          <span className="badge">{activePickups.length} Active Pickups</span>
        </div>
        <p className="muted">View and manage the pickups assigned to you.</p>
      </div>

      <div className="card">
        <div className="card-head">
          <h2>My Assigned Pickups</h2>
          <span className="count">{pickups.length}</span>
        </div>

        {pickups.length === 0 ? (
          <Empty
            title="No pickups assigned"
            text="Your assigned pickups will appear here."
          />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Shipment(s)</th>
                  <th>Pickup Date</th>
                  <th>Time Window</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {pickups.map((pickup) => {
                  const shipmentIds = pickup.shipmentIds?.length
                    ? pickup.shipmentIds
                    : [pickup.shipmentId];

                  return (
                    <tr key={pickup.id}>
                      <td>
                        {pickup.consolidationId
                          ? `Consolidated pickup (${shipmentIds.length} shipments)`
                          : shipmentIds[0]}
                      </td>
                      <td>{pickup.date}</td>
                      <td>{pickup.window}</td>
                      <td>
                        <span className="badge">{pickup.status}</span>
                      </td>
                      <td>
                        {pickup.status === "CONFIRMED" ? (
                          <button
                            className="btn btn-small btn-primary"
                            disabled={completing === pickup.id}
                            onClick={() => handleComplete(pickup.id)}
                          >
                            {completing === pickup.id
                              ? "Completing..."
                              : "Complete Pickup"}
                          </button>
                        ) : pickup.status === "SCHEDULED" ? (
                          <span className="muted">Awaiting confirmation</span>
                        ) : (
                          <span className="muted">No actions available</span>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

function Overview({ data }) {
  const { actions, shipments, addresses } = data;
  const senders = addresses.filter((a) => a.type === "SENDER").length;
  const recipients = addresses.length - senders;
  const recent = shipments.slice(0, 5);

  return (
    <>
      <div className="stats">
        <Stat
          label="Shipments"
          value={shipments.length}
          hint="visible to you"
        />
        <Stat
          label="Saved addresses"
          value={addresses.length}
          hint={`${senders} sender · ${recipients} recipient`}
        />
        <Stat label="Create shipments" pill={actions.createShipment} />
        <Stat label="Schedule pickups" pill={actions.schedulePickup} />
      </div>

      <div className="card">
        <div className="card-head">
          <h2>Recent shipments</h2>
          <a href="#/shipments">View all</a>
        </div>
        {recent.length === 0 ? (
          <Empty
            title="No shipments yet"
            text="Shipments you can access will show up here."
          />
        ) : (
          <ShipmentTable rows={recent} />
        )}
      </div>
    </>
  );
}

function Stat({ label, value, hint, pill }) {
  return (
    <div className="stat">
      <span className="stat-label">{label}</span>
      {pill === undefined ? (
        <strong className="stat-value">{value}</strong>
      ) : (
        <span className={"pill " + (pill ? "pill-yes" : "pill-no")}>
          {pill ? "Allowed" : "Not allowed"}
        </span>
      )}
      {hint && <span className="stat-hint">{hint}</span>}
    </div>
  );
}

/* ---------- Shipments ---------- */

function ShipmentTable({ rows, onClone, selectedIds, onToggleSelect }) {
  const hasStatus = rows.some((s) => s.status);

  return (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            {onToggleSelect && <th>Select</th>}
            <th className="col-id">ID</th>
            <th>Merchant</th>
            <th>Customer</th>
            {hasStatus && <th className="col-status">Status</th>}
            {onClone && <th className="col-action">Actions</th>}
          </tr>
        </thead>

        <tbody>
          {rows.map((s) => (
            <tr key={s.id}>
              {onToggleSelect && (
                <td>
                  <input
                    type="checkbox"
                    checked={selectedIds.includes(s.id)}
                    onChange={() => onToggleSelect(s.id)}
                  />
                </td>
              )}
              <td className="mono" title={`Internal ID: ${s.id}`}>
                {s.reference || s.id}
              </td>
              <td title={s.merchantEmail}>{s.merchantEmail}</td>
              <td title={s.customerEmail}>{s.customerEmail}</td>

              {hasStatus && (
                <td>
                  <span className="badge">{s.status || "—"}</span>
                </td>
              )}

              {onClone && (
                <td className="right">
                  <button
                    className="btn btn-small"
                    onClick={() => onClone(s.id)}
                  >
                    Clone
                  </button>
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function Shipments({
  data,
  onPickup,
  onClone,
  onConsolidate,
  onGenerateLabel,
  onReserveCourier,
  reservations,
  onReschedule,
  onCancelPickup,
  onCompletePickup,
  onConfirmPickup,
  onLoadPickupHistory,
  onScheduleConsolidatedPickup,
}) {
  const [query, setQuery] = useState("");
  const [selectedIds, setSelectedIds] = useState([]);
  const [serviceShipmentId, setServiceShipmentId] = useState(
    data.shipments[0]?.id || "",
  );
  const [selectedCourier, setSelectedCourier] = useState("Fast Ship");
  const q = query.trim().toLowerCase();

  const rows = useMemo(
    () =>
      data.shipments.filter(
        (s) =>
          !q ||
          String(s.id).toLowerCase().includes(q) ||
          String(s.reference || "")
            .toLowerCase()
            .includes(q) ||
          (s.merchantEmail || "").toLowerCase().includes(q) ||
          (s.customerEmail || "").toLowerCase().includes(q),
      ),
    [data.shipments, q],
  );
  function toggleSelection(id) {
    setSelectedIds((current) =>
      current.includes(id)
        ? current.filter((selectedId) => selectedId !== id)
        : [...current, id],
    );
  }
  async function handleConsolidate() {
    if (selectedIds.length < 2) return;

    const success = await onConsolidate(selectedIds);

    if (success) {
      setSelectedIds([]);
    }
  }

  const activeServiceShipment =
    rows.find((s) => s.id === serviceShipmentId) || rows[0];

  return (
    <div className="card shipments-page-card">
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
      {data.actions.createShipment && (
        <div className="consolidation-actions">
          <span>{selectedIds.length} shipment(s) selected</span>

          <button
            className="btn btn-primary"
            onClick={handleConsolidate}
            disabled={selectedIds.length < 2}
          >
            Consolidate selected
          </button>
        </div>
      )}
      {rows.length === 0 ? (
        <Empty
          title={
            data.shipments.length === 0 ? "No shipments yet" : "No matches"
          }
          text={
            data.shipments.length === 0
              ? "Shipments you can access will show up here."
              : "Try a different search."
          }
        />
      ) : (
        <ShipmentTable
          rows={rows}
          onClone={data.actions.createShipment ? onClone : null}
          selectedIds={selectedIds}
          onToggleSelect={data.actions.createShipment ? toggleSelection : null}
        />
      )}
      {rows.length > 0 && (onPickup || onGenerateLabel || onReserveCourier) && (
        <section className="shipment-tools card">
          <div className="card-head">
            <h3>Shipment services</h3>
            <select
              aria-label="Choose shipment for services"
              value={activeServiceShipment.id}
              onChange={(e) => setServiceShipmentId(e.target.value)}
            >
              {rows.map((shipment) => (
                <option key={shipment.id} value={shipment.id}>
                  {shipment.reference || shipment.id}
                </option>
              ))}
            </select>
          </div>
          <div className="pickup-row-actions">
            {data.actions.schedulePickup && onPickup && (
              <button
                className="btn btn-small btn-primary"
                onClick={() => onPickup(activeServiceShipment)}
              >
                Schedule pickup
              </button>
            )}
            {onGenerateLabel && (
              <button
                className="btn btn-small btn-primary"
                onClick={() => onGenerateLabel(activeServiceShipment.id)}
              >
                Generate label
              </button>
            )}
            <div className="selected-carrier">
              <span className="muted">Selected carrier:</span>
              <strong>
                {activeServiceShipment.carrierName || "Not assigned"}
              </strong>
            </div>
          </div>
        </section>
      )}

      {data.actions.schedulePickup && (
        <section className="consolidations-section">
          <h3>Scheduled Pickups</h3>

          {!data.pickups || data.pickups.length === 0 ? (
            <p className="muted">No pickups scheduled yet.</p>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Shipment(s)</th>
                    <th>Driver</th>
                    <th>Date</th>
                    <th>Time window</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>

                <tbody>
                  {data.pickups.map((pickup) => {
                    const pickupShipmentIds =
                      pickup.shipmentIds?.length > 0
                        ? pickup.shipmentIds
                        : [pickup.shipmentId];

                    const pickupShipments = pickupShipmentIds.map((id) =>
                      data.shipments.find((s) => s.id === id),
                    );

                    const isGroupPickup =
                      Boolean(pickup.consolidationId) ||
                      pickupShipmentIds.length > 1;

                    const pickupLabel = isGroupPickup
                      ? `Consolidated pickup (${pickupShipmentIds.length} shipments)`
                      : pickupShipments[0]?.reference || pickup.shipmentId;

                    return (
                      <tr key={pickup.id}>
                        <td>
                          {isGroupPickup && (
                            <span className="badge">Consolidated pickup</span>
                          )}

                          <strong>{pickupLabel}</strong>

                          {isGroupPickup && (
                            <ul className="pickup-shipment-list">
                              {pickupShipmentIds.map((id, index) => (
                                <li key={id} className="mono">
                                  {pickupShipments[index]?.reference || id}
                                </li>
                              ))}
                            </ul>
                          )}
                        </td>
                        <td>{pickup.driverName}</td>
                        <td>{pickup.date}</td>
                        <td>{pickup.window}</td>
                        <td>
                          <span className="badge">{pickup.status}</span>
                        </td>

                        <td>
                          <div className="shipment-tools-actions">
                            {pickup.status === "SCHEDULED" && (
                              <>
                                <button
                                  className="btn btn-small btn-primary"
                                  onClick={() =>
                                    onConfirmPickup("confirm", pickup.id)
                                  }
                                >
                                  Confirm
                                </button>

                                <button
                                  className="btn btn-small"
                                  onClick={() => onReschedule(pickup)}
                                >
                                  Reschedule
                                </button>

                                <button
                                  className="btn btn-small btn-danger"
                                  onClick={() =>
                                    onConfirmPickup("cancel", pickup.id)
                                  }
                                >
                                  Cancel
                                </button>
                              </>
                            )}

                            {pickup.status === "CONFIRMED" && (
                              <>
                                <button
                                  className="btn btn-small"
                                  onClick={() => onReschedule(pickup)}
                                >
                                  Reschedule
                                </button>

                                <button
                                  className="btn btn-small btn-danger"
                                  onClick={() =>
                                    onConfirmPickup("cancel", pickup.id)
                                  }
                                >
                                  Cancel
                                </button>

                                <button
                                  className="btn btn-small btn-primary"
                                  onClick={() =>
                                    onConfirmPickup("complete", pickup.id)
                                  }
                                >
                                  Complete
                                </button>
                              </>
                            )}

                            {(pickup.status === "CANCELLED" ||
                              pickup.status === "COMPLETED") && (
                              <span className="muted">
                                No actions available
                              </span>
                            )}

                            <button
                              className="btn btn-small"
                             onClick={() => onLoadPickupHistory(pickup.shipmentId)}
                            >
                              History
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}

      {(data.actions.createShipment || data.actions.schedulePickup) && (
        <div className="consolidations-section">
          <h3>Consolidated Shipments</h3>

          {!data.consolidations || data.consolidations.length === 0 ? (
            <p className="muted">No consolidated shipments yet.</p>
          ) : (
            data.consolidations.map((group) => (
              <div className="consolidation-item" key={group.id}>
                <strong>Consolidation ID: </strong>
                <span className="mono">{group.id}</span>

                <p>
                  <strong>Merchant:</strong> {group.merchantEmail}
                </p>

                <p>
                  <strong>Included shipments:</strong>{" "}
                  {group.shipmentIds.length}
                </p>
                <p>
                  <strong>Parcel count:</strong> {group.parcelCount}
                </p>

                <p>
                  <strong>Combined weight:</strong> {group.totalWeightKg} kg
                </p>

                {data.actions.schedulePickup && (
                  <button
                    className="btn btn-primary"
                    onClick={() => onScheduleConsolidatedPickup(group)}
                  >
                    Schedule group pickup
                  </button>
                )}

                <ul>
                  {group.shipmentIds.map((id) => {
                    const shipment = data.shipments.find((s) => s.id === id);

                    return (
                      <li
                        key={id}
                        className="mono"
                        title={`Internal ID: ${id}`}
                      >
                        {shipment?.reference || id}
                      </li>
                    );
                  })}
                </ul>

                <small className="muted">
                  Created: {new Date(group.createdAt).toLocaleString()}
                </small>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
}

/* ---------- New shipment ---------- */
function QuoteCard({ carrier, quote, isSelected, onSelect }) {
  return (
    <div className={`quote-card ${isSelected ? "selected" : ""}`}>
      <div className="quote-card-header">
        <h3>{carrier}</h3>
        {isSelected && <span className="selected-tag">Selected</span>}
      </div>

      <div className="quote-details">
        <div>
          <span>Base price</span>
          <strong>{quote.basePrice}</strong>
        </div>
        <div>
          <span>Insurance</span>
          <strong>{quote.insurancePrice}</strong>
        </div>
        <div>
          <span>Fragile handling</span>
          <strong>{quote.fragilePrice}</strong>
        </div>
        <div>
          <span>Fast shipping</span>
          <strong>{quote.fastShippingPrice}</strong>
        </div>
        <div>
          <span>Cash on delivery</span>
          <strong>{quote.codPrice}</strong>
        </div>
      </div>

      <div className="quote-total">
        <span>Total price</span>
        <strong>{quote.totalPrice}</strong>
      </div>

      <button
        type="button"
        className={`quote-select-btn ${isSelected ? "active" : ""}`}
        onClick={onSelect}
      >
        {isSelected ? "Carrier selected" : "Choose this carrier"}
      </button>
    </div>
  );
}

const EMPTY_FORM = {
  customerEmail: "",
  senderAddressId: "",
  recipientAddressId: "",
  weightKg: "",
  service: "STANDARD",
  contents: "",
  lengthCm: "",
  widthCm: "",
  heightCm: "",
  price: "",
  insured: false,
  fragile: false,
  cashOnDelivery: false,
};

function NewShipment({ data, onCreate, token, draft, onDraftUsed }) {
  const senders = (data.addresses || []).filter((a) => a.type === "SENDER");

  const [form, setForm] = useState(() =>
    draft
      ? {
          ...EMPTY_FORM,
          customerEmail: draft.customerEmail,
          senderAddressId: draft.senderAddressId,
          recipientAddressId: draft.recipientAddressId,
          weightKg: String(draft.weightKg),
          service: draft.service,
          contents: (draft.contents || []).join(", "),
          lengthCm: String(draft.dimensions?.lengthCm ?? ""),
          widthCm: String(draft.dimensions?.widthCm ?? ""),
          heightCm: String(draft.dimensions?.heightCm ?? ""),
          price: "", // the merchant enters this
        }
      : EMPTY_FORM,
  );
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [quotes, setQuotes] = useState(null);
  const [selectedCarrier, setSelectedCarrier] = useState("");

  // customer lookup
  const [customerAddresses, setCustomerAddresses] = useState(null); // null = not searched yet
  const [searchedEmail, setSearchedEmail] = useState("");
  const [lookupBusy, setLookupBusy] = useState(false);
  const [lookupError, setLookupError] = useState("");

  useEffect(() => {
    if (!draft) return;
    const email = draft.customerEmail.trim().toLowerCase();
    setLookupBusy(true);
    api("/api/customers/addresses?email=" + encodeURIComponent(email), {
      token,
    })
      .then((list) => {
        setCustomerAddresses(list);
        setSearchedEmail(email);
      })
      .catch((err) =>
        setLookupError(err.message || "Could not look up this customer."),
      )
      .finally(() => {
        setLookupBusy(false);
        onDraftUsed && onDraftUsed(); // use the draft only once
      });
  }, []);

  function resetQuotes() {
    setQuotes(null);
    setSelectedCarrier("");
  }

  const set = (field) => (e) => {
    const value =
      e.target.type === "checkbox" ? e.target.checked : e.target.value;
    setForm((prev) => ({ ...prev, [field]: value }));
    resetQuotes();
  };

  // typing a new email invalidates the previous search and chosen address
  function onEmailChange(e) {
    setForm((prev) => ({
      ...prev,
      customerEmail: e.target.value,
      recipientAddressId: "",
    }));
    setCustomerAddresses(null);
    setSearchedEmail("");
    setLookupError("");
    resetQuotes();
  }

  async function findAddresses() {
    const email = form.customerEmail.trim().toLowerCase();
    if (!email) {
      setLookupError("Enter the customer's email first.");
      return;
    }

    setLookupBusy(true);
    setLookupError("");
    setCustomerAddresses(null);
    setForm((prev) => ({ ...prev, recipientAddressId: "" }));
    resetQuotes();

    try {
      const list = await api(
        "/api/customers/addresses?email=" + encodeURIComponent(email),
        { token },
      );
      setCustomerAddresses(list);
      setSearchedEmail(email);
    } catch (err) {
      setLookupError(err.message || "Could not look up this customer.");
    } finally {
      setLookupBusy(false);
    }
  }

  if (senders.length === 0) {
    return (
      <div className="card">
        <Empty
          title="Add a sender address first"
          text="You need at least one sender address before creating a shipment."
          action={
            <a className="btn btn-primary" href="#/addresses">
              Go to address book
            </a>
          }
        />
      </div>
    );
  }

  function buildShipmentData() {
    return {
      customerEmail: searchedEmail,
      senderAddressId: form.senderAddressId,
      recipientAddressId: form.recipientAddressId,
      weightKg: Number(form.weightKg),
      service: form.service,
      fastDelivery: form.service !== "STANDARD",
      contents: form.contents
        .split(",")
        .map((item) => item.trim())
        .filter(Boolean),
      dimensions: {
        lengthCm: Number(form.lengthCm),
        widthCm: Number(form.widthCm),
        heightCm: Number(form.heightCm),
      },
      price: Number(form.price),
      insured: form.insured,
      fragile: form.fragile,
      cashOnDelivery: form.cashOnDelivery,
    };
  }

  async function compareQuotes(e) {
    e.preventDefault();

    if (!form.recipientAddressId) {
      setError("Search for a customer and choose a delivery address.");
      return;
    }

    setBusy(true);
    setError("");
    resetQuotes();

    try {
      const shipmentData = buildShipmentData();
      const [fastShipQuote, nileExpressQuote] = await Promise.all([
        calculateQuote(shipmentData, "FastShip", token),
        calculateQuote(shipmentData, "NileExpress", token),
      ]);
      setQuotes({ FastShip: fastShipQuote, NileExpress: nileExpressQuote });
    } catch (err) {
      setError(err.message || "Could not calculate quotes.");
    } finally {
      setBusy(false);
    }
  }

  async function createSelectedShipment() {
    if (!selectedCarrier || !quotes) {
      setError("Please select a carrier first.");
      return;
    }

    setBusy(true);
    setError("");

    try {
      const result = await onCreate({
        ...buildShipmentData(),
        carrierName: selectedCarrier,
        shippingPrice: quotes[selectedCarrier].totalPrice,
      });

      if (result.success) {
        setForm(EMPTY_FORM);
        setCustomerAddresses(null);
        setSearchedEmail("");
        resetQuotes();
        window.location.hash = "/shipments";
      } else {
        setError(result.message || "Could not create shipment.");
      }
    } catch (err) {
      setError(err.message || "Could not create shipment.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="card narrow">
      <form onSubmit={compareQuotes} className="form">
        <h2>New shipment</h2>

        {/* 1. Customer search */}
        <label>
          Customer email
          <div style={{ display: "flex", gap: "8px" }}>
            <input
              type="email"
              value={form.customerEmail}
              onChange={onEmailChange}
              onKeyDown={(e) => {
                if (e.key === "Enter") {
                  e.preventDefault();
                  findAddresses();
                }
              }}
              placeholder="customer@example.com"
              required
              style={{ flex: 1 }}
            />
            <button
              type="button"
              className="btn"
              onClick={findAddresses}
              disabled={lookupBusy}
            >
              {lookupBusy ? "Searching…" : "Find addresses"}
            </button>
          </div>
        </label>

        {lookupError && (
          <div className="form-error" role="alert">
            {lookupError}
          </div>
        )}

        {/* 2. Choose the customer's address */}
        {customerAddresses && customerAddresses.length === 0 && (
          <p className="muted">
            No saved addresses for <strong>{searchedEmail}</strong>. The
            customer needs to add a recipient address first.
          </p>
        )}

        {customerAddresses && customerAddresses.length > 0 && (
          <fieldset className="address-picker">
            <legend>Deliver to ({searchedEmail})</legend>
            {customerAddresses.map((a) => (
              <label key={a.id} className="address-option">
                <input
                  type="radio"
                  name="recipientAddress"
                  value={a.id}
                  checked={form.recipientAddressId === a.id}
                  onChange={set("recipientAddressId")}
                />
                <span>
                  <strong>
                    {a.street}, {a.city}
                  </strong>
                  <br />
                  <span className="muted">{a.name}</span>
                </span>
              </label>
            ))}
          </fieldset>
        )}

        <label>
          Ship from
          <select
            value={form.senderAddressId}
            onChange={set("senderAddressId")}
            required
          >
            <option value="">Choose a sender address</option>
            {senders.map((a) => (
              <option key={a.id} value={a.id}>
                {a.street}, {a.city} ({a.name})
              </option>
            ))}
          </select>
        </label>

        <div className="two-col">
          <label>
            Weight (kg)
            <input
              type="number"
              min="0.1"
              step="any"
              value={form.weightKg}
              onChange={set("weightKg")}
              required
            />
          </label>

          <label>
            Shipping service
            <select value={form.service} onChange={set("service")}>
              <option value="STANDARD">Standard</option>
              <option value="EXPRESS">Express</option>
              <option value="OVERNIGHT">Overnight</option>
            </select>
          </label>
        </div>

        <label>
          Parcel contents
          <input
            value={form.contents}
            onChange={set("contents")}
            placeholder="Books, Notebook, Clothes"
            required
          />
        </label>

        <label>
          Item price / declared value
          <input
            type="number"
            min="0"
            step="0.01"
            value={form.price}
            onChange={set("price")}
            required
          />
        </label>

        <div className="three-col">
          <label>
            Length (cm)
            <input
              type="number"
              min="0.1"
              step="any"
              value={form.lengthCm}
              onChange={set("lengthCm")}
              required
            />
          </label>
          <label>
            Width (cm)
            <input
              type="number"
              min="0.1"
              step="any"
              value={form.widthCm}
              onChange={set("widthCm")}
              required
            />
          </label>
          <label>
            Height (cm)
            <input
              type="number"
              min="0.1"
              step="any"
              value={form.heightCm}
              onChange={set("heightCm")}
              required
            />
          </label>
        </div>

        <div className="optional-services">
          <label>Optional services</label>
          <label>
            <input
              type="checkbox"
              checked={form.insured}
              onChange={set("insured")}
            />
            Insurance
          </label>
          <label>
            <input
              type="checkbox"
              checked={form.fragile}
              onChange={set("fragile")}
            />
            Fragile handling
          </label>
          <label>
            <input
              type="checkbox"
              checked={form.cashOnDelivery}
              onChange={set("cashOnDelivery")}
            />
            Cash on delivery
          </label>
        </div>

        <button type="submit" className="btn btn-primary" disabled={busy}>
          {busy ? "Calculating..." : "Compare quotes"}
        </button>

        {error && (
          <div className="form-error" role="alert">
            {error}
          </div>
        )}
      </form>

      {quotes && (
        <div className="quotes-section">
          <h2>Available quotes</h2>
          <p className="quotes-subtitle">
            Compare shipping costs and choose your preferred carrier.
          </p>

          <div className="quote-grid">
            {["FastShip", "NileExpress"].map((carrier) => (
              <QuoteCard
                key={carrier}
                carrier={carrier}
                quote={quotes[carrier]}
                isSelected={selectedCarrier === carrier}
                onSelect={() => setSelectedCarrier(carrier)}
              />
            ))}
          </div>

          <button
            type="button"
            className="btn btn-primary create-shipment-btn"
            disabled={!selectedCarrier || busy}
            onClick={createSelectedShipment}
          >
            {busy ? "Creating..." : "Create shipment"}
          </button>

          {!selectedCarrier && (
            <p className="select-hint">Select a carrier to continue.</p>
          )}
        </div>
      )}
    </div>
  );
}
/* ---------- Address book ---------- */

function Addresses({ session, data, onAdd, onDelete, isCustomer }) {
  const EMPTY = {
    type: isCustomer ? "RECIPIENT" : "SENDER",
    ownerEmail: "",
    name: "",
    street: "",
    city: "",
  };
  const [form, setForm] = useState(EMPTY);
  const [filter, setFilter] = useState(isCustomer ? "RECIPIENT" : "ALL");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const set = (f) => (e) => setForm({ ...form, [f]: e.target.value });

  // Only merchants/admins adding a recipient enter someone else's email
  const ownerIsEditable = !isCustomer && form.type === "RECIPIENT";
  const ownerEmail = ownerIsEditable ? form.ownerEmail : session.email;

  const shipmentRecipientIds = useMemo(
    () =>
      new Set(
        (data.shipments || [])
          .filter((s) => s.merchantEmail === session.email)
          .map((s) => s.recipientAddressId)
          .filter(Boolean),
      ),
    [data.shipments, session.email],
  );

 const allAddresses = useMemo(() => {
   const map = new Map();

   [...(data.addresses || []), ...(data.recipientAddresses || [])].forEach(
     (a) => map.set(a.id, a)
   );

   return [...map.values()];
 }, [data.addresses, data.recipientAddresses]);

 const isMine = (a) =>
   a.ownerEmail === session.email || a.createdBy === session.email;

 const isAdmin = session.role === "ADMIN";

 const list = allAddresses.filter((a) => {
   if (isAdmin) {
     return filter === "ALL" || a.type === filter;
   }

   if (isCustomer) {
     return (
       a.type === "RECIPIENT" &&
       a.ownerEmail === session.email
     );
   }

   const visible = isMine(a) || shipmentRecipientIds.has(a.id);

   return visible && (filter === "ALL" || a.type === filter);
 });
  async function submit(e) {
    e.preventDefault();
    setError("");

    // `required` lets whitespace-only values through, so check trimmed values
    const body = {
      type: form.type,
      ownerEmail: ownerEmail.trim().toLowerCase(),
      name: form.name.trim(),
      street: form.street.trim(),
      city: form.city.trim(),
    };

    if (!body.ownerEmail || !body.name || !body.street || !body.city) {
      setError("All fields are required.");
      return;
    }

    setBusy(true);
    const ok = await onAdd(body);
    setBusy(false);
    if (ok) setForm({ ...form, name: "", street: "", city: "" });
  }

  return (
    <div className="split">
      <div className="card">
        <div className="card-head">
          <h2>Add an address</h2>
        </div>
        <form onSubmit={submit} className="form">
          {!isCustomer && (
            <div className="segmented">
              {["SENDER", "RECIPIENT"].map((t) => (
                <button
                  type="button"
                  key={t}
                  className={form.type === t ? "active" : ""}
                  onClick={() => setForm({ ...form, type: t })}
                >
                  {t === "SENDER" ? "Sender" : "Recipient"}
                </button>
              ))}
            </div>
          )}

          <label>
            {ownerIsEditable ? "Customer email" : "Owner email"}
            <input
              type="email"
              value={ownerIsEditable ? form.ownerEmail : session.email}
              onChange={set("ownerEmail")}
              placeholder="customer@example.com"
              readOnly={!ownerIsEditable}
              required
            />
          </label>

          <label>
            Name
            <input
              value={form.name}
              onChange={set("name")}
              placeholder="Full name or company"
              required
            />
          </label>
          <label>
            Street
            <input
              value={form.street}
              onChange={set("street")}
              placeholder="Street and number"
              required
            />
          </label>
          <label>
            City
            <input
              value={form.city}
              onChange={set("city")}
              placeholder="City"
              required
            />
          </label>

          {error && (
            <div className="form-error" role="alert">
              {error}
            </div>
          )}

          <button className="btn btn-primary" disabled={busy}>
            {busy ? "Saving…" : "Save address"}
          </button>
        </form>
      </div>

      <div className="card">
        <div className="card-head">
          <h2>
            Saved addresses <span className="count">{list.length}</span>
          </h2>
          {!isCustomer && (
            <div className="segmented">
              {[
                ["ALL", "All"],
                ["SENDER", "Senders"],
                ["RECIPIENT", "Recipients"],
              ].map(([v, l]) => (
                <button
                  type="button"
                  key={v}
                  className={filter === v ? "active" : ""}
                  onClick={() => setFilter(v)}
                >
                  {l}
                </button>
              ))}
            </div>
          )}
        </div>
        {list.length === 0 ? (
          <Empty
            title="No addresses"
            text="Saved addresses will appear here."
          />
        ) : (
          <div className="addr-grid">
            {list.map((a) => (
              <AddressCard
                key={a.id}
                a={a}
                onDelete={onDelete}
                canDelete={isMine(a)}
              />
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

function AddressCard({ a, onDelete, canDelete }) {
  const [confirming, setConfirming] = useState(false);
  return (
    <div className="addr">
      <span className={"badge badge-" + a.type.toLowerCase()}>
        {a.type === "SENDER" ? "Sender" : "Recipient"}
      </span>
      <strong>{a.name}</strong>
      <span className="muted">
        {a.street}, {a.city}
      </span>
      <span className="muted">{a.ownerEmail}</span>
      {canDelete && (
        <div className="addr-actions">
          {confirming ? (
            <>
              <button
                className="btn btn-small btn-danger"
                onClick={() => onDelete(a.id)}
              >
                Confirm delete
              </button>
              <button
                className="btn btn-small"
                onClick={() => setConfirming(false)}
              >
                Cancel
              </button>
            </>
          ) : (
            <button
              className="btn btn-danger btn-small"
              onClick={() => setConfirming(true)}
            >
              Delete
            </button>
          )}
        </div>
      )}
    </div>
  );
}
/* ---------- Pickup modal ---------- */

function PickupModal({ shipment, onClose, onSubmit }) {
  const [form, setForm] = useState({
    date: "",
    window: "MORNING",
  });

  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const today = new Date().toISOString().slice(0, 10);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError("");

    try {
      const result = await onSubmit(form);

      if (result === false) {
        setError("Could not schedule pickup. Please try again.");
      } else if (result?.success === false) {
        setError(result.message || "Could not schedule pickup.");
      }
    } catch (e) {
      setError(e.message || "Could not schedule pickup.");
    } finally {
      setBusy(false);
    }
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
            <input
              type="date"
              min={today}
              value={form.date}
              onChange={(e) => setForm({ ...form, date: e.target.value })}
              required
            />
          </label>

          <label>
            Time window
            <select
              value={form.window}
              onChange={(e) => setForm({ ...form, window: e.target.value })}
            >
              <option value="MORNING">Morning (8:00 – 12:00)</option>
              <option value="AFTERNOON">Afternoon (12:00 – 17:00)</option>
              <option value="EVENING">Evening (17:00 – 20:00)</option>
            </select>
          </label>

          {error && (
            <div className="form-error" role="alert">
              {error}
            </div>
          )}

          <div className="modal-actions">
            <button type="button" className="btn" onClick={onClose}>
              Cancel
            </button>

            <button className="btn btn-primary" disabled={busy}>
              {busy ? "Scheduling…" : "Schedule"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

function ShipmentLabelModal({ label, onClose }) {
  return (
    <div className="overlay" onClick={onClose}>
      <div
        className="modal shipment-label"
        onClick={(e) => e.stopPropagation()}
      >
        <h2>Shipment label</h2>
        <p>
          <strong>Label number:</strong>{" "}
          <span className="mono">{label.labelNumber}</span>
        </p>
        <p>
          <strong>Shipment:</strong> {label.shipmentReference}
        </p>
        <p>
          <strong>From:</strong> {label.sender}
        </p>
        <p>
          <strong>To:</strong> {label.recipient}
        </p>
        <p>
          <strong>Weight:</strong> {label.weightKg} kg
        </p>
        <p>
          <strong>Service:</strong> {label.service}
        </p>
        <p>
          <strong>Contents:</strong> {(label.contents || []).join(", ")}
        </p>
        {label.dimensions && (
          <p>
            <strong>Dimensions:</strong> {label.dimensions.lengthCm} ×{" "}
            {label.dimensions.widthCm} × {label.dimensions.heightCm} cm
          </p>
        )}
        <div className="modal-actions">
          <button type="button" className="btn" onClick={onClose}>
            Close
          </button>
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => window.print()}
          >
            Print label
          </button>
        </div>
      </div>
    </div>
  );
}

function Empty({ title, text, action }) {
  return (
    <div className="empty">
      <div className="empty-icon">▤</div>
      <strong>{title}</strong>
      <p className="muted">{text}</p>
      {action}
    </div>
  );
}

function ReschedulePickupModal({ pickup, onClose, onSubmit }) {
  const [form, setForm] = useState({
    date: pickup.date,
    window: pickup.window,
  });

  const [busy, setBusy] = useState(false);
  const today = new Date().toISOString().slice(0, 10);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    await onSubmit(pickup.id, form);
    setBusy(false);
  }

  return (
    <div className="overlay" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <h2>Reschedule pickup</h2>

        <p className="muted">Assigned driver: {pickup.driverName}</p>

        <form onSubmit={submit} className="form">
          <label>
            New pickup date
            <input
              type="date"
              min={today}
              value={form.date}
              onChange={(e) => setForm({ ...form, date: e.target.value })}
              required
            />
          </label>

          <label>
            New time window
            <select
              value={form.window}
              onChange={(e) => setForm({ ...form, window: e.target.value })}
            >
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
              {busy ? "Saving…" : "Save changes"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
