package com.example.readscaling;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public final class ReplicaRoutingDemo {
    private ReplicaRoutingDemo() {}

    public static void run() {
        System.out.println("\n=== Layer 2: Read replicas and consistency ===");
        Instant writeTime = Instant.parse("2026-01-01T00:00:00Z");
        ReplicaRouter router = new ReplicaRouter(Duration.ofSeconds(10));
        router.write("user-7", 42, writeTime);
        router.setReplicaVersion("replica-a", 7);
        router.setReplicaVersion("replica-b", 42);

        System.out.printf("Read immediately after write: %d from %s (read-your-writes window).%n",
            router.read("user-7", "replica-a", writeTime.plusSeconds(2)),
            router.lastRoute());
        System.out.printf("Read after window: %d from %s (session-pinned replica).%n",
            router.read("user-7", "replica-b", writeTime.plusSeconds(12)),
            router.lastRoute());
        router.setReplicaVersion("replica-b", 41);
        System.out.printf("Replica behind last observed version: %d from %s (fallback prevents backward read).%n",
            router.read("user-7", "replica-a", writeTime.plusSeconds(13)),
            router.lastRoute());
    }

    public static final class ReplicaRouter {
        private final Duration readYourWritesWindow;
        private final Map<String, Integer> primary = new HashMap<>();
        private final Map<String, Integer> replicas = new HashMap<>();
        private final Map<String, Instant> lastWrite = new HashMap<>();
        private final Map<String, Integer> lastSeen = new HashMap<>();
        private final Map<String, String> pinnedReplica = new HashMap<>();
        private String lastRoute;

        public ReplicaRouter(Duration readYourWritesWindow) {
            this.readYourWritesWindow = readYourWritesWindow;
        }

        public void write(String user, int version, Instant now) {
            primary.put(user, version);
            lastWrite.put(user, now);
        }

        public void setReplicaVersion(String replica, int version) {
            replicas.put(replica, version);
        }

        public int read(String user, String requestedReplica, Instant now) {
            int seen = lastSeen.getOrDefault(user, Integer.MIN_VALUE);
            if (lastWrite.containsKey(user)
                && Duration.between(lastWrite.get(user), now).compareTo(readYourWritesWindow) < 0) {
                lastRoute = "primary";
                int value = primary.getOrDefault(user, 0);
                lastSeen.put(user, value);
                return value;
            }

            String replica = pinnedReplica.computeIfAbsent(user, ignored -> requestedReplica);
            int replicaValue = replicas.getOrDefault(replica, 0);
            if (replicaValue < seen) {
                lastRoute = "primary (replica is behind session)";
                return primary.getOrDefault(user, 0);
            }
            lastRoute = replica;
            lastSeen.put(user, replicaValue);
            return replicaValue;
        }

        public String lastRoute() {
            return lastRoute;
        }
    }
}
