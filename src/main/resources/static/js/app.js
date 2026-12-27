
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

// Keep these transitions aligned with Ticket.isTransitionAllowed() in the backend.
const ALLOWED_STATUS_TRANSITIONS = {
    OPEN: ['IN_PROGRESS'],
    IN_PROGRESS: ['WAITING_FOR_CUSTOMER', 'RESOLVED'],
    WAITING_FOR_CUSTOMER: ['IN_PROGRESS', 'RESOLVED'],
    RESOLVED: ['IN_PROGRESS', 'CLOSED'],
    CLOSED: []
};

const state = {
    page: 0,
    pageSize: DEFAULT_PAGE_SIZE,
    totalPages: 0,
    totalElements: 0,
    currentTicketId: null,
    currentTicketStatus: null,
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
    toast: document.getElementById('toast'),
    nextTicketStatus: null,
    updateTicketStatusButton: null,
    statusUpdateMessage: null
};


/**
 * Add the Category column and status-update controls from JavaScript
 * so that only this file needs to be replaced.
 */
function addStatusAndCategoryUi() {

    // Add Category column to the existing table.
    const headerRow = document.querySelector('.ticket-table thead tr');

    if (headerRow && !document.getElementById('categoryHeader')) {
        const categoryHeader = document.createElement('th');

        categoryHeader.id = 'categoryHeader';
        categoryHeader.scope = 'col';
        categoryHeader.textContent = 'Category';

        headerRow.insertBefore(
            categoryHeader,
            headerRow.children[1] || null
        );
    }

    // Styling for the new UI elements.
    if (!document.getElementById('ticketFeatureStyles')) {

        const style = document.createElement('style');

        style.id = 'ticketFeatureStyles';

        style.textContent = `
            .category-pill {
                display: inline-flex;
                align-items: center;
                padding: 5px 8px;
                border: 1px solid #e4eaf2;
                border-radius: 6px;
                background: #f8fafd;
                color: #56677f;
                font: 9px 'DM Mono', monospace;
                white-space: nowrap;
            }

            .status-update-panel {
                padding: 17px 25px;
                border-top: 1px solid var(--line, #e6ebf2);
                background: #fbfcfe;
            }

            .status-update-panel h3 {
                margin: 0;
                color: #25344b;
                font: 700 13px Manrope, sans-serif;
            }

            .status-update-panel .status-update-help {
                margin: 5px 0 12px;
                color: #718096;
                font-size: 10px;
                line-height: 1.5;
            }

            .status-update-controls {
                display: flex;
                align-items: center;
                gap: 9px;
            }

            .status-update-controls label {
                color: #718096;
                font-size: 10px;
                white-space: nowrap;
            }

            .status-update-controls select {
                min-width: 0;
                flex: 1;
                height: 36px;
                padding: 0 9px;
                border: 1px solid #dfe6f0;
                border-radius: 7px;
                background: #fff;
                color: #27364c;
                font-size: 11px;
            }

            .status-update-controls select:focus {
                outline: none;
                border-color: #8eaff0;
                box-shadow: 0 0 0 3px rgba(40,100,220,.09);
            }

            .status-update-controls button:disabled {
                opacity: 0.55;
                cursor: not-allowed;
            }

            .status-update-message {
                min-height: 14px;
                margin: 8px 0 0;
                color: #718096;
                font-size: 10px;
                line-height: 1.45;
            }

            .status-update-message.success {
                color: #16836b;
            }

            .status-update-message.error {
                color: #bb394c;
            }

            .status-update-message.info {
                color: #64748b;
            }

            @media (max-width: 580px) {
                .status-update-panel {
                    padding: 15px 17px;
                }

                .status-update-controls {
                    align-items: stretch;
                    flex-direction: column;
                }

                .status-update-controls .button {
                    width: 100%;
                }

                .ticket-table {
                    min-width: 570px;
                }
            }
        `;

        document.head.append(style);
    }

    // Add status update controls inside the existing ticket dialog.
    const dialogFooter = el.ticketDialog.querySelector('.dialog-footer');

    if (
        dialogFooter &&
        !document.getElementById('statusUpdateSection')
    ) {

        const section = document.createElement('section');

        section.className = 'status-update-panel';
        section.id = 'statusUpdateSection';

        section.setAttribute(
            'aria-labelledby',
            'statusUpdateHeading'
        );

        section.innerHTML = `
            <h3 id="statusUpdateHeading">
                Update ticket status
            </h3>

            <p class="status-update-help">
                Only transitions allowed by the ticket lifecycle
                rules are available.
            </p>

            <div class="status-update-controls">

                <label for="nextTicketStatus">
                    Move status to
                </label>

                <select
                    id="nextTicketStatus"
                    aria-label="Next ticket status">

                    <option value="">
                        Select a status
                    </option>

                </select>

                <button
                    class="button button-primary button-small"
                    id="updateTicketStatusButton"
                    type="button"
                    disabled>

                    Update status

                </button>

            </div>

            <p
                id="statusUpdateMessage"
                class="status-update-message info"
                role="status"
                aria-live="polite">

                Choose an allowed next status.

            </p>
        `;

        dialogFooter.parentNode.insertBefore(
            section,
            dialogFooter
        );
    }

    // Register the dynamically created elements.
    el.nextTicketStatus = document.getElementById('nextTicketStatus');

    el.updateTicketStatusButton =
        document.getElementById('updateTicketStatusButton');

    el.statusUpdateMessage =
        document.getElementById('statusUpdateMessage');
}


