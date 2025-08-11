
(() => {
  const form = document.getElementById('login-form');
  if (!form) return;

  const api = (path, init={}) =>
    fetch(path, { headers: { 'Content-Type':'application/json' }, credentials: 'include', ...init });

  // Function to show lobby content when logged in
  const showLobbyContent = () => {
    // Show all action buttons
    document.getElementById('btn-refresh')?.setAttribute('style', '');
    document.getElementById('btn-start')?.setAttribute('style', '');
    document.getElementById('btn-show-highscore')?.setAttribute('style', '');
    document.getElementById('btn-open-controller')?.setAttribute('style', '');
    document.getElementById('btn-logout')?.setAttribute('style', '');
    
    // Update lobby table to show loading
    const lobbyBody = document.getElementById('lobby-body');
    if (lobbyBody) {
      lobbyBody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">Loading…</td></tr>';
    }
    
    // Force refresh of the lobby table
    const evt = new Event('click');
    document.getElementById('btn-refresh')?.dispatchEvent(evt);
  };

  // Function to hide lobby content when logged out
  const hideLobbyContent = () => {
    // Hide all action buttons
    document.getElementById('btn-refresh')?.setAttribute('style', 'display:none');
    document.getElementById('btn-start')?.setAttribute('style', 'display:none');
    document.getElementById('btn-show-highscore')?.setAttribute('style', 'display:none');
    document.getElementById('btn-open-controller')?.setAttribute('style', 'display:none');
    document.getElementById('btn-logout')?.setAttribute('style', 'display:none');
    
    // Update lobby table to show login message
    const lobbyBody = document.getElementById('lobby-body');
    if (lobbyBody) {
      lobbyBody.innerHTML = '<tr><td colspan="5" class="text-center text-muted">Please login to see the game lobby</td></tr>';
    }
    
    // Clear game meta info
    document.getElementById('game-id')?.textContent = '';
    document.getElementById('game-status')?.textContent = '';
    document.getElementById('current-round')?.textContent = '';
  };

  // Check if user is already logged in on page load
  const checkExistingSession = async () => {
    const gameId = document.body.dataset.gameId || localStorage.getItem('gameId');
    const userId = document.body.dataset.userId || localStorage.getItem('userId');
    
    if (gameId && userId) {
      // User is already logged in, show lobby content
      showLobbyContent();
    } else {
      // User is not logged in, hide lobby content
      hideLobbyContent();
    }
  };

  // Call this function on page load
  checkExistingSession();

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

    // 6) Show lobby content (both sections remain visible)
    showLobbyContent();
    
    // 7) Clear the form
    form.reset();
  });

  // Add logout functionality
  const logoutBtn = document.getElementById('btn-logout');
  if (logoutBtn) {
    logoutBtn.addEventListener('click', () => {
      // Clear stored data
      localStorage.removeItem('gameId');
      localStorage.removeItem('userId');
      document.body.removeAttribute('data-game-id');
      document.body.removeAttribute('data-user-id');
      
      // Hide lobby content
      hideLobbyContent();
      
      // Clear the login form
      form.reset();
    });
  }

  // Add Start Game functionality - opens web controller
  const startGameBtn = document.getElementById('btn-start');
  if (startGameBtn) {
    startGameBtn.addEventListener('click', () => {
      const gameId = document.body.dataset.gameId || localStorage.getItem('gameId');
      const userId = document.body.dataset.userId || localStorage.getItem('userId');
      
      if (gameId && userId) {
        const controllerId = `web-${Math.random().toString(36).slice(2,8)}`;
        window.open(`controller/controller.html?gameId=${encodeURIComponent(gameId)}&userId=${encodeURIComponent(userId)}&controllerId=${encodeURIComponent(controllerId)}`,
                    '_blank', 'width=520,height=720');
      } else {
        alert('Please login first to start the game');
      }
    });
  }
})();


