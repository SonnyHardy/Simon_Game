// MQTT Configuration and Connection
let mqttMessagePrefix = window.__ENV__.MQTT_MESSAGE_PREFIX || 'simon/game/';
const mqttClient = mqtt.connect("ws://" + window.__ENV__.MQTT_BROKER_URL + ":" + window.__ENV__.MQTT_BROKER_PORT, {
    username: window.__ENV__.MQTT_USERNAME,
    password: window.__ENV__.MQTT_PASSWORD,
});


// MQTT Event Handlers
mqttClient.on('connect', () => {
    console.log('✅ Connected to MQTT broker');
    mqttClient.subscribe(mqttMessagePrefix + '#', err => {
        if (err) console.error('❌ Subscribe Error:', err);
        else console.log('✅ Subscribed to MQTT topics');
    });

    // Subscribe specifically to complete lobby updates
    mqttClient.subscribe(mqttMessagePrefix + 'simon/game/lobby/updated', err => {
        if (err) console.error('❌ Subscribe Error for lobby updates:', err);
        else console.log('✅ Subscribed to complete lobby updates');
    });

    // Subscribe to player status updates
    mqttClient.subscribe(mqttMessagePrefix + 'simon/game/player/status', err => {
        if (err) console.error('❌ Subscribe Error for player status:', err);
        else console.log('✅ Subscribed to player status updates');
    });

    // Publish controller connection message when connected
    if (gameState.controllerId) {
        publishControllerConnection();
    }
});

mqttClient.on('message', (topic, message) => {
    const msg = message.toString();
    console.log(`📥 MQTT Message received [${topic}]:`, msg);
    handleMQTTMessage(topic, message);
});

// Handle MQTT messages
function handleMQTTMessage(topic, message) {
    try {
        const data = JSON.parse(message.toString());

        // Handle complete lobby updates
        if (topic.endsWith('/simon/game/lobby/updated') && data.action === 'lobby_updated') {
            updatePlayersFromMQTT(data);
        }

        // Handle player status updates
        if (topic.endsWith('/simon/game/player/status')) {
            updatePlayerStatusFromMQTT(data);
        }
    } catch (error) {
        console.error('❌ Error parsing MQTT message:', error, message.toString());
    }
}

// Update complete player list from MQTT message
function updatePlayersFromMQTT(lobbyData) {
    console.log('🎮 Updating complete player list from MQTT:', lobbyData);

    if (!lobbyData.players || !Array.isArray(lobbyData.players)) {
        console.error('❌ Invalid lobby data received:', lobbyData);
        return;
    }

    // Store gameId from lobby data
    gameState.gameId = lobbyData.gameId;

    // Clear existing players to avoid duplicates
    gameState.players = [];

    // Add all players from the lobby update and find our player
    gameState.playerId = null; // Reset player ID
    lobbyData.players.forEach(playerData => {
        const newPlayer = {
            id: playerData.playerId,
            name: playerData.username,
            status: playerData.status.toLowerCase(),
            isActive: false, // Will be set when it's their turn
            isEliminated: playerData.isEliminated || false,
            playerOrder: playerData.playerOrder,
            controllerId: playerData.controllerId
        };

        // Check if this player corresponds to our controller
        if (playerData.controllerId === gameState.controllerId) {
            gameState.playerId = playerData.playerId;
            console.log(`🎮 Found matching player for controller ${gameState.controllerId}: ${playerData.playerId}`);
        }

        gameState.players.push(newPlayer);
    });

    // Sort players by their order
    gameState.players.sort((a, b) => a.playerOrder - b.playerOrder);

    console.log(`✅ Updated controller player list with ${gameState.players.length} players:`);
    console.log(`🎮 Controller ${gameState.controllerId} is linked to player: ${gameState.playerId || 'none'}`);
    console.log(`🎮 Game ID: ${gameState.gameId}`);
    gameState.players.forEach(player => {
        console.log(`  - ${player.name} (${player.status}, order: ${player.playerOrder}, eliminated: ${player.isEliminated}, controller: ${player.controllerId})`);
    });

    // Update the display
    updatePlayerList();
}

