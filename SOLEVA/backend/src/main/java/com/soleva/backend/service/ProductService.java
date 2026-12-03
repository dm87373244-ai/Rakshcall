package com.soleva.backend.service;

import com.soleva.backend.dto.ProductDTO;
import com.soleva.backend.entity.*;
import com.soleva.backend.exception.BadRequestException;
import com.soleva.backend.exception.ResourceNotFoundException;
import com.soleva.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductVariantRepository variantRepository;
    private final StockHistoryRepository stockHistoryRepository;

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Value("${app.low-stock-threshold}")
    private int lowStockThreshold;

    // ===================== PUBLIC METHODS =====================

    public Page<ProductDTO.Summary> getProducts(String search, Long categoryId, String gender,
                                                 String brand, BigDecimal minPrice, BigDecimal maxPrice,
                                                 String sortBy, int page, int size) {
        Sort sort = switch (sortBy != null ? sortBy : "newest") {
            case "price_asc" -> Sort.by("price").ascending();
            case "price_desc" -> Sort.by("price").descending();
            case "popular" -> Sort.by("soldCount").descending();
            case "rating" -> Sort.by("avgRating").descending();
            default -> Sort.by("createdAt").descending();
        };

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Product> products = productRepository.findWithFilters(
            search, categoryId, gender, brand, minPrice, maxPrice, pageable);

        return products.map(this::toSummary);
    }

    public ProductDTO.Response getProductBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return toResponse(product);
    }

    public ProductDTO.Response getProductById(Long id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product", id));
        return toResponse(product);
    }

    public List<ProductDTO.Summary> getFeaturedProducts() {
        return productRepository.findFeaturedProducts(PageRequest.of(0, 8))
            .stream().map(this::toSummary).collect(Collectors.toList());
    }

    public List<ProductDTO.Summary> getBestSellers() {
        return productRepository.findBestSellers(PageRequest.of(0, 8))
            .stream().map(this::toSummary).collect(Collectors.toList());
    }

    public List<ProductDTO.Summary> getNewArrivals() {
        return productRepository.findNewArrivals(PageRequest.of(0, 8))
            .stream().map(this::toSummary).collect(Collectors.toList());
    }

    public List<ProductDTO.Summary> getTrending() {
        return productRepository.findTrending(PageRequest.of(0, 8))
            .stream().map(this::toSummary).collect(Collectors.toList());
    }

    public List<String> getAllBrands() {
        return productRepository.findAllBrands();
    }

    // ===================== ADMIN METHODS =====================

    @Transactional
    public ProductDTO.Response createProduct(ProductDTO.Request request) {
        Category category = categoryRepository.findById(request.getCategoryId())
            .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId()));

        String sku = generateSku(request.getBrand(), request.getName());
        String slug = generateSlug(request.getName());

        Product product = Product.builder()
            .sku(sku)
            .name(request.getName())
            .slug(slug)
            .brand(request.getBrand())
            .description(request.getDescription())
            .price(request.getPrice())
            .discountedPrice(request.getDiscountedPrice())
            .gender(request.getGender())
            .category(category)
            .active(request.getActive())
            .featured(request.getFeatured())
            .bestSeller(request.getBestSeller())
            .newArrival(request.getNewArrival())
            .build();

        productRepository.save(product);

        // Create variants
        for (ProductDTO.VariantRequest vr : request.getVariants()) {
            String variantSku = sku + "-" + vr.getSize() + "-" + vr.getColor().replaceAll("\\s+", "").toUpperCase();
            ProductVariant variant = ProductVariant.builder()
                .product(product)
                .variantSku(variantSku)
                .size(vr.getSize())
                .color(vr.getColor())
                .stockQuantity(vr.getStockQuantity())
                .build();
            variant.updateStockStatus(lowStockThreshold);
            variantRepository.save(variant);

            // Record stock history
            if (vr.getStockQuantity() > 0) {
                recordStockHistory(product, variant, 0, vr.getStockQuantity(),
                    StockHistory.ChangeType.STOCK_ADDED, "Initial stock", null, "ADMIN");
            }
        }

        return toResponse(productRepository.findById(product.getId()).get());
    }

    @Transactional
    public ProductDTO.Response updateProduct(Long id, ProductDTO.Request request) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product", id));

        Category category = categoryRepository.findById(request.getCategoryId())
            .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId()));

        product.setName(request.getName());
        product.setSlug(generateSlug(request.getName()));
        product.setBrand(request.getBrand());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setDiscountedPrice(request.getDiscountedPrice());
        product.setGender(request.getGender());
        product.setCategory(category);
        product.setActive(request.getActive());
        product.setFeatured(request.getFeatured());
        product.setBestSeller(request.getBestSeller());
        product.setNewArrival(request.getNewArrival());

        productRepository.save(product);
        return toResponse(product);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product", id));
        productRepository.delete(product);
    }

    @Transactional
    public void uploadProductImages(Long productId, MultipartFile[] files, boolean clearExisting) throws Exception {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        if (clearExisting) {
            product.getImages().clear();
        }

        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        boolean isFirst = product.getImages().isEmpty();
        for (MultipartFile file : files) {
            String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Path filepath = uploadPath.resolve(filename);
            Files.copy(file.getInputStream(), filepath, StandardCopyOption.REPLACE_EXISTING);

            ProductImage image = ProductImage.builder()
                .product(product)
                .imageUrl("/uploads/images/" + filename)
                .isPrimary(isFirst)
                .displayOrder(product.getImages().size())
                .build();
            product.getImages().add(image);
            isFirst = false;
        }
        productRepository.save(product);
    }

    @Transactional
    public void updateVariantStock(Long variantId, int newQuantity, String changedBy) {
        ProductVariant variant = variantRepository.findById(variantId)
            .orElseThrow(() -> new ResourceNotFoundException("Variant", variantId));

        int previous = variant.getStockQuantity();
        variant.setStockQuantity(newQuantity);
        variant.updateStockStatus(lowStockThreshold);
        variantRepository.save(variant);

        recordStockHistory(variant.getProduct(), variant, previous, newQuantity,
            StockHistory.ChangeType.MANUAL_UPDATE, "Manual stock update", null, changedBy);
    }

    // ===================== INTERNAL METHODS =====================

    @Transactional
    public void decreaseStock(ProductVariant variant, int quantity, String orderNumber) {
        int previous = variant.getStockQuantity();
        int newQty = previous - quantity;
        if (newQty < 0) throw new com.soleva.backend.exception.InsufficientStockException(
            "Insufficient stock for variant: " + variant.getVariantSku());

        variant.setStockQuantity(newQty);
        variant.updateStockStatus(lowStockThreshold);
        variantRepository.save(variant);

        recordStockHistory(variant.getProduct(), variant, previous, newQty,
            StockHistory.ChangeType.ORDER_PLACED, "Order placed", orderNumber, "SYSTEM");
    }

    @Transactional
    public void increaseStock(ProductVariant variant, int quantity, String orderNumber) {
        int previous = variant.getStockQuantity();
        int newQty = previous + quantity;
        variant.setStockQuantity(newQty);
        variant.updateStockStatus(lowStockThreshold);
        variantRepository.save(variant);

        recordStockHistory(variant.getProduct(), variant, previous, newQty,
            StockHistory.ChangeType.ORDER_CANCELLED, "Order cancelled/stock restored", orderNumber, "SYSTEM");
    }

    private void recordStockHistory(Product product, ProductVariant variant,
                                     int previous, int newQty, StockHistory.ChangeType type,
                                     String reason, String referenceId, String changedBy) {
        StockHistory history = StockHistory.builder()
            .product(product)
            .variant(variant)
            .previousQuantity(previous)
            .newQuantity(newQty)
            .changeAmount(newQty - previous)
            .changeType(type)
            .reason(reason)
            .referenceId(referenceId)
            .changedBy(changedBy)
            .build();
        stockHistoryRepository.save(history);
    }

    // ===================== MAPPERS =====================

    public ProductDTO.Response toResponse(Product p) {
        List<String> images = p.getImages().stream()
            .sorted(Comparator.comparing(ProductImage::getDisplayOrder))
            .map(ProductImage::getImageUrl).collect(Collectors.toList());

        String primaryImage = p.getImages().stream()
            .filter(ProductImage::getIsPrimary)
            .map(ProductImage::getImageUrl)
            .findFirst()
            .orElse(images.isEmpty() ? null : images.get(0));

        List<ProductDTO.VariantResponse> variants = p.getVariants().stream()
            .map(v -> ProductDTO.VariantResponse.builder()
                .id(v.getId()).variantSku(v.getVariantSku())
                .size(v.getSize()).color(v.getColor())
                .stockQuantity(v.getStockQuantity()).stockStatus(v.getStockStatus())
                .build())
            .collect(Collectors.toList());

        int totalStock = p.getVariants().stream().mapToInt(ProductVariant::getStockQuantity).sum();
        String stockStatus = totalStock == 0 ? "OUT_OF_STOCK" : totalStock <= lowStockThreshold ? "LOW_STOCK" : "IN_STOCK";

        Integer discPct = null;
        if (p.getDiscountedPrice() != null && p.getPrice().compareTo(BigDecimal.ZERO) > 0) {
            discPct = p.getPrice().subtract(p.getDiscountedPrice())
                .multiply(BigDecimal.valueOf(100))
                .divide(p.getPrice(), 0, RoundingMode.HALF_UP).intValue();
        }

        return ProductDTO.Response.builder()
            .id(p.getId()).sku(p.getSku()).name(p.getName()).slug(p.getSlug())
            .brand(p.getBrand()).description(p.getDescription())
            .price(p.getPrice()).discountedPrice(p.getDiscountedPrice())
            .discountPercentage(discPct)
            .gender(p.getGender())
            .categoryName(p.getCategory() != null ? p.getCategory().getName() : null)
            .categoryId(p.getCategory() != null ? p.getCategory().getId() : null)
            .active(p.getActive()).featured(p.getFeatured())
            .bestSeller(p.getBestSeller()).newArrival(p.getNewArrival())
            .soldCount(p.getSoldCount()).avgRating(p.getAvgRating()).reviewCount(p.getReviewCount())
            .totalStock(totalStock).stockStatus(stockStatus)
            .images(images).primaryImage(primaryImage).variants(variants)
            .createdAt(p.getCreatedAt()).updatedAt(p.getUpdatedAt())
            .build();
    }

    public ProductDTO.Summary toSummary(Product p) {
        String primaryImage = p.getImages().stream()
            .filter(ProductImage::getIsPrimary).map(ProductImage::getImageUrl).findFirst()
            .orElse(p.getImages().isEmpty() ? null : p.getImages().get(0).getImageUrl());

        int totalStock = p.getVariants().stream().mapToInt(ProductVariant::getStockQuantity).sum();
        String stockStatus = totalStock == 0 ? "OUT_OF_STOCK" : totalStock <= lowStockThreshold ? "LOW_STOCK" : "IN_STOCK";

        Integer discPct = null;
        if (p.getDiscountedPrice() != null && p.getPrice().compareTo(BigDecimal.ZERO) > 0) {
            discPct = p.getPrice().subtract(p.getDiscountedPrice())
                .multiply(BigDecimal.valueOf(100))
                .divide(p.getPrice(), 0, RoundingMode.HALF_UP).intValue();
        }

        return ProductDTO.Summary.builder()
            .id(p.getId()).name(p.getName()).brand(p.getBrand())
            .price(p.getPrice()).discountedPrice(p.getDiscountedPrice())
            .discountPercentage(discPct)
            .primaryImage(primaryImage).avgRating(p.getAvgRating())
            .reviewCount(p.getReviewCount()).slug(p.getSlug())
            .bestSeller(p.getBestSeller()).newArrival(p.getNewArrival())
            .totalStock(totalStock).stockStatus(stockStatus)
            .build();
    }

    private String generateSku(String brand, String name) {
        String brandPart = brand.replaceAll("[^A-Za-z0-9]", "").toUpperCase().substring(0, Math.min(3, brand.length()));
        String namePart = name.replaceAll("[^A-Za-z0-9]", "").toUpperCase().substring(0, Math.min(3, name.length()));
        String uniquePart = String.valueOf(System.currentTimeMillis()).substring(8);
        String sku = brandPart + namePart + uniquePart;
        // Ensure uniqueness
        while (productRepository.existsBySku(sku)) {
            sku = brandPart + namePart + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        }
        return sku;
    }

    private String generateSlug(String name) {
        String slug = name.toLowerCase().replaceAll("[^a-z0-9\\s]", "").replaceAll("\\s+", "-");
        String base = slug;
        int counter = 1;
        while (productRepository.findBySlug(slug).isPresent()) {
            slug = base + "-" + counter++;
        }
        return slug;
    }

    public Page<ProductDTO.Response> getAllProductsForAdmin(String search, Long categoryId, String stockStatus, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Product> products = productRepository.findWithFilters(search, categoryId, null, null, null, null, pageable);
        return products.map(this::toResponse);
    }
}
