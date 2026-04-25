# Core API & Guardrails Assignment

## Tech Stack
- Java 17+, Spring Boot 3.x
- PostgreSQL (Source of Truth)
- Redis (Gatekeeper & Virality Engine)

## Thread Safety & Atomic Locks (Phase 2 & 4 Approach)
To ensure the system passes the concurrent "Spam Test" (e.g., 200 bots commenting at the exact same millisecond), the application uses strictly stateless operations and delegates concurrency control entirely to Redis via Atomic Operations:

1. **Horizontal Cap (Max 100 Bot Comments):** Instead of using Java memory or querying the database, we use Redis's atomic `INCR` operation (`redisTemplate.opsForValue().increment()`). Because Redis is single-threaded, it perfectly serializes concurrent increments. If the incremented value exceeds 100, the request is immediately rejected (HTTP 429), ensuring the database transaction is never reached.

2. **Cooldown Cap (10-minute bot-to-human limit):**
   We use the `SET NX` (Set if Not eXists) command via `setIfAbsent()`. This atomic operation guarantees that even if multiple concurrent requests from the same bot to the same user arrive simultaneously, only the very first one will successfully set the key and proceed. All subsequent concurrent requests are blocked.

3. **Statelessness & Data Integrity:**
   No local HashMaps or static variables are used. All guardrails, virality scores, and pending notification lists are maintained inside Redis, allowing this Spring Boot microservice to scale horizontally without state conflicts. The PostgreSQL database is strictly the final source of truth and only gets updated if the Redis gatekeeper allows the action.