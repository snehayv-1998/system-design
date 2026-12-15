package com.example.readscaling;

import java.time.Duration;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public final class CachingDemo {
    private CachingDemo() {}

    public static void run() throws InterruptedException {
        System.out.println("\n=== Layer 3: Multi-tier caching and failure modes ===");
        CacheAside cache = new CacheAside(Duration.ofMinutes(1));
        cache.putInDatabase("menu:42", "Paneer Bowl");
        System.out.printf("Cache-aside first read: %s (%s).%n", cache.read("menu:42"), cache.lastSource());
        System.out.printf("Cache-aside second read: %s (%s).%n", cache.read("menu:42"), cache.lastSource());
        cache.write("menu:42", "Paneer Rice Bowl");
        System.out.printf("After write/invalidation: %s (%s).%n", cache.read("menu:42"), cache.lastSource());
        cache.read("menu:missing");
        System.out.printf("Negative cache repeated miss: %s (%s).%n",
            cache.read("menu:missing"), cache.lastSource());
        System.out.println("Cache entries use small randomized TTL jitter to avoid synchronized expiry.");

        AtomicInteger databaseLoads = new AtomicInteger();
        SingleFlight<String, String> singleFlight = new SingleFlight<>();
        ExecutorService callers = Executors.newFixedThreadPool(16);
        for (int i = 0; i < 16; i++) {
            callers.submit(() -> singleFlight.get("viral-post", () -> {
                databaseLoads.incrementAndGet();
                sleep(20);
                return "post data";
            }));
        }
        callers.shutdown();
        if (!callers.awaitTermination(2, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Single-flight demo callers did not finish in time");
        }
        System.out.printf("Stampede protection: 16 concurrent misses caused %d loader call(s).%n",
            databaseLoads.get());

        Map<String, Integer> hotKeyCopies = new HashMap<>();
        for (int i = 0; i < 4; i++) {
            hotKeyCopies.put("score:" + i, 0);
        }
        for (int request = 0; request < 100; request++) {
            String replicaKey = "score:" + (request % hotKeyCopies.size());
            hotKeyCopies.compute(replicaKey, (key, count) -> count + 1);
        }
        System.out.println("Hot-key replication across Redis keys: request counts " + hotKeyCopies.values());

        BloomFilter knownIds = new BloomFilter(1024);
        knownIds.add(42);
        System.out.printf("Bloom filter: id 42 may exist=%s; id 999 likely exists=%s.%n",
            knownIds.mightContain(42), knownIds.mightContain(999));
        System.out.println("Cache explicit missing-ID results briefly to stop repeated database lookups.");
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    public static final class CacheAside {
        private final Duration ttl;
        private final Map<String, Entry> local = new HashMap<>();
        private final Map<String, Entry> distributed = new HashMap<>();
        private final Map<String, String> database = new HashMap<>();
        private String lastSource;

        public CacheAside(Duration ttl) {
            this.ttl = ttl;
        }

        public synchronized void putInDatabase(String key, String value) {
            database.put(key, value);
        }

        public synchronized String read(String key) {
            Optional<Optional<String>> value = get(local, key);
            if (value.isPresent()) {
                lastSource = "local cache";
                return value.get().orElse(null);
            }
            value = get(distributed, key);
            if (value.isPresent()) {
                lastSource = "distributed cache";
                put(local, key, value.get());
                return value.get().orElse(null);
            }
            lastSource = "database";
            Optional<String> loaded = Optional.ofNullable(database.get(key));
            put(distributed, key, loaded);
            put(local, key, loaded);
            return loaded.orElse(null);
        }

        public synchronized void write(String key, String value) {
            database.put(key, value);
            local.remove(key);
            distributed.remove(key);
        }

        public synchronized String lastSource() {
            return lastSource;
        }

        private Optional<Optional<String>> get(Map<String, Entry> cache, String key) {
            Entry entry = cache.get(key);
            if (entry == null) return Optional.empty();
            if (entry.expiresAtNanos() < System.nanoTime()) {
                cache.remove(key);
                return Optional.empty();
            }
            return Optional.of(entry.value());
        }

        private void put(Map<String, Entry> cache, String key, Optional<String> value) {
            long ttlNanos = ttl.toNanos();
            long jitterBound = ttlNanos / 10;
            long jitter = jitterBound == 0 ? 0 : ThreadLocalRandom.current().nextLong(jitterBound + 1);
            cache.put(key, new Entry(value, System.nanoTime() + ttlNanos + jitter));
        }

        private record Entry(Optional<String> value, long expiresAtNanos) {}
    }

    public static final class SingleFlight<K, V> {
        private final ConcurrentHashMap<K, CompletableFuture<V>> inFlight = new ConcurrentHashMap<>();

        public V get(K key, Supplier<V> loader) {
            CompletableFuture<V> mine = new CompletableFuture<>();
            CompletableFuture<V> existing = inFlight.putIfAbsent(key, mine);
            if (existing != null) return existing.join();
            try {
                V value = loader.get();
                mine.complete(value);
                return value;
            } catch (RuntimeException exception) {
                mine.completeExceptionally(exception);
                throw exception;
            } finally {
                inFlight.remove(key, mine);
            }
        }
    }

    public static final class BloomFilter {
        private final BitSet bits;
        private final int size;

        public BloomFilter(int size) {
            this.size = size;
            this.bits = new BitSet(size);
        }

        public void add(long value) {
            bits.set(index(value));
        }

        public boolean mightContain(long value) {
            return bits.get(index(value));
        }

        private int index(long value) {
            return Math.floorMod(Long.hashCode(value), size);
        }
    }
}
