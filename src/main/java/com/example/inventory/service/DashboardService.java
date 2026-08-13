package com.example.inventory.service;

import com.example.inventory.model.Product;
import com.example.inventory.model.StockTransaction;
import com.example.inventory.repository.ProductRepository;
import com.example.inventory.repository.StockTransactionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private final ProductRepository productRepository;
    private final StockTransactionRepository transactionRepository;

    public DashboardService(ProductRepository productRepository,
                            StockTransactionRepository transactionRepository) {
        this.productRepository = productRepository;
        this.transactionRepository = transactionRepository;
    }

    public Map<String, Object> stats() {
        List<Product> products = productRepository.findAll();
        List<Product> lowStock = productRepository.findLowStockProducts();

        BigDecimal totalValue = products.stream()
                .map(p -> p.getPrice().multiply(BigDecimal.valueOf(p.getQuantityOnHand())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalUnits = products.stream().mapToInt(Product::getQuantityOnHand).sum();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalProducts", products.size());
        stats.put("lowStockCount", lowStock.size());
        stats.put("totalUnits", totalUnits);
        stats.put("inventoryValue", totalValue);
        stats.put("recentTransactions", transactionRepository.findTop10ByOrderByCreatedAtDesc());
        return stats;
    }
}