// Update player status from MQTT message
function updatePlayerStatusFromMQTT(statusData) {
    console.log('🎮 Received player status update from MQTT:', statusData);

    if (!statusData.playerId || !statusData.status || !statusData.gameId) {
        console.error('❌ Invalid player status data received:', statusData);
        return;
    }

    // Find and update the player in local state
    const playerIndex = gameState.players.findIndex(player => player.id === statusData.playerId);
    if (playerIndex !== -1) {
        const oldStatus = gameState.players[playerIndex].status;
        gameState.players[playerIndex].status = statusData.status.toLowerCase();

        console.log(`✅ Updated player ${statusData.playerId} status from ${oldStatus} to ${statusData.status.toLowerCase()}`);
        updatePlayerList();
    } else {
        console.warn(`⚠️ Player ${statusData.playerId} not found in local player list`);
    }
}

// Publish player status update request to MQTT
function updatePlayerStatus(status) {
    // Check if we have the necessary information and a valid player match
    if (!gameState.gameId) {
        console.warn('⚠️ Cannot update player status - gameId not set');
        console.log('🔧 Make sure the controller has received lobby data via MQTT');
        return;
    }

    if (!gameState.playerId) {
        console.warn('⚠️ Cannot update player status - no player found matching this controller ID');
        console.log(`🔧 Controller ID ${gameState.controllerId} does not match any player in the lobby`);
        return;
    }

    console.log(`📤 Publishing status update request: ${status} for player ${gameState.playerId} in game ${gameState.gameId}`);

    const statusUpdateRequest = {
        playerId: gameState.playerId,
        status: status,
        gameId: gameState.gameId,
        controllerId: gameState.controllerId,
        timestamp: new Date().toISOString()
    };

    const topic = `${mqttMessagePrefix}simon/game/player/status/request`;

    if (!mqttClient || !mqttClient.connected) {
        console.error('❌ MQTT client not connected, cannot publish status update request');
        return;
    }

    mqttClient.publish(topic, JSON.stringify(statusUpdateRequest), (error) => {
        if (error) {
            console.error('❌ Failed to publish player status update request:', error);
        } else {
            console.log(`✅ Published player status update request to topic: ${topic}`);
        }
    });
}

mqttClient.on('error', (error) => {
    console.error('❌ MQTT Connection Error:', error);
});

// Function to publish controller connection
function publishControllerConnection() {
    const message = JSON.stringify({
        controllerId: gameState.controllerId,
        timestamp: new Date().toISOString(),
        action: 'connected'
    });

    mqttClient.publish(mqttMessagePrefix + 'web-controller', message);
    console.log(`📤 Published controller connection: ${gameState.controllerId}`);
}

// Controller state
let gameState = {
    controllerId: '',
    playerId: null, // Will be set when player connects
    gameId: null,   // Will be set when player connects
    currentRound: 0,
    currentMoveTime: 0, // in milliseconds
    totalMoveTime: 0,   // in milliseconds
    isReady: false,
    players: [] // Start with empty player list, will be populated via MQTT
};


// DOM elements
const controllerIdElement = document.getElementById('controller-id');
const currentRoundElement = document.getElementById('current-round');
const currentMoveTimeElement = document.getElementById('current-move-time');
const totalMoveTimeElement = document.getElementById('total-move-time');
const playerListElement = document.getElementById('player-list');

// Game buttons
const greenBtn = document.getElementById('green-btn');
const redBtn = document.getElementById('red-btn');
const yellowBtn = document.getElementById('yellow-btn');
const blueBtn = document.getElementById('blue-btn');

// Audio context for sound generation
let audioContext = null;

// Sound frequencies for each button
const buttonSounds = {
    'ready': 523.25,     // C5 - Green button
    'not-ready': 293.66, // D4 - Red button  
    'yellow': 659.25,    // E5 - Yellow button
    'blue': 415.30       // G#4 - Blue button
};

// Initialize controller
document.addEventListener('DOMContentLoaded', function() {
    initializeController();
    setupEventListeners();
    updateDisplay();
    startGameSimulation();
});

// Generate random alphanumeric ID
function generateControllerId() {
    const characters = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789';
    let result = '';
    for (let i = 0; i < 8; i++) {
        result += characters.charAt(Math.floor(Math.random() * characters.length));
    }
    return result;
}

