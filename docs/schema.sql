CREATE DATABASE IF NOT EXISTS mafia_game_db;
USE mafia_game_db;

CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS rooms (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(8) NOT NULL UNIQUE,
  host_user_id BIGINT NOT NULL,
  status ENUM('LOBBY', 'IN_PROGRESS', 'FINISHED') NOT NULL DEFAULT 'LOBBY',
  phase ENUM('LOBBY', 'NIGHT', 'DAY', 'FINISHED') NOT NULL DEFAULT 'LOBBY',
  round_number INT NOT NULL DEFAULT 0,
  mafia_count INT NOT NULL DEFAULT 1,
  doctor_count INT NOT NULL DEFAULT 1,
  jester_count INT NOT NULL DEFAULT 1,
  day_vote_seconds INT NOT NULL DEFAULT 120,
  phase_ends_at TIMESTAMP NULL,
  winner VARCHAR(50),
  win_reason VARCHAR(255),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_rooms_host FOREIGN KEY (host_user_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS players (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  role ENUM('MAFIA', 'DOCTOR', 'JESTER', 'VILLAGER'),
  alive BOOLEAN NOT NULL DEFAULT TRUE,
  joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_players_room FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE,
  CONSTRAINT fk_players_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT uq_room_user UNIQUE (room_id, user_id)
);

CREATE TABLE IF NOT EXISTS night_actions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id BIGINT NOT NULL,
  round_number INT NOT NULL,
  actor_player_id BIGINT NOT NULL,
  target_player_id BIGINT NOT NULL,
  action_type ENUM('MAFIA_KILL', 'DOCTOR_SAVE') NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_night_room FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE,
  CONSTRAINT fk_night_actor FOREIGN KEY (actor_player_id) REFERENCES players(id),
  CONSTRAINT fk_night_target FOREIGN KEY (target_player_id) REFERENCES players(id),
  CONSTRAINT uq_night_action UNIQUE (room_id, round_number, actor_player_id, action_type)
);

CREATE TABLE IF NOT EXISTS day_votes (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id BIGINT NOT NULL,
  round_number INT NOT NULL,
  voter_player_id BIGINT NOT NULL,
  target_player_id BIGINT NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_vote_room FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE,
  CONSTRAINT fk_vote_voter FOREIGN KEY (voter_player_id) REFERENCES players(id),
  CONSTRAINT fk_vote_target FOREIGN KEY (target_player_id) REFERENCES players(id),
  CONSTRAINT uq_day_vote UNIQUE (room_id, round_number, voter_player_id)
);

