// Thin client for the Sysops Squad M REST API (same origin).

async function request(method, path, body) {
  const response = await fetch(path, {
    method,
    headers: body === undefined ? {} : { 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  const data = text ? JSON.parse(text) : null;
  if (!response.ok) {
    const message =
      (data && (data.detail || data.message)) || `${response.status} ${response.statusText}`;
    const error = new Error(message);
    error.status = response.status;
    error.data = data;
    throw error;
  }
  return data;
}

export const api = {
  // Customers
  listCustomers: () => request('GET', '/api/customers'),
  registerCustomer: (customer) => request('POST', '/api/customers', customer),
  updateCustomer: (id, profile) => request('PUT', `/api/customers/${encodeURIComponent(id)}`, profile),

  // Tickets
  listTickets: () => request('GET', '/api/tickets'),
  createTicket: (ticket) => request('POST', '/api/tickets', ticket),
  assignTicket: (id) => request('POST', `/api/tickets/${id}/assign`),
  completeTicket: (id) => request('POST', `/api/tickets/${id}/complete`),
  listQueue: () => request('GET', '/api/queue'),

  // Experts
  listExperts: () => request('GET', '/api/experts'),
  updateExpertStatus: (id, status) => request('PUT', `/api/experts/${id}/status`, { status }),

  // Survey templates
  listSurveyTemplates: () => request('GET', '/api/survey-templates'),
  createSurveyTemplate: (template) => request('POST', '/api/survey-templates', template),
  updateSurveyTemplate: (id, template) => request('PUT', `/api/survey-templates/${id}`, template),
  makeDefaultSurveyTemplate: (id) => request('POST', `/api/survey-templates/${id}/default`),

  // Surveys sent to customers and their answers
  listSurveys: () => request('GET', '/api/surveys'),
  openSurvey: (token) => request('GET', `/api/surveys/${encodeURIComponent(token)}`),
  submitSurvey: (token, answers) =>
    request('POST', `/api/surveys/${encodeURIComponent(token)}/answers`, { answers }),
};
