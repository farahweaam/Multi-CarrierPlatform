const SESSION_KEY = 'shipping_session'

export const getSession = () => {
  try {
    return JSON.parse(sessionStorage.getItem(SESSION_KEY)) || null
  } catch {
    return null
  }
}
export const saveSession = (s) => sessionStorage.setItem(SESSION_KEY, JSON.stringify(s))
export const clearSession = () => sessionStorage.removeItem(SESSION_KEY)



export class ApiError extends Error {
  constructor(status, message = '') {
    super(message || 'Something went wrong.')
    this.name = 'ApiError'
    this.status = status
  }
}

export async function api(url, { method = 'GET', body, token } = {}) {
  const headers = { 'Content-Type': 'application/json' }
  if (token) {
    headers['X-Token'] = token
    headers['Authorization'] = token
  }

  let res

  try {
    res = await fetch(url, {
      method,
      headers,
      body: body ? JSON.stringify(body) : undefined
    })
  } catch {
    throw new ApiError(0, "Can't reach the server. Is the backend running?")
  }

  // Read the response before checking whether it succeeded.
  const text = await res.text()
  let data = null

  try {
    data = text ? JSON.parse(text) : null
  } catch {
    data = null
  }

  if (!res.ok) {
    throw new ApiError(
      res.status,
      data?.message || data?.detail || data?.error || ''
    )
  }

  return data
}

export function friendlyError(e, context) {
  const status = e instanceof ApiError ? e.status : -1

  // Prefer the actual validation message returned by Spring Boot.
  if (
    e instanceof ApiError &&
    e.message &&
    e.message !== 'Something went wrong.'
  ) {
    return e.message
  }

  switch (status) {
    case 0:
      return "Can't reach the server. Is the backend running?"
    case 400:
      return 'Please check the information you entered.'
    case 401:
      return context === 'login'
        ? 'Incorrect email or password.'
        : 'Your session has expired. Please sign in again.'
    case 403:
      return "You don't have permission to perform this action."
    case 404:
      return 'The requested information could not be found.'
    case 405:
      return "This action isn't available yet."
    case 409:
      return 'This operation conflicts with existing data.'
    default:
      return 'Something went wrong. Please try again.'
  }
}


const BACKEND_URL = 'http://localhost:8080'

export async function calculateQuote(shipmentData, courierName, token) {
  return api(`${BACKEND_URL}/api/quotes/calculate`, {
    method: 'POST',
    token,
    body: {
  ...shipmentData,
  courierName: courierName
}
  })
}
