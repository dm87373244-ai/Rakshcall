package com.soleva.backend.controller;

import com.soleva.backend.dto.ProductDTO;
import com.soleva.backend.repository.ProductVariantRepository;
import com.soleva.backend.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ProductVariantRepository variantRepository;

    @GetMapping
    public ResponseEntity<Page<ProductDTO.Summary>> getProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "newest") String sortBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(productService.getProducts(
            search, categoryId, gender, brand, minPrice, maxPrice, sortBy, page, size));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<ProductDTO.Response> getBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(productService.getProductBySlug(slug));
    }

    @GetMapping("/featured")
    public ResponseEntity<List<ProductDTO.Summary>> getFeatured() {
        return ResponseEntity.ok(productService.getFeaturedProducts());
    }

    @GetMapping("/best-sellers")
    public ResponseEntity<List<ProductDTO.Summary>> getBestSellers() {
        return ResponseEntity.ok(productService.getBestSellers());
    }

    @GetMapping("/new-arrivals")
    public ResponseEntity<List<ProductDTO.Summary>> getNewArrivals() {
        return ResponseEntity.ok(productService.getNewArrivals());
    }

    @GetMapping("/trending")
    public ResponseEntity<List<ProductDTO.Summary>> getTrending() {
        return ResponseEntity.ok(productService.getTrending());
    }

    @GetMapping("/brands")
    public ResponseEntity<List<String>> getBrands() {
        return ResponseEntity.ok(productService.getAllBrands());
    }

    @GetMapping("/sizes")
    public ResponseEntity<List<String>> getSizes() {
        return ResponseEntity.ok(List.of("UK 5", "UK 6", "UK 7", "UK 8", "UK 9", "UK 10", "UK 11", "UK 12"));
    }

    @GetMapping("/{productId}/available-sizes")
    public ResponseEntity<Map<String, Object>> getAvailableSizes(@PathVariable Long productId) {
        List<String> sizes = variantRepository.findAvailableSizesByProductId(productId);
        List<String> colors = variantRepository.findAvailableColorsByProductId(productId);
        return ResponseEntity.ok(Map.of("sizes", sizes, "colors", colors));
    }
}
