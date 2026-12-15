# Java Read-Scaling Demo

A self-contained Java 17 program that demonstrates common read-scaling patterns without requiring a database, Redis, or cloud account. The examples use in-memory data structures and print the architecture trade-offs; they are simulations, not production database benchmarks.

## Run

```bash
cd read-scaling-demo
mvn test
mvn package
java -jar target/read-scaling-demo-1.0.0.jar
```

## Demos

1. **Query and database optimization**
   - Full scan versus a category index, and the idea behind covering indexes.
   - Deep `OFFSET` pagination versus keyset pagination (`WHERE id > :lastSeenId`).
   - A bounded connection-pool semaphore shared by 12 simulated clients.

2. **Read replicas and consistency**
   - Writes go to the primary.
   - Reads use the primary for a 10-second read-your-writes window, then pin to one replica.
   - If the pinned replica is behind the version the session already saw, the router falls back to primary to avoid a backward read.

3. **Caching and cache failure modes**
   - Local cache, distributed-cache simulation, then database in a cache-aside flow.
   - Write invalidation, negative caching, TTL jitter, single-flight request coalescing, hot-key key replication, and a Bloom filter for cache penetration.

4. **Denormalization and fan-out**
   - A precomputed post view stores author name and like count for direct reads.
   - Normal users' posts are pushed into follower timelines on write; celebrity posts are merged when a timeline is read.

5. **Sharding and regional reads**
   - User IDs map consistently to one of four in-memory shards.
   - The output explains nearest-region replica routing as a latency optimization.

All rows and caches are volatile and reset when the program exits. Real deployments need a database, a connection-pool/proxy such as PgBouncer or ProxySQL, and operational handling for replica health, cache invalidation, shard rebalancing, and regional failover.
