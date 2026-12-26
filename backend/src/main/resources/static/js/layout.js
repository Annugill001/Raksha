/* Raksha v2 — Shared App Shell (Sidebar, Mobile Nav, Topbar) */
window.RakshaLayout = (function () {
  const ICONS = {
    shield: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>',
    home: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 10.5 12 3l9 7.5"/><path d="M5 10v10h14V10"/></svg>',
    map: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6"/><line x1="8" y1="2" x2="8" y2="18"/><line x1="16" y1="6" x2="16" y2="22"/></svg>',
    clock: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>',
    users: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>',
    phone: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z"/></svg>',
    user: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>',
    chart: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="20" x2="18" y2="10"/><line x1="12" y1="20" x2="12" y2="4"/><line x1="6" y1="20" x2="6" y2="14"/></svg>',
    siren: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M7 18v-6a5 5 0 1 1 10 0v6"/><path d="M5 21h14"/><path d="M12 2v2"/><path d="M4.2 4.2l1.4 1.4"/><path d="M19.8 4.2l-1.4 1.4"/></svg>',
    logout: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/></svg>'
  };

  function init(pageKey, pageTitle) {
    const user = RakshaAPI.getUser();
    const isAdmin = RakshaAPI.isAdmin();

    const sidebarEl = document.getElementById('appSidebar');
    if (sidebarEl) {
      sidebarEl.innerHTML = `
        <a href="/index.html" class="brand">
          <div class="brand-mark">${ICONS.shield}</div>
          <div>
            <div class="brand-title">RAKSHA</div>
            <div class="brand-sub">Safety Command</div>
          </div>
        </a>
        <div class="nav-group">
          <div class="nav-section-label">Protection</div>
          <a href="/index.html" class="nav-item ${pageKey === 'hub' ? 'active' : ''}">${ICONS.home} Safety Hub</a>
          <a href="/map.html" class="nav-item ${pageKey === 'map' ? 'active' : ''}">${ICONS.map} Live Safety Map</a>
          <a href="/safewalk.html" class="nav-item ${pageKey === 'safewalk' ? 'active' : ''}">${ICONS.clock} Safe Walk Timer</a>
          <div class="nav-section-label">Contacts & Data</div>
          <a href="/contacts.html" class="nav-item ${pageKey === 'contacts' ? 'active' : ''}">${ICONS.users} Guardians & History</a>
          <a href="/directory.html" class="nav-item ${pageKey === 'directory' ? 'active' : ''}">${ICONS.phone} Directory & Helplines</a>
          <div class="nav-section-label">Account</div>
          <a href="/profile.html" class="nav-item ${pageKey === 'profile' ? 'active' : ''}">${ICONS.user} Medical Profile</a>
          ${isAdmin ? `<a href="/admin.html" class="nav-item ${pageKey === 'admin' ? 'active' : ''}">${ICONS.chart} Admin Analytics <span class="badge badge-red" style="margin-left:auto;font-size:0.6rem">ADM</span></a>` : ''}
        </div>
        <div class="sidebar-footer">
          ${user ? `
            <div class="user-mini">
              <div class="avatar ${isAdmin ? 'admin' : ''}">${RakshaAPI.escapeHtml(user.avatarInitials || 'RK')}</div>
              <div class="user-mini-meta">
                <div class="user-mini-name">${RakshaAPI.escapeHtml(user.fullName)}</div>
                <div class="user-mini-role">${RakshaAPI.escapeHtml(user.city || 'India')} · ${user.role}</div>
              </div>
              <button class="btn btn-ghost btn-sm" id="btnLogout" title="Sign Out" style="padding:6px">${ICONS.logout}</button>
            </div>
          ` : `
            <a href="/login.html" class="btn btn-primary btn-block">Sign In / Sign Up</a>
          `}
          <div class="made-by">
            Made with <span class="heart" aria-hidden="true">♥</span> by <a href="https://github.com/Annugill001" target="_blank" rel="noopener">Annu Gill</a>
          </div>
        </div>
      `;
    }

    const pageMain = document.querySelector('.page-content');
    if (pageMain && !document.getElementById('rakshaCreditFooter')) {
      const f = document.createElement('footer');
      f.id = 'rakshaCreditFooter';
      f.className = 'made-by made-by-footer';
      f.innerHTML = 'Made with <span class="heart" aria-hidden="true">♥</span> by <a href="https://github.com/Annugill001" target="_blank" rel="noopener">Annu Gill</a> · Raksha Safety Platform';
      pageMain.appendChild(f);
    }

    const topbarEl = document.getElementById('appTopbar');
    if (topbarEl) {
      topbarEl.innerHTML = `
        <div class="topbar-title-group flex items-center gap-2">
          <a href="/index.html" class="brand-mark mobile-only-mark" style="width:30px;height:30px;border-radius:9px;display:none" aria-label="Raksha">${ICONS.shield}</a>
          <h1>${RakshaAPI.escapeHtml(pageTitle)}</h1>
        </div>
        <div class="topbar-actions">
          <button class="btn btn-ghost btn-sm hide-mobile" id="btnInstallApp" title="Install Raksha as an App">
            ⬇ Install App
          </button>
          <span class="badge badge-green hide-mobile" id="dbStatusBadge">● DB Online</span>
          <button class="btn btn-ghost btn-sm" data-siren-btn onclick="RakshaTools.toggleSiren()">
            ${ICONS.siren} <span class="siren-label">Siren</span>
          </button>
          <button class="btn btn-ghost btn-sm hide-mobile" onclick="RakshaTools.triggerFakeCall('Mom', '+91 98110 44001', 0)">
            ${ICONS.phone} Fake Call
          </button>
          ${user ? `
            <a href="/profile.html" class="btn btn-ghost btn-sm" title="Medical Profile">${RakshaAPI.escapeHtml(user.bloodGroup || 'ID')}</a>
            <button type="button" class="btn btn-ghost btn-sm" id="btnLogoutTop" title="Sign Out" aria-label="Sign Out" style="padding:6px 8px;color:var(--crimson)">${ICONS.logout}</button>
          ` : `<a href="/login.html" class="btn btn-primary btn-sm">Login</a>`}
        </div>
      `;
    }

    const mobileEl = document.getElementById('appMobileNav');
    if (mobileEl) {
      mobileEl.innerHTML = `
        <a href="/index.html" class="${pageKey === 'hub' ? 'active' : ''}">${ICONS.home}<span>Hub</span></a>
        <a href="/map.html" class="${pageKey === 'map' ? 'active' : ''}">${ICONS.map}<span>Map</span></a>
        <a href="/safewalk.html" class="${pageKey === 'safewalk' ? 'active' : ''}">${ICONS.clock}<span>Walk</span></a>
        <a href="/contacts.html" class="${pageKey === 'contacts' ? 'active' : ''}">${ICONS.users}<span>Vault</span></a>
        <a href="/directory.html" class="${pageKey === 'directory' ? 'active' : ''}">${ICONS.phone}<span>Help</span></a>
      `;
    }

    const handleLogout = () => {
      RakshaAPI.clearSession();
      window.location.href = '/login.html';
    };
    const logoutBtn = document.getElementById('btnLogout');
    if (logoutBtn) logoutBtn.addEventListener('click', handleLogout);
    const logoutTopBtn = document.getElementById('btnLogoutTop');
    if (logoutTopBtn) logoutTopBtn.addEventListener('click', handleLogout);

    // Register Service Worker for installable PWA (Android, iOS, Mac, Windows)
    if ('serviceWorker' in navigator) {
      navigator.serviceWorker.register('/sw.js').catch(() => {});
    }

    // Hide Install button if already running as installed standalone app
    const isStandalone = window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true;
    const installBtn = document.getElementById('btnInstallApp');
    if (installBtn && isStandalone) {
      installBtn.classList.add('hidden');
    }

    let deferredPrompt = null;
    window.addEventListener('beforeinstallprompt', (e) => {
      e.preventDefault();
      deferredPrompt = e;
      if (installBtn) {
        installBtn.classList.remove('hide-mobile');
        installBtn.classList.remove('hidden');
      }
    });

    if (installBtn) {
      installBtn.addEventListener('click', async () => {
        if (deferredPrompt) {
          deferredPrompt.prompt();
          const { outcome } = await deferredPrompt.userChoice;
          if (outcome === 'accepted') {
            RakshaAPI.toast('Raksha installed as an app!', 'success');
            installBtn.classList.add('hidden');
          }
          deferredPrompt = null;
        } else {
          const ua = navigator.userAgent || '';
          const isIos = /iPhone|iPad|iPod/i.test(ua);
          const isMac = /Macintosh/i.test(ua);
          const tip = isIos
            ? 'On iPhone/iPad: tap Share (↑) → Add to Home Screen.'
            : (isMac
              ? 'On Mac: Safari → File → Add to Dock, or Chrome → Install icon in address bar.'
              : 'On Android/Desktop: open browser menu (⋮) → Install App / Add to Home Screen.');
          RakshaAPI.toast(tip, 'info', 6000);
        }
      });
    }

    // Ping DB health silently to show live record count tooltip
    RakshaAPI.get('/api/health').then(h => {
      const b = document.getElementById('dbStatusBadge');
      if (b && h) {
        b.textContent = `● ${h.totalRecords} DB Records`;
        b.title = h.database;
      }
    }).catch(() => {});
  }

  return { init, ICONS };
})();
