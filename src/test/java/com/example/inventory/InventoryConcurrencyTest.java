package com.example.inventory;

import org.junit.jupiter.api.Test;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A concurrency test to demonstrate the performance difference
 * between a globally locked approach and a sharded (partitioned) approach.
 */
public class InventoryConcurrencyTest {

    private static final int NUM_THREADS = 8;
    private static final int PURCHASES_PER_THREAD = 1_000_000;
    private static final long INITIAL_STOCK = 10_000_000L;

    @Test
    public void testGlobalLockVsShardedPerformance() throws InterruptedException {
        System.out.println("====== Concurrency Performance Demonstration ======");
        System.out.println("Simulating High-Throughput Inventory System...");
        System.out.println("Threads: " + NUM_THREADS);
        System.out.println("Total Purchases Attempted: " + (NUM_THREADS * PURCHASES_PER_THREAD));
        System.out.println("---------------------------------------------------");

        // Test 1: Global Lock (The "Bad" Approach)
        Inventory globalInventory = new GlobalLockInventory(INITIAL_STOCK);
        long globalLockTimeMs = runConcurrencyTest(globalInventory);
        System.out.println(" Global Lock Strategy   : " + globalLockTimeMs + " ms");

        // Test 2: Sharded Inventory (The "Big Tech" Approach)
        // Creating as many shards as threads to minimize contention
        Inventory shardedInventory = new ShardedInventory(INITIAL_STOCK, NUM_THREADS);
        long shardedTimeMs = runConcurrencyTest(shardedInventory);
        System.out.println("Sharded Strategy       : " + shardedTimeMs + " ms");
        
        System.out.println("---------------------------------------------------");
        
        double speedup = (double) globalLockTimeMs / shardedTimeMs;
        System.out.printf("Performance Gain: %.2fx faster!%n", speedup);
        System.out.println("===================================================");

        assertTrue(shardedTimeMs < globalLockTimeMs, 
            "Sharded approach should be significantly faster than global lock");
    }

    private long runConcurrencyTest(Inventory inventory) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(NUM_THREADS);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(NUM_THREADS);

        for (int i = 0; i < NUM_THREADS; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    startLatch.await(); // Wait for all threads to be ready
                    for (int j = 0; j < PURCHASES_PER_THREAD; j++) {
                        inventory.purchaseItem(threadId);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    endLatch.countDown();
                }
            });
        }

        long startTime = System.nanoTime();
        startLatch.countDown(); // Go!
        endLatch.await();       // Wait for all threads to finish
        long endTime = System.nanoTime();

        executor.shutdown();
        return (endTime - startTime) / 1_000_000; // Convert to milliseconds
    }
}