/**
 * Generic button loading handler.
 */
function setBusy(button, busy, busyLabel) {

    if (!button) return;

    if (busy) {

        button.dataset.originalText =
            button.textContent.trim();

        button.disabled = true;

        if (busyLabel) {
            button.textContent = busyLabel;
        }

    } else {

        button.disabled = false;

        if (button.dataset.originalText) {
            button.textContent = button.dataset.originalText;
        }
    }
}


/**
 * Common API request handler.
 */
async function apiRequest(url, options = {}) {

    let response;

    try {

        response = await fetch(url, {
            ...options,

            headers: {
                Accept: 'application/json, application/problem+json',

                ...(options.body
                    ? { 'Content-Type': 'application/json' }
                    : {}),

                ...options.headers
            }
        });

    } catch (error) {

        throw new Error(
            'Cannot reach the Spring Boot API. Confirm that the application is running on the same host and port as this page.'
        );
    }

    const contentType =
        response.headers.get('content-type') || '';

    let payload = null;

    if (contentType.includes('json')) {

        try {
            payload = await response.json();
        } catch {
            payload = null;
        }

    } else {

        try {
            payload = await response.text();
        } catch {
            payload = null;
        }
    }

    if (!response.ok) {
        throw new Error(
            formatApiError(payload, response.status)
        );
    }

    return payload;
}


/**
 * Format errors returned by Spring Boot ProblemDetail.
 */
function formatApiError(payload, status) {

    if (payload && typeof payload === 'object') {

        const parts = [];

        if (payload.title) {
            parts.push(payload.title);
        }

        if (payload.detail) {
            parts.push(payload.detail);
        }

        if (Array.isArray(payload.errors)) {

            payload.errors.forEach(item => {

                if (item && (item.field || item.message)) {

                    parts.push(
                        `${item.field || 'Field'}: ${item.message || 'Invalid value'}`
                    );
                }
            });
        }

        if (parts.length) {
            return parts.join(' — ');
        }

        if (payload.message) {
            return payload.message;
        }
    }

    if (typeof payload === 'string' && payload.trim()) {
        return payload;
    }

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

    state.toastTimer = window.setTimeout(
        () => el.toast.classList.remove('visible'),
        2600
    );
}


/**
 * Create a status badge.
 */
function makeStatusPill(status) {

    const pill = document.createElement('span');

    const normalized =
        String(status || 'UNKNOWN').toLowerCase();

    pill.className = `status-pill status-${normalized}`;
    pill.textContent = status || 'UNKNOWN';

    return pill;
}


/**
 * Create a category badge.
 */
function makeCategoryPill(category) {

    const pill = document.createElement('span');

    pill.className = 'category-pill';
    pill.textContent = category || '—';

    return pill;
}


/**
 * Render all ticket rows.
 *
 * Columns:
 * Ticket ID | Category | Current Status
 */
