package com.example.inventory;

public interface Inventory {
    void addStock(int amount);
    void purchaseItem(int threadId);
    long getTotalStock();
}
