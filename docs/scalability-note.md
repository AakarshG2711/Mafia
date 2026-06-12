# Scalability Note

The backend uses a layered structure: controllers handle HTTP requests, services own game logic, repositories isolate persistence, DTOs define API contracts, and WebSocket components broadcast live updates. Current game state is stored in MySQL, while JWT keeps protected REST calls stateless.

For production scale:

- Run multiple Spring Boot instances behind a load balancer.
- Use sticky sessions or a shared broker such as Redis Pub/Sub, RabbitMQ, or Kafka for WebSocket events.
- Keep MySQL as the source of truth for users, rooms, players, votes, and night actions.
- Use Redis for fast room snapshots, timer coordination, and distributed phase locks.
- Store secrets in environment variables or a secrets manager.
- Add structured logs, metrics, tracing, and alerts.
- Split into smaller services later only if authentication, game orchestration, or realtime delivery need independent scaling.