function renderTicketRows(tickets) {

    el.ticketRows.replaceChildren();

    if (!tickets.length) {

        const row = document.createElement('tr');
        const cell = document.createElement('td');

        cell.colSpan = 3;
        cell.className = 'table-message';

        cell.textContent =
            'No tickets have been created yet. Create your first ticket using the JSON editor.';

        row.append(cell);
        el.ticketRows.append(row);

        return;
    }

    tickets.forEach(ticket => {

        const row = document.createElement('tr');

        row.className = 'ticket-row';

        // Ticket ID column.
        const idCell = document.createElement('td');

        const idButton = document.createElement('button');

        idButton.type = 'button';
        idButton.className = 'ticket-id-button';

        idButton.textContent =
            ticket.ticketId || '(missing ticket ID)';

        idButton.title = 'Open complete ticket details';

        idButton.addEventListener('click', () => {
            openTicketDetails(ticket.ticketId);
        });

        idCell.append(idButton);

        // Category column.
        const categoryCell = document.createElement('td');

        categoryCell.append(
            makeCategoryPill(ticket.category)
        );

        // Current status column.
        const statusCell = document.createElement('td');

        statusCell.append(
            makeStatusPill(ticket.status)
        );

        row.append(
            idCell,
            categoryCell,
            statusCell
        );

        row.addEventListener('click', event => {

            if (event.target !== idButton) {
                openTicketDetails(ticket.ticketId);
            }
        });

        row.tabIndex = 0;

        row.setAttribute(
            'aria-label',
            `Ticket ${ticket.ticketId}, category ${ticket.category}, status ${ticket.status}. Open details.`
        );

        row.addEventListener('keydown', event => {

            if (
                event.key === 'Enter' ||
                event.key === ' '
            ) {

                event.preventDefault();

                openTicketDetails(ticket.ticketId);
            }
        });

        el.ticketRows.append(row);
    });
}


/**
 * Render pagination information.
 */
function renderPagination() {

    const start = state.totalElements === 0
        ? 0
        : state.page * state.pageSize + 1;

    const end = Math.min(
        (state.page + 1) * state.pageSize,
        state.totalElements
    );

    el.ticketRange.textContent =
        state.totalElements === 0
            ? 'No tickets found'
            : `Showing ${start.toLocaleString()}–${end.toLocaleString()} of ${state.totalElements.toLocaleString()} tickets`;

    const pageCount = Math.max(state.totalPages, 1);

    el.pageIndicator.textContent =
        `Page ${state.page + 1} of ${pageCount}`;

    el.previousPage.disabled = state.page <= 0;

    el.nextPage.disabled =
        state.totalPages === 0 ||
        state.page >= state.totalPages - 1;

    el.totalTickets.textContent =
        state.totalElements.toLocaleString();
}


/**
 * Load tickets from the backend.
 *
 * Uses GET /api/v1/tickets
 */
async function loadTickets({ keepPage = true } = {}) {

    clearGlobalError();

    if (!keepPage) {
        state.page = 0;
    }

    el.ticketRows.innerHTML = `
        <tr>
            <td colspan="3" class="table-message">
                Loading tickets…
            </td>
        </tr>
    `;

    el.ticketRange.textContent = 'Loading…';

    try {

        const params = new URLSearchParams({
            page: String(state.page),
            size: String(state.pageSize),
            sort: 'createdAt,desc'
        });

        const result = await apiRequest(
            `${API_BASE}?${params.toString()}`
        );

        const content =
            Array.isArray(result.content)
                ? result.content
                : [];

        state.totalElements =
            Number(result.totalElements || 0);

        state.totalPages =
            Number(result.totalPages || 0);

        // Pageable is zero-indexed.
        if (Number.isInteger(result.page)) {
            state.page = result.page;
        }

        renderTicketRows(content);
        renderPagination();

    } catch (error) {

        el.ticketRows.innerHTML = '';

        const row = document.createElement('tr');
        const cell = document.createElement('td');

        cell.colSpan = 3;
        cell.className = 'table-message error';
        cell.textContent = error.message;

        row.append(cell);
        el.ticketRows.append(row);

        el.totalTickets.textContent = '—';
        el.ticketRange.textContent = 'Unable to load ticket list';

        state.totalElements = 0;
        state.totalPages = 0;

        renderPagination();

        showGlobalError(error.message);
    }
}


/**
 * Add a detail field to the ticket details dialog.
 */
function addDetailField(
    container,
    label,
    value,
    { full = false, mono = false } = {}
) {

    const field = document.createElement('div');

    field.className =
        `detail-field${full ? ' full-width' : ''}`;

    const labelNode = document.createElement('span');

    labelNode.className = 'detail-label';
    labelNode.textContent = label;

    const valueNode = document.createElement('span');

    valueNode.className =
        `detail-value${mono ? ' mono' : ''}`;

    valueNode.textContent =
        value === null ||
        value === undefined ||
        value === ''
            ? '—'
            : String(value);

    field.append(labelNode, valueNode);

    container.append(field);
}


