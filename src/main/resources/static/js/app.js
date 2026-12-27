'use strict';

// Same-origin calls: the UI is served by Spring Boot from /static.
const API_BASE = '/api/v1/tickets';
const DEFAULT_PAGE_SIZE = 100;
const SAMPLE_REQUEST = {
  customerId: '550e8400-e29b-41d4-a716-446655440000',
  subject: 'Unable to complete card payment',
  description: 'I am trying to make an online payment using my card, but the transaction fails every time. The amount is not deducted. Please investigate the issue and advise me on the next steps.',
  category: 'PAYMENT'
};

const state = {
  page: 0,
  pageSize: DEFAULT_PAGE_SIZE,
  totalPages: 0,
  totalElements: 0,
  currentTicketId: null,
  toastTimer: null
};

const el = {
  totalTickets: document.getElementById('totalTickets'),
  ticketRows: document.getElementById('ticketRows'),
  ticketRange: document.getElementById('ticketRange'),
  pageIndicator: document.getElementById('pageIndicator'),
  previousPage: document.getElementById('previousPage'),
  nextPage: document.getElementById('nextPage'),
  pageSize: document.getElementById('pageSize'),
  refreshButton: document.getElementById('refreshButton'),
  globalError: document.getElementById('globalError'),
  requestJson: document.getElementById('requestJson'),
  createTicketForm: document.getElementById('createTicketForm'),
  submitTicketButton: document.getElementById('submitTicketButton'),
  createMessage: document.getElementById('createMessage'),
  formatJsonButton: document.getElementById('formatJsonButton'),
  sampleJsonButton: document.getElementById('sampleJsonButton'),
  jsonLineCount: document.getElementById('jsonLineCount'),
  ticketLookupId: document.getElementById('ticketLookupId'),
  lookupButton: document.getElementById('lookupButton'),
  lookupMessage: document.getElementById('lookupMessage'),
  ticketDialog: document.getElementById('ticketDialog'),
  detailTitle: document.getElementById('detailTitle'),
  detailContent: document.getElementById('detailContent'),
  detailUpdatedAt: document.getElementById('detailUpdatedAt'),
  closeDialogButton: document.getElementById('closeDialogButton'),
  copyTicketIdButton: document.getElementById('copyTicketIdButton'),
  toast: document.getElementById('toast')
};

function setBusy(button, busy, busyLabel) {
  if (!button) return;
  if (busy) {
    button.dataset.originalText = button.textContent.trim();
    button.disabled = true;
    if (busyLabel) button.textContent = busyLabel;
  } else {
    button.disabled = false;
    if (button.dataset.originalText) button.textContent = button.dataset.originalText;
  }
}

async function apiRequest(url, options = {}) {
  let response;
  try {
    response = await fetch(url, {
      ...options,
      headers: {
        Accept: 'application/json, application/problem+json',
        ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...options.headers
      }
    });
  } catch (error) {
    throw new Error('Cannot reach the Spring Boot API. Confirm that the application is running on the same host and port as this page.');
  }

  const contentType = response.headers.get('content-type') || '';
  let payload = null;
  if (contentType.includes('json')) {
    try { payload = await response.json(); } catch { payload = null; }
  } else {
    try { payload = await response.text(); } catch { payload = null; }
  }

  if (!response.ok) {
    throw new Error(formatApiError(payload, response.status));
  }
  return payload;
}

function formatApiError(payload, status) {
  if (payload && typeof payload === 'object') {
    const parts = [];
    if (payload.title) parts.push(payload.title);
    if (payload.detail) parts.push(payload.detail);
    if (Array.isArray(payload.errors)) {
      payload.errors.forEach(item => {
        if (item && (item.field || item.message)) parts.push(`${item.field || 'Field'}: ${item.message || 'Invalid value'}`);
      });
    }
    if (parts.length) return parts.join(' — ');
    if (payload.message) return payload.message;
  }
  if (typeof payload === 'string' && payload.trim()) return payload;
  return `Request failed with HTTP ${status}.`;
}

