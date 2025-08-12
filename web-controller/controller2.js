// MQTT Configuration and Connection
let mqttMessagePrefix = window.__ENV__.MQTT_MESSAGE_PREFIX || 'simon/game/';
const mqttClient = mqtt.connect("ws://" + window.__ENV__.MQTT_BROKER_URL + ":" + window.__ENV__.MQTT_BROKER_PORT, {
    username: window.__ENV__.MQTT_USERNAME,
    password: window.__ENV__.MQTT_PASSWORD,
});
console.log('MqttClient:', mqttClient);
console.log('Hello from Web Controller!');

// MQTT Event Handlers
mqttClient.on('connect', () => {
    console.log('✅ Connected to MQTT broker');
    mqttClient.subscribe(mqttMessagePrefix + '#', err => {
        if (err) console.error('❌ Subscribe Error:', err);
        else console.log('✅ Subscribed to MQTT topics');
    });

    // Publish controller connection message when connected
    if (gameState.controllerId) {
        publishControllerConnection();
    }
});

mqttClient.on('message', (topic, message) => {
    const msg = message.toString();
    console.log(`📥 MQTT Message received [${topic}]:`, msg);
});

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
    currentRound: 0,
    currentMoveTime: 0, // in milliseconds
    totalMoveTime: 0,   // in milliseconds
    isReady: false,
    players: [
        { id: 1, name: 'Player 1', status: 'waiting', isActive: false, isEliminated: false },
        { id: 2, name: 'Player 2', status: 'ready', isActive: true, isEliminated: false },
        { id: 3, name: 'Player 3', status: 'ready', isActive: false, isEliminated: false },
        { id: 4, name: 'Player 4', status: 'waiting', isActive: false, isEliminated: true }
    ]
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
        console.log('Audio context initialized successfully');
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
            break;
        case 'not-ready':
            gameState.isReady = false;
            console.log('Player status set to NOT READY');
            showButtonFeedback(redBtn, '#F44336');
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
console.log('Keyboard shortcuts: G (Green/Ready), R (Red/Not Ready), Y (Yellow), B (Blue)');
console.log('Each button plays a unique sound when pressed!');
