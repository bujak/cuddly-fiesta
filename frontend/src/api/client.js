const BASE_URL = '/api'

/**
 * Cienka warstwa nad fetch. Backend zwraca błędy w formacie ProblemDetail,
 * więc wyciągamy z nich pole `detail` jako komunikat dla użytkownika.
 */
async function request(path, options = {}) {
  const response = await fetch(`${BASE_URL}${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  })

  if (!response.ok) {
    throw new Error(await readErrorMessage(response))
  }

  if (response.status === 204) {
    return null
  }
  return response.json()
}

async function readErrorMessage(response) {
  try {
    const body = await response.json()
    if (body?.detail) return body.detail
    if (body?.message) return body.message
  } catch {
    // odpowiedź bez treści JSON - zostajemy przy komunikacie ogólnym
  }
  return `Błąd ${response.status} (${response.statusText || 'nieznany'})`
}

export const fetchComplaints = () => request('/complaints')

export const fetchOrders = () => request('/orders')

export const createComplaint = (payload) =>
  request('/complaints', { method: 'POST', body: JSON.stringify(payload) })

export const decideComplaint = (id, payload) =>
  request(`/complaints/${id}/decision`, { method: 'POST', body: JSON.stringify(payload) })