// Initialize audio context
function initializeAudio() {
    try {
        audioContext = new (window.AudioContext || window.webkitAudioContext)();
        //console.log('Audio context initialized successfully');
    } catch (error) {
        console.warn('Web Audio API not supported:', error);
    }
}

// Play sound for button press
function playButtonSound(action) {
    if (!audioContext) return;

    try {
        // Resume audio context if it's suspended (required for user interaction)
        if (audioContext.state === 'suspended') {
            audioContext.resume();
        }

        const frequency = buttonSounds[action];
        if (!frequency) return;

        // Create oscillator for the tone
        const oscillator = audioContext.createOscillator();
        const gainNode = audioContext.createGain();

        // Connect oscillator to gain node to audio destination
        oscillator.connect(gainNode);
        gainNode.connect(audioContext.destination);

        // Set frequency and waveform
        oscillator.frequency.setValueAtTime(frequency, audioContext.currentTime);
        oscillator.type = 'sine'; // Smooth sine wave tone

        // Set volume envelope (attack and decay)
        const currentTime = audioContext.currentTime;
        gainNode.gain.setValueAtTime(0, currentTime);
        gainNode.gain.linearRampToValueAtTime(0.3, currentTime + 0.01); // Quick attack
        gainNode.gain.exponentialRampToValueAtTime(0.001, currentTime + 0.3); // Decay

        // Start and stop the oscillator
        oscillator.start(currentTime);
        oscillator.stop(currentTime + 0.3);

    } catch (error) {
        console.warn('Error playing sound:', error);
    }
}

// Initialize controller
function initializeController() {
    gameState.controllerId = generateControllerId();
    controllerIdElement.textContent = gameState.controllerId;
    initializeAudio();
    console.log(`Controller initialized with ID: ${gameState.controllerId}`);
    // Publish controller connection if MQTT is already connected
    if (mqttClient.connected) {
        publishControllerConnection();
    }
}

// Setup event listeners
function setupEventListeners() {
    greenBtn.addEventListener('click', () => handleButtonClick('ready'));
    redBtn.addEventListener('click', () => handleButtonClick('not-ready'));
    yellowBtn.addEventListener('click', () => handleButtonClick('yellow'));
    blueBtn.addEventListener('click', () => handleButtonClick('blue'));
}

// Handle button clicks
function handleButtonClick(action) {
    console.log(`Button clicked: ${action}`);

    // Play sound for button press
    playButtonSound(action);

    switch(action) {
        case 'ready':
            gameState.isReady = true;
            console.log('Player status set to READY');
            showButtonFeedback(greenBtn, '#4CAF50');
            // Publish MQTT message to update status only if player is associated
            if (gameState.playerId && gameState.gameId) {
                updatePlayerStatus('READY');
            } else {
                console.log('🚫 Button click ignored - controller not associated with any player in the lobby');
            }
            break;
        case 'not-ready':
            gameState.isReady = false;
            console.log('Player status set to NOT READY');
            showButtonFeedback(redBtn, '#F44336');
            // Publish MQTT message to update status only if player is associated
            if (gameState.playerId && gameState.gameId) {
                updatePlayerStatus('NOT_READY');
            } else {
                console.log('🚫 Button click ignored - controller not associated with any player in the lobby');
            }
            break;
        case 'yellow':
            console.log('Yellow game action triggered');
            showButtonFeedback(yellowBtn, '#FFEB3B');
            break;
        case 'blue':
            console.log('Blue game action triggered');
            showButtonFeedback(blueBtn, '#2196F3');
            break;
    }

    updateDisplay();
}

// Show visual feedback for button press
function showButtonFeedback(button, color) {
    const originalTransform = button.style.transform;
    button.style.transform = 'scale(0.9)';
    button.style.boxShadow = `0 0 20px ${color}`;

    setTimeout(() => {
        button.style.transform = originalTransform;
        button.style.boxShadow = '0 6px 20px rgba(0, 0, 0, 0.3)';
    }, 200);
}

