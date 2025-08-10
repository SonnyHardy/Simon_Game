
(() => {
  const form = document.getElementById('login-form');
  if (!form) return;

  const api = (path, init={}) =>
    fetch(path, { headers: { 'Content-Type':'application/json' }, credentials: 'include', ...init });

  form.addEventListener('submit', async (e) => {
    e.preventDefault();

    const username   = document.getElementById('username').value.trim();
    const email      = document.getElementById('email').value.trim();
    const controller = document.getElementById('controller').value;

    // Register or login to backend to get httpOnly cookies (JWT)
    const password = document.getElementById('password').value;
    // Try login first by username or email
    let userId;
    {
      const loginRes = await api('/api/auth/login', { method:'POST', body: JSON.stringify({ identifier: username || email, password }) });
      if (loginRes.ok) {
        const payload = await loginRes.json();
        userId = payload.userId;
      } else {
        // if login fails, attempt registration then login
        const regRes = await api('/api/auth/register', { method:'POST', body: JSON.stringify({ username, email, password }) });
        if (!regRes.ok) { alert(await regRes.text()); return; }
        const loginRes2 = await api('/api/auth/login', { method:'POST', body: JSON.stringify({ identifier: username || email, password }) });
        if (!loginRes2.ok) { alert(await loginRes2.text()); return; }
        const payload2 = await loginRes2.json();
        userId = payload2.userId;
      }
    }

    // 2) Resolve / create gameId
    let gameId = document.body.dataset.gameId || localStorage.getItem('gameId');
    if (!gameId) {
      // Create a game with this user as host
      const createRes = await api('/api/games', { method:'POST', body: JSON.stringify({ type: 'MULTIPLAYER', hostId: userId })});
      if (!createRes.ok) { alert(await createRes.text()); return; }
      const payload = await createRes.json();
      gameId = payload.gameId;
    }

    // 3) Join the game
    const joinRes = await api('/api/game-players/join', {
      method: 'POST',
      body: JSON.stringify({ gameId, userId, username })
    });
    if (!joinRes.ok) { alert(await joinRes.text()); return; }

    // 4) Save + expose in DOM
    document.body.dataset.gameId = gameId;
    document.body.dataset.userId = userId;
    localStorage.setItem('gameId', gameId);
    localStorage.setItem('userId', userId);

    // 5) Optional: if controller set to "web", open controller popup right away
    if (controller === 'web') {
      const controllerId = `web-${Math.random().toString(36).slice(2,8)}`;
      window.open(`controller/controller.html?gameId=${encodeURIComponent(gameId)}&userId=${encodeURIComponent(userId)}&controllerId=${encodeURIComponent(controllerId)}`,
                  '_blank','width=520,height=720');
    }

    // 6) Show lobby, hide login
    document.getElementById('login-section')?.setAttribute('style','display:none');
    document.getElementById('lobby-section')?.setAttribute('style','');

    // 7) Force refresh of the lobby table
    const evt = new Event('click');
    document.getElementById('btn-refresh')?.dispatchEvent(evt);
  });
})();


