
(() => {
  const btn = document.getElementById('btn-show-highscore');
  if (!btn) return;

  // Optionnel: <meta name="api-base" content="http://localhost:8080">
  const API_BASE = document.querySelector('meta[name="api-base"]')?.content || '';

  const fmtMs = (ms) => {
    if (ms == null) ms = 0;
    const s = Math.floor(ms / 1000);
    const m = Math.floor(s / 60);
    return `${String(m).padStart(2,'0')}min ${String(s%60).padStart(2,'0')}s ${String(ms%1000).padStart(3,'0')}ms`;
  };

  btn.addEventListener('click', async () => {
    const gameId = document.body.dataset.gameId
                || localStorage.getItem('gameId')
                || new URLSearchParams(location.search).get('gameId');

    if (!gameId) {
      alert('No game selected yet. Join or create a game first.');
      return;
    }

    const tbody = document.getElementById('highscore-body');
    tbody.innerHTML = `<tr><td colspan="4" class="text-center text-muted">Loading…</td></tr>`;

    try {
      const res = await fetch(`${API_BASE}/api/games/${encodeURIComponent(gameId)}/highscore`);
      if (!res.ok) throw new Error(await res.text());
      const rows = await res.json();

      tbody.innerHTML = '';
      rows.forEach((r, i) => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
          <td>${i + 1}</td>
          <td>${r.username ?? '-'}</td>
          <td>${r.round ?? 0}</td>
          <td><strong>${fmtMs(r.totalMoveMs)}</strong></td>
        `;
        tbody.appendChild(tr);
      });

      if (rows.length === 0) {
        tbody.innerHTML = `<tr><td colspan="4" class="text-center text-muted">No scores yet</td></tr>`;
      }
    } catch (e) {
      console.error(e);
      tbody.innerHTML = `<tr><td colspan="4" class="text-center text-danger">Failed to load highscore</td></tr>`;
    }

    // Open modal
    const modalEl = document.getElementById('highscoreModal');
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  });
})();
