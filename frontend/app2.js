// Mock data for demonstration
let players = [];
let playerCounter = 0;

// Highscore mock data
const highscoreData = [
  { rank: 1, name: "Alice", round: 15, totalTime: "2:34" },
  { rank: 2, name: "Bob", round: 12, totalTime: "3:12" },
  { rank: 3, name: "Charlie", round: 10, totalTime: "2:58" },
  { rank: 4, name: "Diana", round: 9, totalTime: "4:22" },
  { rank: 5, name: "Eve", round: 8, totalTime: "3:45" }
];

// DOM elements
const loginForm = document.getElementById('login-form');
const registerBtn = document.getElementById('register-btn');
const registerModal = document.getElementById('register-modal');
const registerForm = document.getElementById('register-form');
const showHighscoreBtn = document.getElementById('show-highscore-btn');
const highscoreModal = document.getElementById('highscore-modal');
const startGameBtn = document.getElementById('start-game-btn');
const lobbyTableBody = document.getElementById('lobby-table-body');
const highscoreTableBody = document.getElementById('highscore-table-body');
const alertModal = document.getElementById('alert-modal');
const alertModalTitle = document.getElementById('alert-modal-title');
const alertModalMessage = document.getElementById('alert-modal-message');

// Initialize the application
document.addEventListener('DOMContentLoaded', function() {
  setupEventListeners();
  populateHighscoreTable();
});

// Event listeners setup
function setupEventListeners() {
  // Login form submission
  loginForm.addEventListener('submit', handleLoginSubmit);

  // Register button click
  registerBtn.addEventListener('click', () => {
    registerModal.showModal();
  });

  // Register form submission
  registerForm.addEventListener('submit', handleRegisterSubmit);

  // Show highscore button click
  showHighscoreBtn.addEventListener('click', () => {
    highscoreModal.showModal();
  });

  // Start game button click
  startGameBtn.addEventListener('click', handleStartGame);
}

// Handle login form submission
async function handleLoginSubmit(event) {
  event.preventDefault();

  const username = document.getElementById('username').value.trim();
  const password = document.getElementById('password').value;
  const controllerId = document.getElementById('controller-select').value;

  // Client-side validation
  if (!username || !password) {
    showModal('Please enter both username and password', 'Error', 'error');
    return;
  }

  // Check if username already exists in the Game Lobby
  const existingPlayer = players.find(player => player.name === username);
  if (existingPlayer) {
    showModal(`Player "${username}" is already in the lobby!`, 'Player Already Exists', 'warning');
    return;
  }

  // Get the submit button to show loading state
  const submitBtn = loginForm.querySelector('button[type="submit"]');
  const originalBtnText = submitBtn.textContent;

  try {
    // Show loading state
    submitBtn.disabled = true;
    submitBtn.textContent = 'Adding player...';
    submitBtn.classList.add('loading');

    // Prepare player data for API
    const playerData = {
      username: username,
      password: password,
      controllerId: controllerId
    };

    // Make API call to add player to lobby
    const result = await api.post('/api/games/addPlayer', playerData);

    if (result.error) {
      // Handle API error
      showModal(result.error, 'Login Failed', 'error');
    } else {
      // Success - add player to local list for UI update
      const responseData = result.data;

      // Extract status from API response (default to 'waiting' if not provided)
      const playerStatus = responseData.status || 'NOT_READY';

      addPlayerToLobby(
        responseData.username || username, 
        responseData.controllerId || controllerId,
        responseData.userId,
        responseData.playerOrder,
        playerStatus
      );

      // Clear form
      loginForm.reset();

      // Show success message
      showNotification('Player added to lobby successfully!', 'success');

      console.log('Player added:', responseData);
    }

  } catch (error) {
    // Handle unexpected errors
    console.error('Add player error:', error);
    showModal('An unexpected error occurred. Please try again.', 'Error', 'error');
  } finally {
    // Reset button state
    submitBtn.disabled = false;
    submitBtn.textContent = originalBtnText;
    submitBtn.classList.remove('loading');
  }
}