function showGlobalError(message) {
  el.globalError.textContent = message;
  el.globalError.hidden = false;
}

function clearGlobalError() {
  el.globalError.textContent = '';
  el.globalError.hidden = true;
}

function showNotice(element, message, type) {
  element.className = `notice notice-${type}`;
  element.textContent = message;
  element.hidden = false;
}

function hideNotice(element) {
  element.hidden = true;
  element.textContent = '';
}

function showToast(message) {
  el.toast.textContent = message;
  el.toast.classList.add('visible');
  window.clearTimeout(state.toastTimer);
  state.toastTimer = window.setTimeout(() => el.toast.classList.remove('visible'), 2600);
}

function makeStatusPill(status) {
  const pill = document.createElement('span');
  const normalized = String(status || 'UNKNOWN').toLowerCase();
  pill.className = `status-pill status-${normalized}`;
  pill.textContent = status || 'UNKNOWN';
  return pill;
}

function renderTicketRows(tickets) {
  el.ticketRows.replaceChildren();
  if (!tickets.length) {
    const row = document.createElement('tr');
    const cell = document.createElement('td');
    cell.colSpan = 2;
    cell.className = 'table-message';
    cell.textContent = 'No tickets have been created yet. Create your first ticket using the JSON editor.';
    row.append(cell);
    el.ticketRows.append(row);
    return;
  }

  tickets.forEach(ticket => {
    const row = document.createElement('tr');
    row.className = 'ticket-row';

    const idCell = document.createElement('td');
    const idButton = document.createElement('button');
    idButton.type = 'button';
    idButton.className = 'ticket-id-button';
    idButton.textContent = ticket.ticketId || '(missing ticket ID)';
    idButton.title = 'Open complete ticket details';
    idButton.addEventListener('click', () => openTicketDetails(ticket.ticketId));
    idCell.append(idButton);

    const statusCell = document.createElement('td');
    statusCell.append(makeStatusPill(ticket.status));

    row.append(idCell, statusCell);
    row.addEventListener('click', event => {
      if (event.target !== idButton) openTicketDetails(ticket.ticketId);
    });
    row.addEventListener('keydown', event => {
      if (event.key === 'Enter' || event.key === ' ') {
        event.preventDefault();
        openTicketDetails(ticket.ticketId);
      }
    });
    row.tabIndex = 0;
    row.setAttribute('aria-label', `Ticket ${ticket.ticketId}, status ${ticket.status}. Open details.`);
    el.ticketRows.append(row);
  });
}

function renderPagination(contentLength) {
  const start = state.totalElements === 0 ? 0 : state.page * state.pageSize + 1;
  const end = Math.min((state.page + 1) * state.pageSize, state.totalElements);
  el.ticketRange.textContent = state.totalElements === 0
    ? 'No tickets found'
    : `Showing ${start.toLocaleString()}–${end.toLocaleString()} of ${state.totalElements.toLocaleString()} tickets`;
  const pageCount = Math.max(state.totalPages, 1);
  el.pageIndicator.textContent = `Page ${state.page + 1} of ${pageCount}`;
  el.previousPage.disabled = state.page <= 0;
  el.nextPage.disabled = state.totalPages === 0 || state.page >= state.totalPages - 1;
  el.totalTickets.textContent = state.totalElements.toLocaleString();
}

async function loadTickets({ keepPage = true } = {}) {
  clearGlobalError();
  if (!keepPage) state.page = 0;
  el.ticketRows.innerHTML = '<tr><td colspan="2" class="table-message">Loading tickets…</td></tr>';
  el.ticketRange.textContent = 'Loading…';
  try {
    const params = new URLSearchParams({
      page: String(state.page),
      size: String(state.pageSize),
      sort: 'createdAt,desc'
    });
    const result = await apiRequest(`${API_BASE}?${params.toString()}`);
    const content = Array.isArray(result.content) ? result.content : [];
    state.totalElements = Number(result.totalElements || 0);
    state.totalPages = Number(result.totalPages || 0);
    // Use the server's returned page when available (Pageable is zero-indexed).
    if (Number.isInteger(result.page)) state.page = result.page;
    renderTicketRows(content);
    renderPagination(content.length);
  } catch (error) {
    el.ticketRows.innerHTML = '';
    const row = document.createElement('tr');
    const cell = document.createElement('td');
    cell.colSpan = 2;
    cell.className = 'table-message error';
    cell.textContent = error.message;
    row.append(cell);
    el.ticketRows.append(row);
    el.totalTickets.textContent = '—';
    el.ticketRange.textContent = 'Unable to load ticket list';
    state.totalElements = 0;
    state.totalPages = 0;
    renderPagination(0);
    showGlobalError(error.message);
  }
}

