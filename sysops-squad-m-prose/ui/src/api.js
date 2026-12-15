// Thin fetch wrapper for the REST API on the same origin.
// Errors carry the "detail" of the RFC 9457 problem the backend returns.

async function request(method, url, body) {
  const response = await fetch(url, {
    method,
    headers: body === undefined ? {} : { 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  if (response.status === 204) return null
  const text = await response.text()
  const data = text ? JSON.parse(text) : null
  if (!response.ok) {
    const message = (data && (data.detail || data.title)) || `${response.status} ${response.statusText}`
    throw new Error(message)
  }
  return data
}

export const api = {
  customers: {
    list: () => request('GET', '/api/customers'),
    register: (customer) => request('POST', '/api/customers', customer),
    update: (id, customer) => request('PUT', `/api/customers/${encodeURIComponent(id)}`, customer),
  },
  tickets: {
    list: () => request('GET', '/api/tickets'),
    create: (ticket) => request('POST', '/api/tickets', ticket),
    assign: (id) => request('POST', `/api/tickets/${id}/assign`),
    complete: (id) => request('POST', `/api/tickets/${id}/complete`),
  },
  experts: {
    list: () => request('GET', '/api/experts'),
    updateStatus: (id, status) => request('PUT', `/api/experts/${id}/status`, { status }),
  },
}
