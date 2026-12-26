/* Raksha v2 — Safety Tools: Web Audio Emergency Siren + Realistic Fake Call Simulator */
window.RakshaTools = (function () {
  let audioCtx = null;
  let sirenOsc = null;
  let sirenInterval = null;
  let sirenOn = false;
  let ringInterval = null;
  let callTimerInterval = null;
  let callSeconds = 0;

  function toggleSiren() {
    if (sirenOn) {
      stopSiren();
      return false;
    }
    try {
      audioCtx = audioCtx || new (window.AudioContext || window.webkitAudioContext)();
      const gain = audioCtx.createGain();
      gain.gain.value = 0.28;
      gain.connect(audioCtx.destination);

      sirenOsc = audioCtx.createOscillator();
      sirenOsc.type = 'sawtooth';
      sirenOsc.frequency.value = 680;
      sirenOsc.connect(gain);
      sirenOsc.start();

      let high = false;
      sirenInterval = setInterval(() => {
        if (!sirenOsc || !audioCtx) return;
        high = !high;
        sirenOsc.frequency.setTargetAtTime(high ? 1180 : 640, audioCtx.currentTime, 0.08);
      }, 420);

      sirenOn = true;
      updateSirenButtons();
      RakshaAPI.toast('Emergency siren ACTIVE. Tap again to stop.', 'warn', 4000);
      return true;
    } catch (e) {
      RakshaAPI.toast('Audio playback blocked by browser.', 'error');
      return false;
    }
  }

  function stopSiren() {
    if (sirenInterval) clearInterval(sirenInterval);
    if (sirenOsc) {
      try { sirenOsc.stop(); sirenOsc.disconnect(); } catch {}
    }
    sirenOsc = null;
    sirenInterval = null;
    sirenOn = false;
    updateSirenButtons();
  }

  function updateSirenButtons() {
    document.querySelectorAll('[data-siren-btn]').forEach(btn => {
      btn.classList.toggle('btn-danger', sirenOn);
      btn.classList.toggle('btn-ghost', !sirenOn);
      const label = btn.querySelector('.siren-label');
      if (label) label.textContent = sirenOn ? 'Stop Siren' : 'Siren';
    });
  }

  function ensureFakeCallDOM() {
    if (document.getElementById('fakeCallOverlay')) return;
    const div = document.createElement('div');
    div.id = 'fakeCallOverlay';
    div.className = 'fake-call-overlay';
    div.innerHTML = `
      <div>
        <div class="text-sm text-secondary" id="fcStatus">Incoming call...</div>
        <div style="font-size:2rem;font-weight:800;margin-top:6px" id="fcCaller">Mom</div>
        <div class="mono text-secondary mt-2" id="fcSubtitle">Mobile · +91 98110 44001</div>
      </div>
      <div>
        <div class="call-avatar" id="fcAvatar">M</div>
        <div class="mono text-secondary" id="fcTimer" style="min-height:24px;font-size:1.1rem"></div>
      </div>
      <div class="call-actions" id="fcActions">
        <div style="text-align:center">
          <button class="call-circle decline" id="fcDecline" title="Decline">✕</button>
          <div class="text-xs text-secondary mt-2">Decline</div>
        </div>
        <div style="text-align:center">
          <button class="call-circle accept" id="fcAccept" title="Accept">✆</button>
          <div class="text-xs text-secondary mt-2">Accept</div>
        </div>
      </div>
    `;
    document.body.appendChild(div);

    document.getElementById('fcDecline').addEventListener('click', endFakeCall);
    document.getElementById('fcAccept').addEventListener('click', acceptFakeCall);
  }

  function triggerFakeCall(callerName = 'Mom', phone = '+91 98110 44001', delaySeconds = 0) {
    ensureFakeCallDOM();
    const start = () => {
      document.getElementById('fcCaller').textContent = callerName;
      document.getElementById('fcSubtitle').textContent = 'Mobile · ' + phone;
      document.getElementById('fcAvatar').textContent = callerName.slice(0, 1).toUpperCase();
      document.getElementById('fcStatus').textContent = 'Incoming call...';
      document.getElementById('fcTimer').textContent = '';
      document.getElementById('fcAccept').parentElement.style.display = 'block';
      document.getElementById('fakeCallOverlay').classList.add('open');

      // Gentle synthetic ringtone pulse
      try {
        audioCtx = audioCtx || new (window.AudioContext || window.webkitAudioContext)();
        const beep = () => {
          const osc = audioCtx.createOscillator();
          const g = audioCtx.createGain();
          osc.type = 'sine';
          osc.frequency.value = 440;
          g.gain.value = 0.08;
          osc.connect(g); g.connect(audioCtx.destination);
          osc.start();
          setTimeout(() => { try { osc.stop(); } catch {} }, 450);
        };
        beep();
        ringInterval = setInterval(beep, 1800);
      } catch {}
    };

    if (delaySeconds > 0) {
      RakshaAPI.toast(`Fake call from ${callerName} scheduled in ${delaySeconds}s.`, 'info');
      setTimeout(start, delaySeconds * 1000);
    } else {
      start();
    }
  }

  function acceptFakeCall() {
    if (ringInterval) { clearInterval(ringInterval); ringInterval = null; }
    document.getElementById('fcStatus').textContent = 'Connected · Secure Escape Call';
    document.getElementById('fcAccept').parentElement.style.display = 'none';
    callSeconds = 0;
    document.getElementById('fcTimer').textContent = '00:00';
    callTimerInterval = setInterval(() => {
      callSeconds++;
      const m = String(Math.floor(callSeconds / 60)).padStart(2, '0');
      const s = String(callSeconds % 60).padStart(2, '0');
      document.getElementById('fcTimer').textContent = `${m}:${s}`;
    }, 1000);
  }

  function endFakeCall() {
    if (ringInterval) { clearInterval(ringInterval); ringInterval = null; }
    if (callTimerInterval) { clearInterval(callTimerInterval); callTimerInterval = null; }
    const overlay = document.getElementById('fakeCallOverlay');
    if (overlay) overlay.classList.remove('open');
  }

  return { toggleSiren, stopSiren, triggerFakeCall, endFakeCall, isSirenOn: () => sirenOn };
})();
