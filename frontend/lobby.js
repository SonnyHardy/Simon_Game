
(() => {
  const qs = new URLSearchParams(window.location.search);
  const gameId = document.body.dataset.gameId || localStorage.getItem('gameId') || qs.get('gameId');
  const userId = document.body.dataset.userId || localStorage.getItem('userId') || qs.get('userId');

  const $gid   = document.getElementById('game-id');
  const $gstat = document.getElementById('game-status');
  const $round = document.getElementById('current-round');
  const $tbody = document.getElementById('lobby-body');
  const $btnRefresh = document.getElementById('btn-refresh');
  const $btnStart = document.getElementById('btn-start');
  const $btnOpen = document.getElementById('btn-open-controller');

  if ($gid) $gid.textContent = gameId ? `Game: ${gameId}` : 'Game: (none)';

  const api = (path, init={}) =>
    fetch(path, { headers: { 'Content-Type':'application/json' }, credentials: 'same-origin', ...init });

  const fmtMs = (ms) => {
    if (!ms && ms !== 0) return '00m 00s 000ms';
    const s = Math.floor(ms/1000), m = Math.floor(s/60);
    return `${String(m).padStart(2,'0')}m ${String(s%60).padStart(2,'0')}s ${String(ms%1000).padStart(3,'0')}ms`;
  };

  async function loadLobby() {
    if (!gameId) return null;
    const res = await api(`/api/games/${gameId}/lobby`);
    if (!res.ok) throw new Error(await res.text());
    return res.json();
  }

  function renderLobby(lobby) {
    if (!$gstat || !$round || !$tbody) return;
    $gstat.textContent = lobby?.status || 'UNKNOWN';
    $gstat.className = 'badge ' + (
      lobby?.status === 'IN_PROGRESS' ? 'bg-primary' :
      lobby?.status === 'FINISHED' ? 'bg-success' : 'bg-secondary'
    );
    $round.textContent = `Round: ${lobby?.currentRound ?? 0}`;

    $tbody.innerHTML = '';
    (lobby?.players || []).forEach((p, i) => {
      const ready = String(p.status || '').toLowerCase() === 'ready';
      const tr = document.createElement('tr');
      tr.innerHTML = `
        <td>${i+1}</td>
        <td>${p.username ?? p.user_id ?? p.userId}</td>
        <td>${p.controller_id ?? p.controllerId ?? ''}</td>
        <td><span class="badge ${ready?'bg-success':'bg-danger'}">${ready?'ready':'not ready'}</span></td>
        <td>${fmtMs(p.total_move_ms ?? p.totalMoveMs)}</td>
      `;
      $tbody.appendChild(tr);
    });
    if (($tbody.children.length) === 0) {
      $tbody.innerHTML = `<tr><td colspan="5" class="text-center text-muted">No players yet</td></tr>`;
    }
  }

  async function refresh() {
    try { renderLobby(await loadLobby()); }
    catch (e) {
      console.error(e);
      if ($tbody) $tbody.innerHTML = `<tr><td colspan="5" class="text-center text-danger">Failed to load lobby</td></tr>`;
    }
  }

  // Buttons
  $btnRefresh?.addEventListener('click', refresh);
  $btnStart?.addEventListener('click', async () => {
    if (!gameId) return;
    const res = await api(`/api/games/${gameId}/start`, { method: 'POST' });
    if (!res.ok) { alert(await res.text()); return; }
    refresh();
  });
  $btnOpen?.addEventListener('click', () => {
    if (!gameId || !userId) {
      alert('Missing gameId/userId. Join the game first.');
      return;
    }
    const controllerId = `web-${Math.random().toString(36).slice(2,8)}`;
    const url = `controller/controller.html?gameId=${encodeURIComponent(gameId)}&userId=${encodeURIComponent(userId)}&controllerId=${encodeURIComponent(controllerId)}`;
    window.open(url, '_blank', 'width=520,height=720');
  });

  // initial + poll
  refresh();
  setInterval(refresh, 2000);
})();