// Update display elements
function updateDisplay() {
    currentRoundElement.textContent = gameState.currentRound;
    currentMoveTimeElement.textContent = formatTime(gameState.currentMoveTime);
    totalMoveTimeElement.textContent = formatTime(gameState.totalMoveTime);

    updatePlayerList();
}

// Update player list display
function updatePlayerList() {
    playerListElement.innerHTML = '';

    gameState.players.forEach(player => {
        const playerElement = document.createElement('div');
        playerElement.className = 'player-item';

        if (player.isActive) {
            playerElement.classList.add('active');
        }
        if (player.isEliminated) {
            playerElement.classList.add('eliminated');
        }

        playerElement.innerHTML = `
            <span class="player-name">${player.name}</span>
            <span class="player-status ${player.status}">${player.status.toUpperCase()}</span>
        `;

        playerListElement.appendChild(playerElement);
    });
}

// Format time in MM:SS:MS format
function formatTime(milliseconds) {
    const totalSeconds = Math.floor(milliseconds / 1000);
    const minutes = Math.floor(totalSeconds / 60);
    const seconds = totalSeconds % 60;
    const ms = Math.floor((milliseconds % 1000) / 10); // Show centiseconds (00-99)

    return `${minutes}:${seconds.toString().padStart(2, '0')}:${ms.toString().padStart(2, '0')}`;
}

// Simulate game progression for demonstration
function startGameSimulation() {
    let simulationInterval = setInterval(() => {
        // Update current move time (increment by 100ms each time)
        gameState.currentMoveTime += 100;
        gameState.totalMoveTime += 100;

        // Simulate round progression every 15 seconds (15000ms)
        if (gameState.currentMoveTime >= 15000) {
            gameState.currentRound++;
            gameState.currentMoveTime = 0;

            // Rotate active player
            const currentActiveIndex = gameState.players.findIndex(p => p.isActive);
            if (currentActiveIndex !== -1) {
                gameState.players[currentActiveIndex].isActive = false;
            }

            // Find next non-eliminated player
            const availablePlayers = gameState.players.filter(p => !p.isEliminated);
            if (availablePlayers.length > 0) {
                const nextActiveIndex = gameState.players.findIndex(
                    p => p.id === availablePlayers[(gameState.currentRound - 1) % availablePlayers.length].id
                );
                if (nextActiveIndex !== -1) {
                    gameState.players[nextActiveIndex].isActive = true;
                }
            }

            console.log(`Round ${gameState.currentRound} started`);
        }

        // Randomly eliminate a player (very low chance)
        if (Math.random() < 0.001) {
            const activePlayers = gameState.players.filter(p => !p.isEliminated);
            if (activePlayers.length > 2) {
                const randomIndex = Math.floor(Math.random() * activePlayers.length);
                const playerToEliminate = activePlayers[randomIndex];
                const playerIndex = gameState.players.findIndex(p => p.id === playerToEliminate.id);
                if (playerIndex !== -1) {
                    gameState.players[playerIndex].isEliminated = true;
                    gameState.players[playerIndex].isActive = false;
                    console.log(`${playerToEliminate.name} has been eliminated!`);
                }
            }
        }

        updateDisplay();

        // Stop simulation after 10 rounds
        if (gameState.currentRound >= 10) {
            clearInterval(simulationInterval);
            console.log('Game simulation ended');
        }
    }, 100); // Update every 100ms for smooth millisecond display
}

// Keyboard shortcuts for accessibility
document.addEventListener('keydown', function(event) {
    switch(event.key.toLowerCase()) {
        case 'g':
            handleButtonClick('ready');
            break;
        case 'r':
            handleButtonClick('not-ready');
            break;
        case 'y':
            handleButtonClick('yellow');
            break;
        case 'b':
            handleButtonClick('blue');
            break;
    }
});

// Export controller state for debugging
window.getControllerState = () => gameState;
window.setControllerState = (newState) => {
    gameState = { ...gameState, ...newState };
    updateDisplay();
};

console.log('Controller loaded successfully!');
//console.log('Keyboard shortcuts: G (Green/Ready), R (Red/Not Ready), Y (Yellow), B (Blue)');
//console.log('Each button plays a unique sound when pressed!');
