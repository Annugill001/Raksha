/* Raksha v2 — API Client, Auth Helper, Geo Presets, Toast Notifications */
window.RakshaAPI = (function () {
  const TOKEN_KEY = 'raksha_jwt';
  const USER_KEY = 'raksha_user';
  const LOC_KEY = 'raksha_last_loc';

  const CITY_PRESETS = {
    'New Delhi': { lat: 28.6315, lng: 77.2167 },
    'Mumbai': { lat: 19.0544, lng: 72.8305 },
    'Bengaluru': { lat: 12.9719, lng: 77.6412 },
    'Hyderabad': { lat: 17.4126, lng: 78.4347 },
    'Pune': { lat: 18.5308, lng: 73.8475 },
    'Jaipur': { lat: 26.9154, lng: 75.8065 },
    'Chandigarh': { lat: 30.7401, lng: 76.7834 },
    'Kolkata': { lat: 22.5515, lng: 88.3531 },
    'Chennai': { lat: 13.0418, lng: 80.2341 },
    'Lucknow': { lat: 26.8505, lng: 80.9462 }
  };

  function getToken() { return localStorage.getItem(TOKEN_KEY); }
  function getUser() {
    try { return JSON.parse(localStorage.getItem(USER_KEY) || 'null'); }
    catch { return null; }
  }
  function setSession(token, user) {
    if (token) localStorage.setItem(TOKEN_KEY, token);
    if (user) localStorage.setItem(USER_KEY, JSON.stringify(user));
  }
  function clearSession() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  }
  function isLoggedIn() { return Boolean(getToken() && getUser()); }
  function isAdmin() { const u = getUser(); return u && String(u.role).toUpperCase() === 'ADMIN'; }

  function requireAuth(redirectTo = '/login.html') {
    if (!isLoggedIn()) {
      const next = encodeURIComponent(window.location.pathname + window.location.search);
      window.location.href = `${redirectTo}?next=${next}`;
      return false;
    }
    return true;
  }

  async function request(path, options = {}) {
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    const token = getToken();
    if (token) headers['Authorization'] = 'Bearer ' + token;

    const res = await fetch(path, Object.assign({}, options, { headers }));
    let data = null;
    const text = await res.text();
    try { data = text ? JSON.parse(text) : null; } catch { data = { raw: text }; }

    if (!res.ok) {
      const errMsg = (data && (data.error || data.message)) || `Request failed (${res.status})`;
      const err = new Error(errMsg);
      err.status = res.status;
      throw err;
    }
    return data;
  }

  function get(path) { return request(path, { method: 'GET' }); }
  function post(path, body) { return request(path, { method: 'POST', body: JSON.stringify(body || {}) }); }
  function put(path, body) { return request(path, { method: 'PUT', body: JSON.stringify(body || {}) }); }
  function patch(path, body) { return request(path, { method: 'PATCH', body: JSON.stringify(body || {}) }); }
  function del(path) { return request(path, { method: 'DELETE' }); }

  function toast(message, type = 'info', duration = 3600) {
    let wrap = document.getElementById('toastContainer');
    if (!wrap) {
      wrap = document.createElement('div');
      wrap.id = 'toastContainer';
      wrap.className = 'toast-container';
      document.body.appendChild(wrap);
    }
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.textContent = message;
    wrap.appendChild(el);
    setTimeout(() => {
      el.style.opacity = '0';
      el.style.transition = 'opacity 0.25s';
      setTimeout(() => el.remove(), 260);
    }, duration);
  }

  function getSavedLocation() {
    try {
      const saved = JSON.parse(localStorage.getItem(LOC_KEY) || 'null');
      if (saved && saved.lat && saved.lng) return saved;
    } catch {}
    const u = getUser();
    const city = (u && u.city && CITY_PRESETS[u.city]) ? u.city : 'New Delhi';
    return Object.assign({ city, source: 'preset' }, CITY_PRESETS[city]);
  }

  function setSavedLocation(lat, lng, city = '', source = 'gps') {
    const obj = { lat: Number(lat), lng: Number(lng), city, source, ts: Date.now() };
    localStorage.setItem(LOC_KEY, JSON.stringify(obj));
    return obj;
  }

  function escapeHtml(str) {
    return String(str == null ? '' : str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function formatDate(iso) {
    if (!iso) return '—';
    try {
      const d = new Date(iso);
      return d.toLocaleString('en-IN', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' });
    } catch { return iso; }
  }

  function timeAgo(iso) {
    if (!iso) return '';
    const diff = Math.floor((Date.now() - new Date(iso).getTime()) / 1000);
    if (diff < 60) return 'just now';
    if (diff < 3600) return Math.floor(diff / 60) + 'm ago';
    if (diff < 86400) return Math.floor(diff / 3600) + 'h ago';
    return Math.floor(diff / 86400) + 'd ago';
  }

  function categoryLabel(cat) {
    return String(cat || '').replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, c => c.toUpperCase());
  }

  function statusBadgeClass(status) {
    const s = String(status || '').toUpperCase();
    if (['ACTIVE', 'CRITICAL', 'HIGH_RISK', 'OVERDUE_ALERTED'].includes(s)) return 'badge-red';
    if (['RESOLVED', 'CHECKED_IN', 'SAFE', 'SAFE_SPOT', 'LOW', 'VERIFIED'].includes(s)) return 'badge-green';
    if (['RESPONDING', 'CAUTION', 'HIGH', 'MEDIUM', 'OPEN', 'REVIEWED'].includes(s)) return 'badge-amber';
    if (['MODERATE'].includes(s)) return 'badge-blue';
    return 'badge-slate';
  }

  return {
    CITY_PRESETS,
    getToken, getUser, setSession, clearSession, isLoggedIn, isAdmin, requireAuth,
    request, get, post, put, patch, del,
    toast, getSavedLocation, setSavedLocation,
    escapeHtml, formatDate, timeAgo, categoryLabel, statusBadgeClass
  };
})();