// Handle register form submission
async function handleRegisterSubmit(event) {
  event.preventDefault();

  const username = document.getElementById('register-username').value.trim();
  const email = document.getElementById('register-email').value.trim();
  const password = document.getElementById('register-password').value;
  const repeatPassword = document.getElementById('register-repeat-password').value;

  // Client-side validation
  if (!username || !email || !password || !repeatPassword) {
    showModal('Please fill all fields', 'Error', 'error');
    return;
  }

  // Check if passwords match
  if (password !== repeatPassword) {
    showModal('Passwords do not match', 'Error', 'error');
    return;
  }

  // Simple email validation
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  if (!emailRegex.test(email)) {
    showModal('Please enter a valid email address', 'Error', 'error');
    return;
  }

  // Get the submit button to show loading state
  const submitBtn = registerForm.querySelector('button[type="submit"]');
  const originalBtnText = submitBtn.textContent;

  try {
    // Show loading state
    submitBtn.disabled = true;
    submitBtn.textContent = 'Creating account...';
    submitBtn.classList.add('loading');

    // Prepare registration data
    const registrationData = {
      username,
      email,
      password
    };

    // Make API call using the utility method
    const result = await api.post('/api/auth/register', registrationData);

    if (result.error) {
      // Handle registration error
      showModal(result.error, 'Registration Failed', 'error');
    } else {
      // Registration successful
      showNotification('Account created successfully!', 'success');

      // Close modal and clear form
      registerModal.close();
      registerForm.reset();
    }

  } catch (error) {
    // Handle unexpected errors
    console.error('Registration error:', error);
    showModal('An unexpected error occurred. Please try again.', 'Error', 'error');
  } finally {
    // Reset button state
    submitBtn.disabled = false;
    submitBtn.textContent = originalBtnText;
    submitBtn.classList.remove('loading');
  }
}

// Add player to lobby table
function addPlayerToLobby(username, controllerId, userId = null, playerOrder = null, status = 'waiting') {
  // Check if player already exists locally (prevent duplicates)
  const existingPlayer = players.find(player => 
    player.name === username || player.userId === userId
  );

  if (existingPlayer) {
    showModal('Player already in lobby!', 'Warning', 'warning');
    return;
  }

  playerCounter++;

  const player = {
    id: playerCounter,
    userId: userId || `local-${playerCounter}`,
    name: username,
    controllerId: controllerId,
    status: status,
    round: 0,
    totalTime: '0:00',
    playerOrder: playerOrder || playerCounter
  };

  players.push(player);
  updateLobbyTable();
}

// Update lobby table display
function updateLobbyTable() {
  if (players.length === 0) {
    lobbyTableBody.innerHTML = '<tr><td colspan="6" class="text-center text-gray-500">No players in lobby</td></tr>';
    return;
  }

  lobbyTableBody.innerHTML = '';

  players.forEach((player, index) => {
    const row = document.createElement('tr');
    row.className = 'new-row';

    row.innerHTML = `
      <td>${index + 1}</td>
      <td class="font-semibold">${player.name}</td>
      <td><code class="bg-gray-100 px-2 py-1 rounded">${player.controllerId}</code></td>
      <td><span class="status-${player.status}">${capitalizeFirst(player.status)}</span></td>
      <td>${player.round}</td>
      <td>${player.totalTime}</td>
    `;

    lobbyTableBody.appendChild(row);
  });
}

// Populate highscore table
function populateHighscoreTable() {
  highscoreTableBody.innerHTML = '';

  highscoreData.forEach(entry => {
    const row = document.createElement('tr');
    row.innerHTML = `
      <td class="font-bold">${entry.rank}</td>
      <td>${entry.name}</td>
      <td>${entry.round}</td>
      <td>${entry.totalTime}</td>
    `;
    highscoreTableBody.appendChild(row);
  });
}

