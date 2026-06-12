# Mafia Game

Full-stack online Mafia game built with Spring Boot, JWT authentication, MySQL, WebSockets, and React.

## Features

- User registration and login with BCrypt password hashing
- JWT authentication for protected APIs
- Room code based multiplayer lobby
- Host privileges for the room creator:
  - configure role counts
  - configure day vote timer
  - start the game
  - advance night/day phases
  - kick lobby players
- Secret roles: `MAFIA`, `DOCTOR`, `JESTER`, and `VILLAGER`
- WebSocket broadcasts for live room, phase, vote, action, and result updates
- Night actions:
  - mafia selects one player to kill
  - doctor selects one player to protect
  - mafia can target mafia
  - doctor can protect themself
- Day voting:
  - every alive player gets one vote
  - voting ends when all alive players vote or the timer expires
  - tie means nobody dies
- Win conditions:
  - Town wins when all mafia are eliminated
  - Mafia wins when alive mafia count is greater than or equal to alive non-mafia count
  - Jester wins immediately when voted out during day

## Run Backend

Create MySQL database:

```sql
CREATE DATABASE mafia_game_db;
```

Update credentials in `backend/src/main/resources/application.properties`, then run:

```bash
cd backend
mvn spring-boot:run
```

Backend URL:

```text
http://localhost:8080
```

## Run Frontend

```bash
cd frontend
npm install
npm run dev
```

Frontend URL:

```text
http://localhost:5173
```

## API And WebSocket

REST APIs use:

```text
/api/v1
```

The React app connects to:

```text
ws://localhost:8080/ws/game?token=<jwt>
```

Clients subscribe to a room by sending:

```json
{
  "type": "SUBSCRIBE",
  "roomCode": "ABCD12"
}
```

