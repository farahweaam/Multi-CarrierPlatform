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
  constructor(status) {
    super('Error ' + status)
    this.status = status
  }
}

export async function api(url, { method = 'GET', body, token } = {}) {
  const headers = { 'Content-Type': 'application/json' }
  if (token) headers['X-Token'] = token

  let res
  try {
  console.log('API:', url, '| Has X-Token:', Boolean(headers['X-Token']))
    res = await fetch(url, { method, headers, body: body && JSON.stringify(body) })
  } catch {
    throw new ApiError(0)
  }
  if (!res.ok) throw new ApiError(res.status)
  const text = await res.text()
  return text ? JSON.parse(text) : null
}

// turns an error into a message a user can understand
export function friendlyError(e, context) {
  const status = e instanceof ApiError ? e.status : -1
  switch (status) {
    case 0:
      return "Can't reach the server. Is the backend running?"
    case 400:
      return 'Please check the details you entered.'
    case 401:
      return context === 'login'
        ? 'Incorrect email or password.'
        : 'Your session has expired. Please sign in again.'
    case 403:
      return "You don't have permission to do that."
    case 404:
    case 405:
      return "This feature isn't available on the server yet."
    case 409:
      return 'That email is already registered.'
    default:
      return 'Something went wrong. Please try again.'
  }
}