/**
 * Format timestamps.
 */
function formatDate(value) {

    if (!value) return '—';

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
        return String(value);
    }

    return new Intl.DateTimeFormat(undefined, {
        dateStyle: 'medium',
        timeStyle: 'medium'
    }).format(date);
}


/**
 * Update message shown in the status panel.
 */
function setStatusUpdateMessage(message, type = 'info') {

    el.statusUpdateMessage.textContent = message;

    el.statusUpdateMessage.className =
        `status-update-message ${type}`;
}


/**
 * Configure allowed status transitions.
 */
function configureStatusUpdate(ticket) {

    const allowedStatuses =
        ALLOWED_STATUS_TRANSITIONS[ticket.status] || [];

    el.nextTicketStatus.replaceChildren();

    if (allowedStatuses.length === 0) {

        const option = document.createElement('option');

        option.value = '';
        option.textContent = 'No further transitions';

        el.nextTicketStatus.append(option);

        el.nextTicketStatus.disabled = true;

        el.updateTicketStatusButton.disabled = true;

        setStatusUpdateMessage(
            `No further status changes are allowed from ${ticket.status || 'the current status'}.`,
            'info'
        );

        return;
    }

    const placeholder = document.createElement('option');

    placeholder.value = '';
    placeholder.textContent = 'Select a status';

    el.nextTicketStatus.append(placeholder);

    allowedStatuses.forEach(status => {

        const option = document.createElement('option');

        option.value = status;
        option.textContent = status;

        el.nextTicketStatus.append(option);
    });

    el.nextTicketStatus.disabled = false;

    el.updateTicketStatusButton.disabled = true;

    setStatusUpdateMessage(
        `Current status: ${ticket.status}. Select one of the allowed next statuses.`,
        'info'
    );
}


/**
 * Render complete ticket details.
 */
function renderTicketDetails(ticket) {

    state.currentTicketId = ticket.ticketId;

    state.currentTicketStatus = ticket.status;

    el.detailTitle.textContent =
        ticket.subject || 'Ticket details';

    el.detailContent.replaceChildren();

    // Status row.
    const statusRow = document.createElement('div');

    statusRow.className = 'detail-status-row';

    const statusLabel = document.createElement('span');

    statusLabel.className = 'detail-label';
    statusLabel.textContent = 'CURRENT STATUS';

    statusRow.append(
        statusLabel,
        makeStatusPill(ticket.status)
    );

    el.detailContent.append(statusRow);

    // Ticket information grid.
    const grid = document.createElement('div');

    grid.className = 'detail-grid';

    addDetailField(
        grid,
        'Ticket ID',
        ticket.ticketId,
        { full: true, mono: true }
    );

    addDetailField(
        grid,
        'Customer ID',
        ticket.customerId,
        { full: true, mono: true }
    );

    addDetailField(grid, 'Category', ticket.category);

    addDetailField(grid, 'Priority', ticket.priority);

    addDetailField(
        grid,
        'Subject',
        ticket.subject,
        { full: true }
    );

    addDetailField(
        grid,
        'Description',
        ticket.description,
        { full: true }
    );

    addDetailField(
        grid,
        'Created at',
        formatDate(ticket.createdAt)
    );

    addDetailField(
        grid,
        'Last updated',
        formatDate(ticket.updatedAt)
    );

    el.detailContent.append(grid);

    el.detailUpdatedAt.textContent =
        `Latest status: ${ticket.status || 'Unknown'}`;

    configureStatusUpdate(ticket);
}


/**
 * Retrieve a ticket and display its details.
 *
 * GET /api/v1/tickets/{ticketId}
 */
async function openTicketDetails(ticketId) {

    if (!ticketId) return;

    try {

        const ticket = await apiRequest(
            `${API_BASE}/${encodeURIComponent(ticketId)}`
        );

        renderTicketDetails(ticket);

        if (!el.ticketDialog.open) {
            el.ticketDialog.showModal();
        }

    } catch (error) {

        showToast(error.message);
    }
}


/**
 * Update ticket status.
 *
 * PATCH /api/v1/tickets/{ticketId}/status
 */
