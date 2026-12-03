package com.soleva.backend.service;

import com.soleva.backend.dto.DashboardDTO;
import com.soleva.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    @Value("${app.low-stock-threshold}")
    private int lowStockThreshold;

    public DashboardDTO.Stats getStats() {
        BigDecimal totalRevenue = orderRepository.getTotalRevenue();
        LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
        BigDecimal monthlyRevenue = orderRepository.getRevenueBetween(monthStart, LocalDateTime.now());

        return DashboardDTO.Stats.builder()
            .totalProducts(productRepository.countTotalProducts())
            .totalOrders(orderRepository.countTotalOrders())
            .totalCustomers(userRepository.countCustomers())
            .pendingOrders(orderRepository.countPendingOrders())
            .lowStockProducts(productRepository.countLowStockProducts(lowStockThreshold))
            .outOfStockProducts(productRepository.countOutOfStockProducts())
            .totalRevenue(totalRevenue != null ? totalRevenue : BigDecimal.ZERO)
            .monthlyRevenue(monthlyRevenue != null ? monthlyRevenue : BigDecimal.ZERO)
            .totalStockUnits(productRepository.getTotalStockUnits() != null ? productRepository.getTotalStockUnits() : 0)
            .build();
    }

    public DashboardDTO.RevenueData getMonthlyRevenue(int year) {
        List<Object[]> data = orderRepository.getMonthlyRevenue(year);
        String[] monthNames = {"Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"};
        BigDecimal[] revenue = new BigDecimal[12];
        Arrays.fill(revenue, BigDecimal.ZERO);

        for (Object[] row : data) {
            int month = ((Number) row[0]).intValue() - 1;
            revenue[month] = (BigDecimal) row[1];
        }

        return DashboardDTO.RevenueData.builder()
            .months(Arrays.asList(monthNames))
            .revenue(Arrays.asList(revenue))
            .build();
    }

    public DashboardDTO.InventoryStats getInventoryStats() {
        long total = productRepository.countTotalProducts();
        long outOfStock = productRepository.countOutOfStockProducts();
        long lowStock = productRepository.countLowStockProducts(lowStockThreshold);
        long inStock = total - outOfStock - lowStock;
        Long totalUnits = productRepository.getTotalStockUnits();

        return DashboardDTO.InventoryStats.builder()
            .totalProducts(total)
            .inStockProducts(inStock)
            .lowStockProducts(lowStock)
            .outOfStockProducts(outOfStock)
            .totalStockUnits(totalUnits != null ? totalUnits : 0)
            .lowStockThreshold(lowStockThreshold)
            .build();
    }
}