function addDetailField(container, label, value, { full = false, mono = false } = {}) {
  const field = document.createElement('div');
  field.className = `detail-field${full ? ' full-width' : ''}`;
  const labelNode = document.createElement('span');
  labelNode.className = 'detail-label';
  labelNode.textContent = label;
  const valueNode = document.createElement('span');
  valueNode.className = `detail-value${mono ? ' mono' : ''}`;
  valueNode.textContent = value === null || value === undefined || value === '' ? '—' : String(value);
  field.append(labelNode, valueNode);
  container.append(field);
}

function formatDate(value) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: 'medium', timeStyle: 'medium'
  }).format(date);
}

async function openTicketDetails(ticketId) {
  if (!ticketId) return;
  try {
    const ticket = await apiRequest(`${API_BASE}/${encodeURIComponent(ticketId)}`);
    state.currentTicketId = ticket.ticketId;
    el.detailTitle.textContent = ticket.subject || 'Ticket details';
    el.detailContent.replaceChildren();

    const statusRow = document.createElement('div');
    statusRow.className = 'detail-status-row';
    const statusLabel = document.createElement('span');
    statusLabel.className = 'detail-label';
    statusLabel.textContent = 'CURRENT STATUS';
    statusRow.append(statusLabel, makeStatusPill(ticket.status));
    el.detailContent.append(statusRow);

    const grid = document.createElement('div');
    grid.className = 'detail-grid';
    addDetailField(grid, 'Ticket ID', ticket.ticketId, { full: true, mono: true });
    addDetailField(grid, 'Customer ID', ticket.customerId, { full: true, mono: true });
    addDetailField(grid, 'Category', ticket.category);
    addDetailField(grid, 'Priority', ticket.priority);
    addDetailField(grid, 'Subject', ticket.subject, { full: true });
    addDetailField(grid, 'Description', ticket.description, { full: true });
    addDetailField(grid, 'Created at', formatDate(ticket.createdAt));
    addDetailField(grid, 'Last updated', formatDate(ticket.updatedAt));
    el.detailContent.append(grid);
    el.detailUpdatedAt.textContent = `Latest status: ${ticket.status || 'Unknown'}`;
    el.ticketDialog.showModal();
  } catch (error) {
    showToast(error.message);
  }
}

function isUuid(value) {
  return /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(value);
}

async function lookupTicket() {
  const ticketId = el.ticketLookupId.value.trim();
  el.lookupMessage.className = 'inline-message';
  if (!ticketId) {
    el.lookupMessage.textContent = 'Enter a ticket UUID to continue.';
    el.lookupMessage.classList.add('error');
    return;
  }
  if (!isUuid(ticketId)) {
    el.lookupMessage.textContent = 'The ticket ID must be a valid UUID.';
    el.lookupMessage.classList.add('error');
    return;
  }
  setBusy(el.lookupButton, true, 'Checking…');
  try {
    const ticket = await apiRequest(`${API_BASE}/${encodeURIComponent(ticketId)}`);
    el.lookupMessage.textContent = `Ticket found. Current status: ${ticket.status}.`;
    el.lookupMessage.classList.add('success');
    await openTicketDetails(ticket.ticketId);
  } catch (error) {
    el.lookupMessage.textContent = error.message;
    el.lookupMessage.classList.add('error');
  } finally {
    setBusy(el.lookupButton, false);
    el.lookupButton.innerHTML = 'Check status <span aria-hidden="true">→</span>';
  }
}