// Handle start game
function handleStartGame() {
  if (players.length === 0) {
    showModal('No players in lobby. Add players first!', 'Warning', 'warning');
    return;
  }

  // Update player statuses to playing
  players.forEach(player => {
    player.status = 'playing';
    player.round = 1;
  });

  updateLobbyTable();
  showNotification('Game started!', 'info');

  // Simulate game progression
  simulateGameProgress();
}

// Simulate game progression for demo purposes
function simulateGameProgress() {
  let roundCounter = 1;

  const gameInterval = setInterval(() => {
    roundCounter++;

    players.forEach(player => {
      if (player.status === 'playing') {
        player.round = roundCounter;

        // Simulate random game times
        const minutes = Math.floor(Math.random() * 5);
        const seconds = Math.floor(Math.random() * 60);
        player.totalTime = `${minutes}:${seconds.toString().padStart(2, '0')}`;

        // Randomly finish some players
        if (Math.random() < 0.1) {
          player.status = 'finished';
        }
      }
    });

    updateLobbyTable();

    // Stop simulation when all players are finished or after 10 rounds
    const playingPlayers = players.filter(p => p.status === 'playing');
    if (playingPlayers.length === 0 || roundCounter >= 10) {
      clearInterval(gameInterval);
      showNotification('Game finished!', 'success');
    }
  }, 2000); // Update every 2 seconds
}

// Utility functions
function capitalizeFirst(str) {
  return str.charAt(0).toUpperCase() + str.slice(1);
}

// Show modal instead of alert
function showModal(message, title = 'Alert', type = 'info') {
  alertModalTitle.textContent = title;
  alertModalMessage.textContent = message;

  // Add different styling based on type
  const modalBox = alertModal.querySelector('.modal-box');
  modalBox.className = 'modal-box';

  if (type === 'error') {
    modalBox.classList.add('border-l-4', 'border-error');
    alertModalTitle.className = 'font-bold text-lg mb-4 text-error';
  } else if (type === 'success') {
    modalBox.classList.add('border-l-4', 'border-success');
    alertModalTitle.className = 'font-bold text-lg mb-4 text-success';
  } else if (type === 'warning') {
    modalBox.classList.add('border-l-4', 'border-warning');
    alertModalTitle.className = 'font-bold text-lg mb-4 text-warning';
  } else {
    modalBox.classList.add('border-l-4', 'border-info');
    alertModalTitle.className = 'font-bold text-lg mb-4 text-info';
  }

  alertModal.showModal();
}

function showNotification(message, type = 'info') {
  // Create notification element
  const notification = document.createElement('div');
  notification.className = `alert alert-${type} fixed top-4 right-4 w-auto z-50 shadow-lg`;
  notification.style.animation = 'fadeIn 0.3s ease-out';
  notification.innerHTML = `
    <span>${message}</span>
  `;

  document.body.appendChild(notification);

  // Remove notification after 3 seconds
  setTimeout(() => {
    notification.style.animation = 'fadeOut 0.3s ease-out';
    setTimeout(() => {
      document.body.removeChild(notification);
    }, 300);
  }, 3000);
}

// Add fadeOut animation
const style = document.createElement('style');
style.textContent = `
  @keyframes fadeOut {
    from { opacity: 1; transform: translateX(0); }
    to { opacity: 0; transform: translateX(100%); }
  }
`;
document.head.appendChild(style);

// Keyboard shortcuts
document.addEventListener('keydown', function(event) {
  // Press 'R' to open register modal
  if (event.key === 'r' || event.key === 'R') {
    if (event.target.tagName !== 'INPUT' && event.target.tagName !== 'TEXTAREA') {
      registerModal.showModal();
    }
  }

  // Press 'H' to show highscore
  if (event.key === 'h' || event.key === 'H') {
    if (event.target.tagName !== 'INPUT' && event.target.tagName !== 'TEXTAREA') {
      highscoreModal.showModal();
    }
  }

  // Press 'S' to start game
  if (event.key === 's' || event.key === 'S') {
    if (event.target.tagName !== 'INPUT' && event.target.tagName !== 'TEXTAREA') {
      handleStartGame();
    }
  }
});
