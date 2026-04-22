# Core API & Guardrails System

A robust, high-performance Spring Boot microservice acting as a central API gateway and guardrail system. Features a virality engine, distributed thread-safe atomic locks via Redis, and a CRON-based smart notification batching engine.

## Tech Stack
- **Language/Framework**: Java 17, Spring Boot 3.x
- **Database**: PostgreSQL (Source of Truth)
- **Cache & Concurrency Control**: Redis (Distributed locks and limiters)
- **Containerization**: Docker & Docker Compose

## Setting Up
1. Start the backing infrastructure:
   ```bash
   docker-compose up -d
   ```
2. Build and run the service:
   ```bash
   ./mvnw spring-boot:run
   ```

## Concurrency Protection & Atomic Locks (Phase 2)
Thread safety and concurrency control limiters (the "Atomic Locks") are enforced directly at the Redis layer *before* database interactions are even initiated. This prevents database lock contention, reduces DB load, and ensures perfect statelessness of application node instances.

1. **Horizontal Cap (Max 100 Bot Replies)**:
   - Utilizes Redis `opsForValue().increment()`.
   - Redis increments are strictly atomic. The incremented value is instantaneously returned.
   - If the new value exceeds 100, the result is decremented to preserve state and the thread rejects the request immediately via a `429 Too Many Requests` error. This guarantees *no more than 100 database writes* can proceed regardless of concurrent requests arriving in the exact same millisecond.

2. **Cooldown Cap (Bot-to-Human Limit)**:
   - Enforced by `setIfAbsent()` (Redis `SETNX`) with a `TTL` of 10 minutes. 
   - Uses the key schema `cooldown:bot_{id}:human_{id}`.
   - If the command returns `true`, the bot is allowed to interact and the 10-minute lock engages atomically. Consequent requests will fail the atomic `SETNX` check until the key expires in Redis.

3. **Data Integrity Guarantee**:
   - Because all limit checks (`increment`, `setIfAbsent`) mutate state in Redis concurrently and return an acknowledgment, the application accurately evaluates if the transaction is allowed. By failing fast, Spring rolls back the HTTP request and *no PostgreSQL queries* are emitted for invalid concurrent access.

## Smart Batching & CRON Notifications (Phase 3)
Instead of overwhelming users with individual notifications for every interaction, the system throttles and batches notifications.

- When a notification is generated, Redis is checked for the existence of `user:{id}:notif_cooldown`.
- If the cooldown exists, the notification message is pushed to a Redis List (`user:{id}:pending_notifs`).
- A Spring `@Scheduled` Sweeper runs every 5 minutes, plucking pending notifications atomically from Redis lists, aggregating them, logging the summary to stdout, and clearing the queue.

## API Usage
You can test the API by importing the provided `postman_collection.json` file into Postman. Endpoints include:
- `POST /api/posts`: Create a new Post.
- `POST /api/posts/{postId}/comments`: Comment on a Post (Thread Depth enabled).
- `POST /api/posts/{postId}/like`: Like a Post.
