/**
 * Reusable UI helpers: toasts, escaping (XSS defense), loaders, empty states,
 * confirmation modals, badges, and date formatting.
 */
const CC_UI = (() => {
  function esc(val) {
    if (val === null || val === undefined) return '';
    return String(val)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function toast(msg, type = 'info') {
    let wrap = document.getElementById('cc-toast-container');
    if (!wrap) {
      wrap = document.createElement('div');
      wrap.id = 'cc-toast-container';
      document.body.appendChild(wrap);
    }
    const icon = type === 'success' ? 'bi-check-circle-fill text-success'
      : type === 'error' ? 'bi-x-circle-fill text-danger'
      : type === 'warning' ? 'bi-exclamation-triangle-fill text-warning'
      : 'bi-info-circle-fill text-primary';
    const el = document.createElement('div');
    el.className = `cc-toast ${type}`;
    el.innerHTML = `<i class="bi ${icon} fs-5"></i><div class="flex-grow-1">${esc(msg)}</div>`;
    wrap.appendChild(el);
    setTimeout(() => { el.style.opacity = '0'; setTimeout(() => el.remove(), 220); }, 3600);
  }

  function loading(container, text = 'Loading data...') {
    container.innerHTML = `
      <div class="text-center py-5 text-muted">
        <div class="spinner-border text-primary mb-3" role="status"></div>
        <div>${esc(text)}</div>
      </div>`;
  }

  function empty(icon, title, subtitle = '') {
    return `<div class="cc-empty">
      <i class="bi ${esc(icon)}"></i>
      <h6 class="fw-bold text-dark mb-1">${esc(title)}</h6>
      <p class="small mb-0">${esc(subtitle)}</p>
    </div>`;
  }

  function fmtDate(val) {
    if (!val) return '-';
    try { return new Date(val).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }); }
    catch { return String(val); }
  }

  function fmtDateTime(val) {
    if (!val) return '-';
    try { return new Date(val).toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' }); }
    catch { return String(val); }
  }

  function fmtBytes(b) {
    if (!b) return '-';
    if (b < 1024) return b + ' B';
    if (b < 1048576) return (b / 1024).toFixed(1) + ' KB';
    return (b / 1048576).toFixed(1) + ' MB';
  }

  function badge(text, variant = 'info') {
    return `<span class="cc-badge cc-badge-${variant}">${esc(text)}</span>`;
  }

  function statusBadge(st) {
    const s = String(st || '').toUpperCase();
    const map = {
      PRESENT: 'success', GRADED: 'success', APPROVED: 'success', AVAILABLE: 'success', RESOLVED: 'success', SELECTED: 'success', ISSUED: 'info',
      ABSENT: 'danger', REJECTED: 'danger', OVERDUE: 'danger', REMOVED: 'danger', URGENT: 'danger', HIGH: 'danger',
      LATE: 'warning', PENDING: 'warning', OPEN: 'warning', IN_PROGRESS: 'warning', RESERVED: 'warning', SHORTLISTED: 'teal',
      SUBMITTED: 'info', EXCUSED: 'teal', SOLD: 'muted', CLOSED: 'muted'
    };
    return badge(s.replace(/_/g, ' '), map[s] || 'muted');
  }

  function confirmDialog(title, bodyText) {
    return new Promise((resolve) => {
      const id = 'cc-confirm-' + Date.now();
      const wrap = document.createElement('div');
      wrap.innerHTML = `
        <div class="modal fade" id="${id}" tabindex="-1">
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header"><h6 class="modal-title fw-bold">${esc(title)}</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button></div>
              <div class="modal-body">${esc(bodyText)}</div>
              <div class="modal-footer">
                <button class="btn btn-light" data-bs-dismiss="modal">Cancel</button>
                <button class="btn btn-danger" id="${id}-ok">Confirm</button>
              </div>
            </div>
          </div>
        </div>`;
      document.body.appendChild(wrap);
      const modalEl = document.getElementById(id);
      const bsModal = new bootstrap.Modal(modalEl);
      let decided = false;
      document.getElementById(`${id}-ok`).onclick = () => { decided = true; bsModal.hide(); resolve(true); };
      modalEl.addEventListener('hidden.bs.modal', () => { wrap.remove(); if (!decided) resolve(false); });
      bsModal.show();
    });
  }

  function openModal(title, bodyHtml, onMount, size = '') {
    const id = 'cc-modal-' + Date.now();
    const wrap = document.createElement('div');
    wrap.innerHTML = `
      <div class="modal fade" id="${id}" tabindex="-1">
        <div class="modal-dialog modal-dialog-centered ${size}">
          <div class="modal-content">
            <div class="modal-header">
              <h5 class="modal-title fw-bold">${esc(title)}</h5>
              <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <div class="modal-body">${bodyHtml}</div>
          </div>
        </div>
      </div>`;
    document.body.appendChild(wrap);
    const modalEl = document.getElementById(id);
    const bsModal = new bootstrap.Modal(modalEl);
    modalEl.addEventListener('hidden.bs.modal', () => wrap.remove());
    bsModal.show();
    if (onMount) onMount(modalEl, () => bsModal.hide());
    return bsModal;
  }

  function pagination(pageData, onPage) {
    if (!pageData || pageData.totalPages <= 1) return '';
    let btns = '';
    for (let i = 0; i < pageData.totalPages; i++) {
      btns += `<li class="page-item ${i === pageData.page ? 'active' : ''}">
        <button class="page-link" data-page="${i}">${i + 1}</button></li>`;
    }
    return `<nav class="mt-3"><ul class="pagination pagination-sm justify-content-end mb-0">${btns}</ul></nav>`;
  }

  function bindPagination(root, onPage) {
    root.querySelectorAll('[data-page]').forEach(btn => {
      btn.addEventListener('click', () => onPage(parseInt(btn.dataset.page, 10)));
    });
  }

  return { esc, toast, loading, empty, fmtDate, fmtDateTime, fmtBytes, badge, statusBadge, confirmDialog, openModal, pagination, bindPagination };
})();
