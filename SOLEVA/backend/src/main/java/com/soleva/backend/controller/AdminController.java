package com.soleva.backend.controller;

import com.soleva.backend.dto.ProductDTO;
import com.soleva.backend.entity.User;
import com.soleva.backend.repository.CategoryRepository;
import com.soleva.backend.repository.StockHistoryRepository;
import com.soleva.backend.repository.ProductVariantRepository;
import com.soleva.backend.service.DashboardService;
import com.soleva.backend.service.OrderService;
import com.soleva.backend.service.ProductService;
import com.soleva.backend.dto.OrderDTO;
import com.soleva.backend.dto.DashboardDTO;
import com.soleva.backend.dto.CouponDTO;
import com.soleva.backend.entity.*;
import com.soleva.backend.exception.*;
import com.soleva.backend.repository.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final ProductService productService;
    private final OrderService orderService;
    private final DashboardService dashboardService;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final CouponRepository couponRepository;
    private final ProductVariantRepository variantRepository;
    private final StockHistoryRepository stockHistoryRepository;
    private final ReviewRepository reviewRepository;

    @Value("${app.low-stock-threshold}")
    private int lowStockThreshold;

    // === DASHBOARD ===
    @GetMapping("/dashboard")
    public ResponseEntity<DashboardDTO.Stats> getDashboard() {
        return ResponseEntity.ok(dashboardService.getStats());
    }

    @GetMapping("/dashboard/revenue")
    public ResponseEntity<DashboardDTO.RevenueData> getRevenue(
            @RequestParam(defaultValue = "2026") int year) {
        return ResponseEntity.ok(dashboardService.getMonthlyRevenue(year));
    }

    @GetMapping("/dashboard/recent-orders")
    public ResponseEntity<List<OrderDTO.Response>> getRecentOrders() {
        return ResponseEntity.ok(orderService.getAllOrders(null, null, 0, 10).getContent());
    }

    @GetMapping("/dashboard/best-selling")
    public ResponseEntity<List<ProductDTO.Summary>> getBestSelling() {
        return ResponseEntity.ok(productService.getBestSellers());
    }

    // === PRODUCT MANAGEMENT ===
    @GetMapping("/products")
    public ResponseEntity<Page<ProductDTO.Response>> getProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String stockStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(productService.getAllProductsForAdmin(search, categoryId, stockStatus, page, size));
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<ProductDTO.Response> getProduct(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @PostMapping("/products")
    public ResponseEntity<ProductDTO.Response> createProduct(@Valid @RequestBody ProductDTO.Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(request));
    }

    @PutMapping("/products/{id}")
    public ResponseEntity<ProductDTO.Response> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductDTO.Request request) {
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/products/{id}/images")
    public ResponseEntity<Void> uploadImages(
            @PathVariable Long id,
            @RequestParam("files") MultipartFile[] files,
            @RequestParam(defaultValue = "false") boolean clearExisting) throws Exception {
        productService.uploadProductImages(id, files, clearExisting);
        return ResponseEntity.ok().build();
    }

    // === VARIANT/STOCK MANAGEMENT ===
    @PutMapping("/variants/{variantId}/stock")
    public ResponseEntity<Void> updateStock(
            @PathVariable Long variantId,
            @RequestParam int quantity,
            @AuthenticationPrincipal User admin) {
        productService.updateVariantStock(variantId, quantity, admin.getEmail());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/variants/{variantId}/history")
    public ResponseEntity<Page<?>> getStockHistory(
            @PathVariable Long variantId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(stockHistoryRepository.findByVariantId(
            variantId, PageRequest.of(page, size, Sort.by("createdAt").descending())));
    }

    @GetMapping("/inventory")
    public ResponseEntity<DashboardDTO.InventoryStats> getInventory() {
        return ResponseEntity.ok(dashboardService.getInventoryStats());
    }

    @GetMapping("/inventory/low-stock")
    public ResponseEntity<List<ProductVariant>> getLowStock() {
        return ResponseEntity.ok(variantRepository.findLowStockVariants(lowStockThreshold));
    }

    @GetMapping("/inventory/out-of-stock")
    public ResponseEntity<List<ProductVariant>> getOutOfStock() {
        return ResponseEntity.ok(variantRepository.findOutOfStockVariants());
    }

    // === CATEGORY MANAGEMENT ===
    @GetMapping("/categories")
    public ResponseEntity<List<Category>> getCategories() {
        return ResponseEntity.ok(categoryRepository.findAll());
    }

    @PostMapping("/categories")
    public ResponseEntity<Category> createCategory(@RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        String description = (String) body.get("description");
        String slug = name.toLowerCase().replaceAll("[^a-z0-9\\s]", "").replaceAll("\\s+", "-");
        Category cat = Category.builder().name(name).slug(slug).description(description).active(true).build();
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryRepository.save(cat));
    }

    @PutMapping("/categories/{id}")
    public ResponseEntity<Category> updateCategory(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Category cat = categoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Category", id));
        cat.setName((String) body.get("name"));
        if (body.get("description") != null) cat.setDescription((String) body.get("description"));
        if (body.get("active") != null) cat.setActive((Boolean) body.get("active"));
        if (body.get("displayOrder") != null) cat.setDisplayOrder((Integer) body.get("displayOrder"));
        return ResponseEntity.ok(categoryRepository.save(cat));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        Category cat = categoryRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Category", id));
        if (!cat.getProducts().isEmpty()) throw new BadRequestException("Cannot delete category with products");
        categoryRepository.delete(cat);
        return ResponseEntity.noContent().build();
    }

    // === ORDER MANAGEMENT ===
    @GetMapping("/orders")
    public ResponseEntity<Page<OrderDTO.Response>> getOrders(
            @RequestParam(required = false) Order.OrderStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(orderService.getAllOrders(status, search, page, size));
    }

    @PutMapping("/orders/{id}/status")
    public ResponseEntity<OrderDTO.Response> updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody OrderDTO.UpdateStatusRequest request) {
        return ResponseEntity.ok(orderService.updateOrderStatus(id, request));
    }

    // === CUSTOMER MANAGEMENT ===
    @GetMapping("/customers")
    public ResponseEntity<Page<User>> getCustomers(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(userRepository.findCustomers(
            search, PageRequest.of(page, size, Sort.by("createdAt").descending())));
    }

    @PutMapping("/customers/{id}/toggle-active")
    public ResponseEntity<Void> toggleCustomerActive(@PathVariable Long id) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));
        if (user.getRole() == User.Role.ADMIN) throw new BadRequestException("Cannot deactivate admin");
        user.setActive(!user.getActive());
        userRepository.save(user);
        return ResponseEntity.ok().build();
    }

    // === COUPON MANAGEMENT ===
    @GetMapping("/coupons")
    public ResponseEntity<List<Coupon>> getCoupons() {
        return ResponseEntity.ok(couponRepository.findAll());
    }

    @PostMapping("/coupons")
    public ResponseEntity<Coupon> createCoupon(@Valid @RequestBody CouponDTO.Request request) {
        if (couponRepository.existsByCode(request.getCode().toUpperCase())) {
            throw new BadRequestException("Coupon code already exists");
        }
        Coupon coupon = Coupon.builder()
            .code(request.getCode().toUpperCase())
            .description(request.getDescription())
            .discountType(Coupon.DiscountType.valueOf(request.getDiscountType()))
            .discountValue(request.getDiscountValue())
            .minimumOrderAmount(request.getMinimumOrderAmount())
            .maximumDiscountAmount(request.getMaximumDiscountAmount())
            .active(request.getActive())
            .expiryDate(request.getExpiryDate())
            .usageLimit(request.getUsageLimit() != null ? request.getUsageLimit() : 0)
            .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(couponRepository.save(coupon));
    }

    @PutMapping("/coupons/{id}")
    public ResponseEntity<Coupon> updateCoupon(@PathVariable Long id, @RequestBody CouponDTO.Request request) {
        Coupon coupon = couponRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Coupon", id));
        coupon.setDescription(request.getDescription());
        coupon.setDiscountType(Coupon.DiscountType.valueOf(request.getDiscountType()));
        coupon.setDiscountValue(request.getDiscountValue());
        coupon.setMinimumOrderAmount(request.getMinimumOrderAmount());
        coupon.setMaximumDiscountAmount(request.getMaximumDiscountAmount());
        coupon.setActive(request.getActive());
        coupon.setExpiryDate(request.getExpiryDate());
        if (request.getUsageLimit() != null) coupon.setUsageLimit(request.getUsageLimit());
        return ResponseEntity.ok(couponRepository.save(coupon));
    }

    @DeleteMapping("/coupons/{id}")
    public ResponseEntity<Void> deleteCoupon(@PathVariable Long id) {
        Coupon coupon = couponRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Coupon", id));
        couponRepository.delete(coupon);
        return ResponseEntity.noContent().build();
    }

    // === REVIEWS ===
    @GetMapping("/reviews")
    public ResponseEntity<Page<Review>> getReviews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(reviewRepository.findAll(
            PageRequest.of(page, size, Sort.by("createdAt").descending())));
    }

    @PutMapping("/reviews/{id}/approve")
    public ResponseEntity<Void> approveReview(@PathVariable Long id) {
        Review review = reviewRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Review", id));
        review.setApproved(true);
        reviewRepository.save(review);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> deleteReview(@PathVariable Long id) {
        reviewRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
