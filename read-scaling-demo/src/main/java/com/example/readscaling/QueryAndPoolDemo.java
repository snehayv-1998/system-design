package com.example.readscaling;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

public final class QueryAndPoolDemo {
    private QueryAndPoolDemo() {}

    public static void run() throws InterruptedException {
        System.out.println("\n=== Layer 1: Query and database optimization ===");

        int rows = 120_000;
        List<Product> products = IntStream.range(0, rows)
            .mapToObj(id -> new Product(id, id % 100 == 0 ? "book" : "other", "product-" + id))
            .toList();

        long fullScanVisits = products.stream().filter(product -> product.category().equals("book")).count();

        TreeMap<String, List<Product>> categoryIndex = new TreeMap<>();
        for (Product product : products) {
            categoryIndex.computeIfAbsent(product.category(), ignored -> new ArrayList<>()).add(product);
        }
        List<Product> indexedResults = categoryIndex.getOrDefault("book", List.of());
        System.out.printf("Category filter: full scan visits %,d rows; category index returns %,d matching rows.%n",
            rows, indexedResults.size());
        System.out.println("A covering index stores the selected columns in the index, avoiding extra table-row lookups.");

        int pageSize = 20;
        int offset = 100_000;
        TreeMap<Integer, Integer> idsByKey = new TreeMap<>();
        IntStream.range(0, rows).forEach(id -> idsByKey.put(id, id));
        List<Integer> offsetPage = idsByKey.values().stream().skip(offset).limit(pageSize).toList();
        List<Integer> keysetPage = new ArrayList<>(
            idsByKey.tailMap(offset - 1, false).values().stream().limit(pageSize).toList());
        System.out.printf("OFFSET page reads/discards about %,d entries; keyset page returns %d after id=%d.%n",
            offset + pageSize, keysetPage.size(), offset - 1);
        System.out.println("Keyset SQL shape: WHERE id > :lastSeenId ORDER BY id LIMIT 20");
        if (offsetPage.size() != keysetPage.size()) {
            throw new IllegalStateException("Pagination examples returned different page sizes");
        }

        int maxConnections = 3;
        Semaphore poolSlots = new Semaphore(maxConnections);
        AtomicInteger active = new AtomicInteger();
        AtomicInteger peak = new AtomicInteger();
        ExecutorService clients = Executors.newFixedThreadPool(12);
        for (int i = 0; i < 12; i++) {
            clients.submit(() -> {
                boolean acquired = false;
                try {
                    poolSlots.acquire();
                    acquired = true;
                    int nowActive = active.incrementAndGet();
                    peak.accumulateAndGet(nowActive, Math::max);
                    Thread.sleep(15);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } finally {
                    if (acquired) {
                        active.decrementAndGet();
                        poolSlots.release();
                    }
                }
            });
        }
        clients.shutdown();
        while (!clients.isTerminated()) {
            Thread.sleep(5);
        }
        System.out.printf("Bounded connection pool: 12 clients shared at most %d active DB connections.%n", peak.get());
    }

    public record Product(int id, String category, String name) {}
}
