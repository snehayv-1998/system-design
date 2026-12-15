package com.example.readscaling;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReadScalingDemoTest {
    @Test
    void replicaRouterUsesPrimaryDuringReadYourWritesWindowAndPreventsBackwardReads() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        ReplicaRoutingDemo.ReplicaRouter router =
            new ReplicaRoutingDemo.ReplicaRouter(Duration.ofSeconds(10));
        router.write("u1", 10, now);
        router.setReplicaVersion("r1", 10);
        assertEquals(10, router.read("u1", "r1", now.plusSeconds(1)));
        assertEquals("primary", router.lastRoute());

        assertEquals(10, router.read("u1", "r1", now.plusSeconds(11)));
        assertEquals("r1", router.lastRoute());
        router.setReplicaVersion("r1", 9);
        assertEquals(10, router.read("u1", "r2", now.plusSeconds(12)));
        assertEquals("primary (replica is behind session)", router.lastRoute());
    }

    @Test
    void cacheAsideLoadsOnMissThenInvalidatesAfterWrite() {
        CachingDemo.CacheAside cache = new CachingDemo.CacheAside(Duration.ofMinutes(1));
        cache.putInDatabase("k", "old");
        assertEquals("old", cache.read("k"));
        assertEquals("database", cache.lastSource());
        assertEquals("old", cache.read("k"));
        assertEquals("local cache", cache.lastSource());

        cache.write("k", "new");
        assertEquals("new", cache.read("k"));
        assertEquals("database", cache.lastSource());
    }

    @Test
    void singleFlightCoalescesConcurrentLoads() throws Exception {
        CachingDemo.SingleFlight<String, String> singleFlight = new CachingDemo.SingleFlight<>();
        AtomicInteger loads = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService callers = Executors.newFixedThreadPool(8);
        List<Future<?>> futures = new java.util.ArrayList<>();
        for (int i = 0; i < 8; i++) {
            futures.add(callers.submit(() -> {
                try {
                    start.await();
                    assertEquals("value", singleFlight.get("same-key", () -> {
                        loads.incrementAndGet();
                        try {
                            Thread.sleep(50);
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                        }
                        return "value";
                    }));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            }));
        }
        start.countDown();
        callers.shutdown();
        for (Future<?> future : futures) future.get();
        assertTrue(callers.awaitTermination(2, TimeUnit.SECONDS));
        assertEquals(1, loads.get());
    }

    @Test
    void celebrityPostsAreMergedOnReadAndNormalPostsArePushedOnWrite() {
        DenormalizationDemo.FeedStore feeds = new DenormalizationDemo.FeedStore();
        feeds.publish("normal", "p1", List.of("follower"), false);
        feeds.publish("celebrity", "p2", List.of("follower"), true);
        assertEquals(List.of("p1", "p2"), feeds.read("follower", List.of("celebrity")));
        assertEquals(List.of(), feeds.read("other", List.of()));
    }

    @Test
    void shardRoutesUserToSameShardForReadsAndWrites() {
        ShardingDemo.UserShards users = new ShardingDemo.UserShards(4);
        users.put("u-1", "Asha");
        assertEquals("Asha", users.get("u-1"));
        assertTrue(users.shardFor("u-1") >= 0 && users.shardFor("u-1") < 4);
    }
}
