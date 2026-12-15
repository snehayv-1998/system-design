package com.example.readscaling;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ShardingDemo {
    private ShardingDemo() {}

    public static void run() {
        System.out.println("\n=== Layer 5: Read sharding and regional replicas ===");
        UserShards users = new UserShards(4);
        users.put("user-100", "Asha");
        users.put("user-101", "Noah");
        users.put("user-102", "Ira");
        for (String id : new String[] {"user-100", "user-101", "user-102"}) {
            System.out.printf("Read %s=%s from shard %d.%n", id, users.get(id), users.shardFor(id));
        }
        System.out.println("Regional reads: direct each user to the nearest healthy regional replica.");
        System.out.println("Shard routing key must be chosen carefully; changing shard count needs rebalancing.");
    }

    public static final class UserShards {
        private final List<Map<String, String>> shards;

        public UserShards(int shardCount) {
            if (shardCount < 1) throw new IllegalArgumentException("shardCount must be positive");
            shards = new ArrayList<>(shardCount);
            for (int i = 0; i < shardCount; i++) shards.add(new HashMap<>());
        }

        public void put(String id, String name) {
            shards.get(shardFor(id)).put(id, name);
        }

        public String get(String id) {
            return shards.get(shardFor(id)).get(id);
        }

        public int shardFor(String id) {
            return Math.floorMod(id.hashCode(), shards.size());
        }
    }
}