async function updateTicketStatus() {

    if (!state.currentTicketId) return;

    const newStatus = el.nextTicketStatus.value;

    if (!newStatus) {

        setStatusUpdateMessage(
            'Select a status before submitting.',
            'error'
        );

        return;
    }

    const allowedStatuses =
        ALLOWED_STATUS_TRANSITIONS[state.currentTicketStatus] || [];

    // Client-side validation.
    if (!allowedStatuses.includes(newStatus)) {

        setStatusUpdateMessage(
            'That status transition is not allowed. Refresh the ticket and try again.',
            'error'
        );

        return;
    }

    const ticketId = state.currentTicketId;

    const button = el.updateTicketStatusButton;

    button.disabled = true;
    button.textContent = 'Updating…';

    setStatusUpdateMessage(
        'Updating ticket status…',
        'info'
    );

    try {

        // Call the existing PATCH endpoint.
        const updatedTicket = await apiRequest(
            `${API_BASE}/${encodeURIComponent(ticketId)}/status`,
            {
                method: 'PATCH',

                body: JSON.stringify({
                    status: newStatus
                })
            }
        );

        // Update the details dialog.
        renderTicketDetails(updatedTicket);

        setStatusUpdateMessage(
            `Ticket status successfully changed to ${updatedTicket.status}.`,
            'success'
        );

        // Refresh the All Tickets table.
        await loadTickets({ keepPage: true });

        showToast(
            `Ticket status updated to ${updatedTicket.status}.`
        );

    } catch (error) {

        setStatusUpdateMessage(
            error.message,
            'error'
        );

    } finally {

        button.textContent = 'Update status';

        // Enable only when a valid next status is selected.
        button.disabled =
            el.nextTicketStatus.disabled ||
            !el.nextTicketStatus.value;
    }
}


/**
 * Validate UUID format before sending request.
 */
function isUuid(value) {

    return /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(value);
}


/**
 * Search and track ticket by UUID.
 */
async function lookupTicket() {

    const ticketId = el.ticketLookupId.value.trim();

    el.lookupMessage.className = 'inline-message';

    if (!ticketId) {

        el.lookupMessage.textContent =
            'Enter a ticket UUID to continue.';

        el.lookupMessage.classList.add('error');

        return;
    }

    if (!isUuid(ticketId)) {

        el.lookupMessage.textContent =
            'The ticket ID must be a valid UUID.';

        el.lookupMessage.classList.add('error');

        return;
    }

    setBusy(
        el.lookupButton,
        true,
        'Checking…'
    );

    try {

        const ticket = await apiRequest(
            `${API_BASE}/${encodeURIComponent(ticketId)}`
        );

        el.lookupMessage.textContent =
            `Ticket found. Current status: ${ticket.status}.`;

        el.lookupMessage.classList.add('success');

        await openTicketDetails(ticket.ticketId);

    } catch (error) {

        el.lookupMessage.textContent = error.message;

        el.lookupMessage.classList.add('error');

    } finally {

        setBusy(el.lookupButton, false);

        el.lookupButton.innerHTML =
            'Check status <span aria-hidden="true">→</span>';
    }
}


/**
 * Update JSON editor line count.
 */
function updateJsonLineCount() {

    const lines =
        el.requestJson.value.split('\n').length;

    el.jsonLineCount.textContent =
        `${lines} line${lines === 1 ? '' : 's'}`;
}


/**
 * Format JSON request body.
 */
function formatRequestJson() {

    try {

        const parsed = JSON.parse(el.requestJson.value);

        el.requestJson.value =
            JSON.stringify(parsed, null, 2);

        updateJsonLineCount();

        hideNotice(el.createMessage);

    } catch (error) {

        showNotice(
            el.createMessage,
            `Invalid JSON: ${error.message}`,
            'error'
        );
    }
}


/**
 * Create a new ticket.
 *
 * POST /api/v1/tickets
 */
