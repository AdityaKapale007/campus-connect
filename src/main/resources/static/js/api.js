/**
 * CampusConnect REST API client wrapper (JWT Bearer + HttpOnly cookie compatible).
 */
const CC_API = (() => {
  const BASE = '/api/v1';

  function getToken() {
    return localStorage.getItem('cc_access_token');
  }

  function setSession(authData) {
    if (authData && authData.accessToken) {
      localStorage.setItem('cc_access_token', authData.accessToken);
    }
    if (authData && authData.user) {
      localStorage.setItem('cc_user', JSON.stringify(authData.user));
    }
  }

  function clearSession() {
    localStorage.removeItem('cc_access_token');
    localStorage.removeItem('cc_user');
  }

  function getUser() {
    try { return JSON.parse(localStorage.getItem('cc_user') || 'null'); }
    catch { return null; }
  }

  async function request(path, opts = {}) {
    const headers = Object.assign({}, opts.headers || {});
    const token = getToken();
    if (token) headers['Authorization'] = `Bearer ${token}`;

    const isFormData = opts.body instanceof FormData;
    if (!isFormData && opts.body !== undefined && typeof opts.body !== 'string') {
      headers['Content-Type'] = 'application/json';
      opts.body = JSON.stringify(opts.body);
    }

    const res = await fetch(BASE + path, Object.assign({ credentials: 'same-origin' }, opts, { headers }));
    let payload = null;
    const ct = res.headers.get('content-type') || '';
    if (ct.includes('application/json')) {
      payload = await res.json();
    } else if (!res.ok) {
      throw new Error(`Request failed (${res.status})`);
    } else {
      return res;
    }

    if (!res.ok || (payload && payload.success === false)) {
      const msg = (payload && payload.message) || `Error ${res.status}`;
      const err = new Error(msg);
      err.status = res.status;
      err.errors = payload && payload.errors;
      throw err;
    }
    return payload.data !== undefined ? payload.data : payload;
  }

  return {
    get: (p) => request(p, { method: 'GET' }),
    post: (p, body) => request(p, { method: 'POST', body }),
    put: (p, body) => request(p, { method: 'PUT', body }),
    patch: (p, body) => request(p, { method: 'PATCH', body }),
    del: (p) => request(p, { method: 'DELETE' }),
    upload: (p, formData) => request(p, { method: 'POST', body: formData }),
    raw: request,
    getToken, setSession, clearSession, getUser
  };
})();
