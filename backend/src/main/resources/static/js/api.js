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
    'Jaipur': { lat: 26.9124, lng: 75.8195 },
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

  function haversineKm(lat1, lng1, lat2, lng2) {
    const R = 6371;
    const toRad = d => (d * Math.PI) / 180;
    const dLat = toRad(lat2 - lat1);
    const dLng = toRad(lng2 - lng1);
    const a = Math.sin(dLat / 2) ** 2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2;
    return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  }

  function formatDistance(km) {
    if (km == null || Number.isNaN(Number(km))) return '—';
    const v = Number(km);
    if (v < 0.05) return '< 50 m';
    if (v < 1) return `${Math.round(v * 1000)} m`;
    return `${v.toFixed(v < 10 ? 2 : 1)} km`;
  }

  const _geoCache = new Map();
  const _osmCache = new Map();

  async function fetchWithTimeout(url, timeoutMs = 8000) {
    const ctrl = new AbortController();
    const timer = setTimeout(() => ctrl.abort(), timeoutMs);
    try {
      const res = await fetch(url, { signal: ctrl.signal, headers: { 'Accept': 'application/json' } });
      if (!res.ok) throw new Error('HTTP ' + res.status);
      return await res.json();
    } finally {
      clearTimeout(timer);
    }
  }

  async function reverseGeocode(lat, lng) {
    const key = `${Number(lat).toFixed(3)},${Number(lng).toFixed(3)}`;
    if (_geoCache.has(key)) return _geoCache.get(key);
    try {
      const data = await fetchWithTimeout(
        `https://nominatim.openstreetmap.org/reverse?format=json&zoom=16&addressdetails=1&lat=${lat}&lon=${lng}`,
        6500
      );
      const a = (data && data.address) || {};
      const locality = a.neighbourhood || a.suburb || a.road || a.quarter || a.residential || a.village || a.town || '';
      const city = a.city || a.town || a.state_district || a.county || a.state || '';
      const label = [locality, city].filter(Boolean).join(', ') || (data && data.display_name ? data.display_name.split(',').slice(0, 2).join(', ') : `${Number(lat).toFixed(4)}, ${Number(lng).toFixed(4)}`);
      const info = { label, locality, city, state: a.state || '', fullAddress: (data && data.display_name) || label };
      _geoCache.set(key, info);
      return info;
    } catch {
      return { label: `${Number(lat).toFixed(4)}, ${Number(lng).toFixed(4)}`, locality: '', city: '', state: '', fullAddress: '' };
    }
  }

  async function fetchLiveNearbyEmergency(lat, lng, radiusMeters = 5000) {
    const key = `${Number(lat).toFixed(3)},${Number(lng).toFixed(3)},${radiusMeters}`;
    if (_osmCache.has(key)) return _osmCache.get(key);

    const query = `[out:json][timeout:12];(nwr(around:${radiusMeters},${lat},${lng})["amenity"="police"];nwr(around:${radiusMeters},${lat},${lng})["amenity"="hospital"];);out center tags 40;`;
    const endpoints = [
      'https://overpass-api.de/api/interpreter?data=',
      'https://overpass.kumi.systems/api/interpreter?data='
    ];

    for (const ep of endpoints) {
      try {
        const data = await fetchWithTimeout(ep + encodeURIComponent(query), 9000);
        const els = (data && data.elements) || [];
        const mapItem = (e, kind) => {
          const elLat = e.lat != null ? e.lat : (e.center && e.center.lat);
          const elLng = e.lon != null ? e.lon : (e.center && e.center.lon);
          if (elLat == null || elLng == null) return null;
          const t = e.tags || {};
          const rawName = t['name:en'] || t.name || t.operator || (kind === 'police' ? 'Local Police Station' : 'Local Hospital');
          const addrParts = [t['addr:street'], t['addr:suburb'] || t['addr:neighbourhood'], t['addr:city']].filter(Boolean);
          const phone = t.phone || t['contact:phone'] || t['emergency:phone'] || (kind === 'police' ? '112' : '108');
          const km = haversineKm(lat, lng, elLat, elLng);
          return {
            name: rawName,
            type: kind === 'police' ? 'POLICE_STATION' : 'HOSPITAL',
            address: addrParts.join(', ') || t['addr:full'] || 'OpenStreetMap verified location',
            phone,
            latitude: elLat,
            longitude: elLng,
            distanceKm: km,
            source: 'osm'
          };
        };

        const police = els.filter(e => e.tags && e.tags.amenity === 'police')
          .map(e => mapItem(e, 'police')).filter(Boolean)
          .sort((a, b) => a.distanceKm - b.distanceKm);
        const hospitals = els.filter(e => e.tags && e.tags.amenity === 'hospital')
          .map(e => mapItem(e, 'hospital')).filter(Boolean)
          .sort((a, b) => a.distanceKm - b.distanceKm);

        const result = { police, hospitals, source: 'osm' };
        _osmCache.set(key, result);
        return result;
      } catch {
        // try next mirror
      }
    }
    return { police: [], hospitals: [], source: 'fallback' };
  }

  function detectLiveLocation({ highAccuracy = true, timeout = 12000 } = {}) {
    return new Promise((resolve, reject) => {
      if (!navigator.geolocation) {
        reject(new Error('Geolocation not supported in this browser.'));
        return;
      }
      navigator.geolocation.getCurrentPosition(
        async (pos) => {
          const lat = pos.coords.latitude;
          const lng = pos.coords.longitude;
          const accuracy = pos.coords.accuracy;
          const geo = await reverseGeocode(lat, lng);
          const loc = {
            lat, lng, accuracy,
            city: geo.city || geo.label || 'Live GPS',
            label: geo.label,
            locality: geo.locality,
            source: 'gps',
            ts: Date.now()
          };
          localStorage.setItem(LOC_KEY, JSON.stringify(loc));
          resolve(loc);
        },
        (err) => reject(err),
        { enableHighAccuracy: highAccuracy, maximumAge: 15000, timeout }
      );
    });
  }

  return {
    CITY_PRESETS,
    getToken, getUser, setSession, clearSession, isLoggedIn, isAdmin, requireAuth,
    request, get, post, put, patch, del,
    toast, getSavedLocation, setSavedLocation,
    haversineKm, formatDistance, reverseGeocode, fetchLiveNearbyEmergency, detectLiveLocation,
    escapeHtml, formatDate, timeAgo, categoryLabel, statusBadgeClass
  };
})();
