CREATE TABLE IF NOT EXISTS objects (
    id INT AUTO_INCREMENT PRIMARY KEY,
    message VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS users (
                       id VARCHAR(36) PRIMARY KEY,
                       username VARCHAR(100) NOT NULL,
                       email VARCHAR(255),
                       password VARCHAR(255) NOT NULL,
                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                       updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                       UNIQUE KEY unique_username (username),
                       UNIQUE KEY unique_email (email)
);

CREATE TABLE IF NOT EXISTS games (
                       id VARCHAR(36) PRIMARY KEY,
                       host_id VARCHAR(36) NOT NULL,
                       invite_code int(11) NOT NULL,
                       type ENUM('SOLO', 'MULTIPLAYER') NOT NULL,
                       status ENUM('PENDING', 'IN_PROGRESS', 'FINISHED') NOT NULL,
                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                       started_at TIMESTAMP,
                       ended_at TIMESTAMP,
                       FOREIGN KEY (host_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS game_players (
                            game_id VARCHAR(36) NOT NULL,
                            user_id VARCHAR(36) NOT NULL,
                            controller_id VARCHAR(36) default 'Web Controller',
                            player_order INT NOT NULL,
                            status ENUM('READY', 'NOT_READY') DEFAULT 'NOT_READY',
                            game_round INT DEFAULT 0,
                            total_move_time INT DEFAULT 0,
                            joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                              PRIMARY KEY (game_id, user_id),
                              FOREIGN KEY (game_id) REFERENCES games(id) ON DELETE CASCADE,
                              FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS scores (
                        id VARCHAR(36) PRIMARY KEY,
                        game_id VARCHAR(36) NOT NULL,
                        user_id VARCHAR(36) NOT NULL,
                        score INT NOT NULL,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        FOREIGN KEY (game_id) REFERENCES games(id) ON DELETE CASCADE,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS game_turns (
                            id VARCHAR(36) PRIMARY KEY,
                            game_id VARCHAR(36) NOT NULL,
                            user_id VARCHAR(36) NOT NULL,
                            turn_number INT NOT NULL,
                            generated_sequence TEXT NOT NULL,
                            sequence_length INT NOT NULL,
                            played_sequence TEXT,
                            points_earned INT NOT NULL,
                            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                            FOREIGN KEY (game_id) REFERENCES games(id) ON DELETE CASCADE,
                            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);