function updateJsonLineCount() {
  const lines = el.requestJson.value.split('\n').length;
  el.jsonLineCount.textContent = `${lines} line${lines === 1 ? '' : 's'}`;
}

function formatRequestJson() {
  try {
    const parsed = JSON.parse(el.requestJson.value);
    el.requestJson.value = JSON.stringify(parsed, null, 2);
    updateJsonLineCount();
    hideNotice(el.createMessage);
  } catch (error) {
    showNotice(el.createMessage, `Invalid JSON: ${error.message}`, 'error');
  }
}

async function createTicket(event) {
  event.preventDefault();
  hideNotice(el.createMessage);
  let requestBody;
  try {
    requestBody = JSON.parse(el.requestJson.value);
  } catch (error) {
    showNotice(el.createMessage, `Invalid JSON: ${error.message}`, 'error');
    return;
  }
  if (!requestBody || Array.isArray(requestBody) || typeof requestBody !== 'object') {
    showNotice(el.createMessage, 'The request body must be a JSON object.', 'error');
    return;
  }

  setBusy(el.submitTicketButton, true, 'Creating ticket…');
  try {
    const created = await apiRequest(API_BASE, {
      method: 'POST',
      body: JSON.stringify(requestBody)
    });
    showNotice(
      el.createMessage,
      `Ticket created successfully. ID: ${created.ticketId}. Status: ${created.status}.`,
      'success'
    );
    el.ticketLookupId.value = created.ticketId || '';
    state.page = 0;
    await loadTickets({ keepPage: true });
    if (created.ticketId) await openTicketDetails(created.ticketId);
    showToast('New ticket created and added to the ticket list.');
  } catch (error) {
    showNotice(el.createMessage, error.message, 'error');
  } finally {
    setBusy(el.submitTicketButton, false);
    el.submitTicketButton.innerHTML = '<span>Create ticket</span><span aria-hidden="true">→</span>';
  }
}

async function copyCurrentTicketId() {
  if (!state.currentTicketId) return;
  try {
    await navigator.clipboard.writeText(state.currentTicketId);
    showToast('Ticket ID copied to clipboard.');
  } catch {
    showToast('Clipboard access is unavailable in this browser context.');
  }
}

function initialise() {
  el.requestJson.value = JSON.stringify(SAMPLE_REQUEST, null, 2);
  updateJsonLineCount();

  el.refreshButton.addEventListener('click', () => loadTickets({ keepPage: true }));
  el.previousPage.addEventListener('click', () => {
    if (state.page > 0) { state.page -= 1; loadTickets({ keepPage: true }); }
  });
  el.nextPage.addEventListener('click', () => {
    if (state.page + 1 < state.totalPages) { state.page += 1; loadTickets({ keepPage: true }); }
  });
  el.pageSize.addEventListener('change', () => {
    state.pageSize = Math.min(100, Math.max(1, Number(el.pageSize.value) || DEFAULT_PAGE_SIZE));
    state.page = 0;
    loadTickets({ keepPage: true });
  });
  el.lookupButton.addEventListener('click', lookupTicket);
  el.ticketLookupId.addEventListener('keydown', event => {
    if (event.key === 'Enter') lookupTicket();
  });
  el.createTicketForm.addEventListener('submit', createTicket);
  el.formatJsonButton.addEventListener('click', formatRequestJson);
  el.sampleJsonButton.addEventListener('click', () => {
    el.requestJson.value = JSON.stringify(SAMPLE_REQUEST, null, 2);
    updateJsonLineCount();
    hideNotice(el.createMessage);
  });
  el.requestJson.addEventListener('input', updateJsonLineCount);
  el.closeDialogButton.addEventListener('click', () => el.ticketDialog.close());
  el.copyTicketIdButton.addEventListener('click', copyCurrentTicketId);
  el.ticketDialog.addEventListener('click', event => {
    if (event.target === el.ticketDialog) el.ticketDialog.close();
  });

  loadTickets({ keepPage: true });
}

document.addEventListener('DOMContentLoaded', initialise);
