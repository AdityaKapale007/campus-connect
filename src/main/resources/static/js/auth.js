/**
 * Shared authentication guards, redirect routing, and logout helper.
 */
const CC_AUTH = (() => {
  function redirectByRole(role) {
    if (role === 'STUDENT') window.location.href = '/student/dashboard.html';
    else if (role === 'FACULTY') window.location.href = '/faculty/dashboard.html';
    else if (role === 'ADMIN') window.location.href = '/admin/dashboard.html';
    else window.location.href = '/login.html';
  }

  async function requireRole(expectedRole) {
    try {
      const me = await CC_API.get('/auth/me');
      localStorage.setItem('cc_user', JSON.stringify(me));
      if (expectedRole && me.role !== expectedRole) {
        CC_UI.toast(`Redirecting to your ${me.role} dashboard...`, 'warning');
        redirectByRole(me.role);
        return null;
      }
      return me;
    } catch {
      CC_API.clearSession();
      window.location.href = expectedRole === 'FACULTY' ? '/faculty-login.html' : '/login.html';
      return null;
    }
  }

  async function logout() {
    try { await CC_API.post('/auth/logout', {}); } catch {}
    CC_API.clearSession();
    window.location.href = '/login.html';
  }

  return { redirectByRole, requireRole, logout };
})();
