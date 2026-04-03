package com.example.inventory;

/**
 * A beginner's approach to concurrency: using a single global lock.
 * This leads to extreme lock contention under high load and causes
 * threads to block, waiting for a single monitor. It also forces
 * sequence constraints on the CPU, causing cache invalidations 
 * and pipeline stalls.
 */
public class GlobalLockInventory implements Inventory {
    private long stock;

    public GlobalLockInventory(long initialStock) {
        this.stock = initialStock;
    }

    @Override
    public synchronized void addStock(int amount) {
        this.stock += amount;
    }

    @Override
    public synchronized void purchaseItem(int threadId) {
        if (this.stock > 0) {
            this.stock--;
        }
    }

    @Override
    public synchronized long getTotalStock() {
        return this.stock;
    }
}
