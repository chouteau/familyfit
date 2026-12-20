window.heavyFit = (() => {
  window.addEventListener('hashchange', () => {
    if (window.location.pathname === '/login' && new URLSearchParams(window.location.hash.slice(1)).has('secret')) window.location.reload();
  });
  const headers = { 'X-FamilyFit-Request': '1', 'Content-Type': 'application/json' };
  let timer;
  let currentCode = '';
  const status = message => { const element = document.getElementById('login-status'); if (element) element.textContent = message; };
  const stop = () => { clearTimeout(timer); timer = undefined; };
  function takeLinkSecret() { const secret = new URLSearchParams(window.location.hash.slice(1)).get("secret"); if (secret) window.history.replaceState(null, "", window.location.pathname + window.location.search); return secret; }
  async function start(linkSecret) {
    stop();
    const qr = document.getElementById('login-qr');
    if (!qr) return;
    status('Préparation d’un nouveau code…');
    try {
      const response = await fetch('/api/v1/auth/browser/challenges', { method: 'POST', headers, credentials: 'same-origin', body: JSON.stringify({ linkSecret }) });
      if (!response.ok) throw new Error(response.status === 429 ? 'Trop de demandes. Réessaie dans une minute.' : 'Ce lien est expiré ou indisponible. Demande un nouveau lien à l’administrateur.');
      const data = await response.json();
      currentCode = data.code;
      qr.innerHTML = data.qrSvg;
      document.getElementById('login-code').textContent = `${currentCode.slice(0, 5)} ${currentCode.slice(5)}`;
      status('Confirme dans ton application avant ' + new Date(data.expiresAtUtc).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' }) + '.');
      const deadline = new Date(data.expiresAtUtc).getTime();
      let failures = 0;
      async function poll() {
        if (!document.querySelector('[data-login]')) return;
        if (Date.now() >= deadline) { status('Ce lien a expiré. Demande un nouveau lien à l’administrateur.'); return; }
        try {
          const answer = await fetch('/api/v1/auth/browser/consume', { method: 'POST', headers, credentials: 'same-origin' });
          if (!answer.ok) throw new Error('Connexion interrompue.');
          const result = await answer.json();
          failures = 0;
          if (result.state === 'approved') { status('Connexion confirmée. Bienvenue !'); window.location.replace('/'); return; }
          if (result.state === 'expired') { status('Ce lien n’est plus valide. Demande un nouveau lien à l’administrateur.'); return; }
        } catch {
          failures++;
          status('Le réseau est indisponible. Nouvelle tentative en cours…');
        }
        timer = setTimeout(poll, Math.min(10000, 2000 * (failures + 1)));
      }
      timer = setTimeout(poll, 2000);
    } catch (error) { status(error.message); }
  }
  async function copy() {
    if (!currentCode) return;
    try { await navigator.clipboard.writeText(currentCode); status('Code copié. Saisis-le dans ton application HeavyFit.'); }
    catch { status('Saisis les dix caractères du code dans ton application.'); }
  }
  async function logout() {
    const response = await fetch('/api/v1/auth/logout', { method: 'POST', headers, credentials: 'same-origin' });
    if (response.ok || response.status === 401) window.location.replace('/login');
  }
  async function copyText(text) { try { await navigator.clipboard.writeText(text); return true; } catch { return false; } }
  document.addEventListener('submit', async event => {
    const form = event.target;
    if (form.id !== 'admin-login') return;
    event.preventDefault();
    const button = form.querySelector('button');
    if (button.disabled) return;
    const input = form.querySelector('#admin-code');
    const error = form.querySelector('#bootstrap-error');
    const code = input.value.trim();
    input.value = '';
    error.textContent = '';
    button.disabled = true;
    try {
      const response = await fetch('/api/v1/auth/bootstrap', {
        method: 'POST', headers, credentials: 'same-origin', redirect: 'error', body: JSON.stringify({ code })
      });
      if (response.ok) { window.location.replace('/'); return; }
      error.textContent = response.status === 429 ? 'Trop de tentatives. Réessaie dans une minute.'
        : response.status === 403 ? 'Code de connexion incorrect ou indisponible.'
        : 'Connexion indisponible. Réessaie plus tard.';
    } catch {
      error.textContent = 'Le réseau est indisponible. Vérifie ta connexion puis réessaie.';
    }
    button.disabled = false;
    input.focus();
  });
  return { login: { start, stop, copy, takeLinkSecret }, logout, copyText, revealElement: element => element?.scrollIntoView({ block: 'center' }) };
})();
