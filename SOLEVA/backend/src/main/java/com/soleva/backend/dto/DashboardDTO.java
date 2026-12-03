package com.soleva.backend.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class DashboardDTO {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Stats {
        private long totalProducts;
        private long totalOrders;
        private long totalCustomers;
        private long pendingOrders;
        private long lowStockProducts;
        private long outOfStockProducts;
        private BigDecimal totalRevenue;
        private BigDecimal monthlyRevenue;
        private long totalStockUnits;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevenueData {
        private List<String> months;
        private List<BigDecimal> revenue;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InventoryStats {
        private long totalProducts;
        private long inStockProducts;
        private long lowStockProducts;
        private long outOfStockProducts;
        private Long totalStockUnits;
        private int lowStockThreshold;
    }
}