async function createTicket(event) {

    event.preventDefault();

    hideNotice(el.createMessage);

    let requestBody;

    try {

        requestBody = JSON.parse(el.requestJson.value);

    } catch (error) {

        showNotice(
            el.createMessage,
            `Invalid JSON: ${error.message}`,
            'error'
        );

        return;
    }

    if (
        !requestBody ||
        Array.isArray(requestBody) ||
        typeof requestBody !== 'object'
    ) {

        showNotice(
            el.createMessage,
            'The request body must be a JSON object.',
            'error'
        );

        return;
    }

    setBusy(
        el.submitTicketButton,
        true,
        'Creating ticket…'
    );

    try {

        const created = await apiRequest(
            API_BASE,
            {
                method: 'POST',

                body: JSON.stringify(requestBody)
            }
        );

        showNotice(
            el.createMessage,
            `Ticket created successfully. ID: ${created.ticketId}. Status: ${created.status}.`,
            'success'
        );

        el.ticketLookupId.value =
            created.ticketId || '';

        // Newest ticket is on the first page.
        state.page = 0;

        // Refresh All Tickets.
        await loadTickets({
            keepPage: true
        });

        // Automatically open the newly created ticket.
        if (created.ticketId) {

            await openTicketDetails(
                created.ticketId
            );
        }

        showToast(
            'New ticket created and added to the ticket list.'
        );

    } catch (error) {

        showNotice(
            el.createMessage,
            error.message,
            'error'
        );

    } finally {

        setBusy(
            el.submitTicketButton,
            false
        );

        el.submitTicketButton.innerHTML =
            '<span>Create ticket</span><span aria-hidden="true">→</span>';
    }
}


/**
 * Copy currently opened ticket ID.
 */
async function copyCurrentTicketId() {

    if (!state.currentTicketId) return;

    try {

        await navigator.clipboard.writeText(
            state.currentTicketId
        );

        showToast(
            'Ticket ID copied to clipboard.'
        );

    } catch {

        showToast(
            'Clipboard access is unavailable in this browser context.'
        );
    }
}


/**
 * Initialize the frontend.
 */
function initialise() {

    // Dynamically add category and status update UI.
    addStatusAndCategoryUi();

    // Load initial JSON.
    el.requestJson.value =
        JSON.stringify(SAMPLE_REQUEST, null, 2);

    updateJsonLineCount();

    // Refresh tickets.
    el.refreshButton.addEventListener(
        'click',
        () => loadTickets({ keepPage: true })
    );

    // Previous page.
    el.previousPage.addEventListener('click', () => {

        if (state.page > 0) {

            state.page -= 1;

            loadTickets({ keepPage: true });
        }
    });

    // Next page.
    el.nextPage.addEventListener('click', () => {

        if (state.page + 1 < state.totalPages) {

            state.page += 1;

            loadTickets({ keepPage: true });
        }
    });

    // Change page size.
    el.pageSize.addEventListener('change', () => {

        state.pageSize = Math.min(
            100,
            Math.max(
                1,
                Number(el.pageSize.value) || DEFAULT_PAGE_SIZE
            )
        );

        state.page = 0;

        loadTickets({ keepPage: true });
    });

    // Ticket lookup.
    el.lookupButton.addEventListener(
        'click',
        lookupTicket
    );

    el.ticketLookupId.addEventListener(
        'keydown',
        event => {

            if (event.key === 'Enter') {
                lookupTicket();
            }
        }
    );

    // Ticket creation.
    el.createTicketForm.addEventListener(
        'submit',
        createTicket
    );

    // Format JSON.
    el.formatJsonButton.addEventListener(
        'click',
        formatRequestJson
    );

    // Load sample request.
    el.sampleJsonButton.addEventListener(
        'click',
        () => {

            el.requestJson.value =
                JSON.stringify(SAMPLE_REQUEST, null, 2);

            updateJsonLineCount();

            hideNotice(el.createMessage);
        }
    );

    el.requestJson.addEventListener(
        'input',
        updateJsonLineCount
    );

    // Close ticket dialog.
    el.closeDialogButton.addEventListener(
        'click',
        () => el.ticketDialog.close()
    );

    // Copy ticket ID.
    el.copyTicketIdButton.addEventListener(
        'click',
        copyCurrentTicketId
    );

    // Update ticket status.
    el.updateTicketStatusButton.addEventListener(
        'click',
        updateTicketStatus
    );

    // Enable update button only when a next status is selected.
    el.nextTicketStatus.addEventListener(
        'change',
        () => {

            el.updateTicketStatusButton.disabled =
                !el.nextTicketStatus.value;
        }
    );

    // Close dialog when clicking outside its content.
    el.ticketDialog.addEventListener(
        'click',
        event => {

            if (event.target === el.ticketDialog) {
                el.ticketDialog.close();
            }
        }
    );

    // Load ticket list on startup.
    loadTickets({
        keepPage: true
    });
}


// Start application after DOM is ready.
document.addEventListener(
    'DOMContentLoaded',
    initialise
);
