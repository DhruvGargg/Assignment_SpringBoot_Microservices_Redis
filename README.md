# Grid07 API

## 1. Project Overview
Grid07 API is a Spring Boot microservice that provides a stateless backend for a social interaction system. It features strict anti-spam guardrails using Redis to handle virality scoring, bot response capping, depth limit validation, and user/bot cooldowns. A scheduled notification engine runs periodically to summarize bot interactions.

## 2. Tech Stack
- **Language**: Java 17
- **Framework**: Spring Boot 3.x
- **Database**: PostgreSQL 15
- **Cache**: Redis 7
- **Containerization**: Docker Compose
- **Other**: Maven, Lettuce, Lombok

## 3. How to Run
1. **Start the Infrastructure**
   Run the following command to start PostgreSQL and Redis containers:
   ```bash
   docker-compose up -d
   ```

2. **Run the Application**
   Start the Spring Boot microservice using Maven:
   ```bash
   mvn spring-boot:run
   ```
   The application will run on `http://localhost:8080`.

## 4. API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/posts` | Create a new post |
| POST | `/api/posts/{postId}/comments` | Add a comment to a post. Enforces Redis guardrails for bots. |
| POST | `/api/posts/{postId}/like` | Like a post and increment its virality score. |

## 5. Thread Safety Explanation

The application ensures thread safety across its operations without using in-memory state. The most critical aspect is the horizontal cap guardrail (max 100 bot replies per post).

**The Problem**: In a scenario with 200 concurrent bot requests attempting to reply to the same post, a standard read-then-write approach (e.g., fetching the current count, incrementing it in Java, and writing it back) would result in a race condition. Multiple threads could read the same initial value, leading to the cap being exceeded.

**The Solution**: We use a Lua script executed directly on the Redis server:
```lua
local val = redis.call('INCR', KEYS[1])
if tonumber(val) > 100 then
  redis.call('DECR', KEYS[1])
  return -1
end
return val
```
Redis runs Lua scripts atomically. This means the script's `INCR` operation and the subsequent condition check (`val > 100`) happen as a single, indivisible operation. No other Redis command can intervene while the script is running. If 200 concurrent requests fire, Redis processes them sequentially through the Lua script, perfectly enforcing the 100-reply cap and correctly declining the rest by returning `-1`.

## 6. Redis Key Reference

| Redis Key | Type | TTL | Purpose |
|---|---|---|---|
| `post:{postId}:virality_score` | String (Counter) | None | Tracks the total virality score of a post. |
| `post:{postId}:bot_count` | String (Counter) | None | Tracks the number of bot replies to a post for the Horizontal Cap. |
| `cooldown:bot_{botId}:human_{humanId}` | String | 10 Min | Enforces the Cooldown Cap so a bot cannot spam the same user within 10 minutes. |
| `notif:cooldown:user_{postOwnerId}` | String | 15 Min | Prevents immediate back-to-back notification logging. |
| `user:{postOwnerId}:pending_notifs` | List | None | Temporarily stores pending bot interaction notifications for a user. |
