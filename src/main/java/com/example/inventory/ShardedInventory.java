package com.example.inventory;

import java.util.concurrent.atomic.AtomicLongArray;

/**
 * A highly scalable approach: Sharded Inventory (Partitioned Data).
 * Instead of locking the whole inventory, each thread/region operates
 * on its own shard. There is NO shared memory written to concurrently
 * by different threads, which almost eliminates CPU cache contention
 * and cache line bouncing.
 */
public class ShardedInventory implements Inventory {
    
    // We use padding conceptually by creating separate elements, 
    // although AtomicLongArray stores primitives close to each other.
    // For extreme performance, we'd add 64-byte padding to prevent 
    // False Sharing, but sharding alone is a massive upgrade over a 
    // global locking strategy.
    
    // We pad elements inside the array by multiplying the index by 16
    // (16 * 8 bytes = 128 bytes, which easily clears typical 64-byte cache lines).
    private static final int PADDING = 16;
    private final AtomicLongArray shardedStock;
    private final int numShards;

    public ShardedInventory(long initialTotalStock, int numShards) {
        this.numShards = numShards;
        // Allocate space with padding to avoid False Sharing
        this.shardedStock = new AtomicLongArray(numShards * PADDING);
        
        // Distribute initial stock evenly
        long perShardStock = initialTotalStock / numShards;
        for (int i = 0; i < numShards; i++) {
            this.shardedStock.set(i * PADDING, perShardStock);
        }
    }

    @Override
    public void addStock(int amount) {
        // Arbitrarily add stock to shard 0 for simplicity, or we could balance it
        shardedStock.addAndGet(0, amount);
    }

    @Override
    public void purchaseItem(int threadId) {
        // Hash the thread ID to a specific shard
        int shardIndex = (threadId % numShards) * PADDING;
        
        // Lock-free decrement using Compare-And-Swap (CAS)
        while (true) {
            long currentStock = shardedStock.get(shardIndex);
            if (currentStock <= 0) {
                return; // Out of stock on this shard
            }
            if (shardedStock.compareAndSet(shardIndex, currentStock, currentStock - 1)) {
                return; // Successfully purchased
            }
        }
    }

    @Override
    public long getTotalStock() {
        long total = 0;
        for (int i = 0; i < numShards; i++) {
            total += shardedStock.get(i * PADDING);
        }
        return total;
    }
}
