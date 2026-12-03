package com.soleva.backend.controller;

import com.soleva.backend.entity.*;
import com.soleva.backend.exception.*;
import com.soleva.backend.repository.*;
import com.soleva.backend.service.ProductService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;

    @GetMapping("/product/{productId}")
    public ResponseEntity<Page<Review>> getProductReviews(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(reviewRepository.findByProductIdAndApprovedTrue(
            productId, PageRequest.of(page, size, Sort.by("createdAt").descending())));
    }

    @PostMapping("/product/{productId}")
    public ResponseEntity<Review> addReview(
            @PathVariable Long productId,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ReviewRequest request) {

        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        // Check if user already reviewed
        reviewRepository.findByProductIdAndUserId(productId, user.getId())
            .ifPresent(r -> { throw new BadRequestException("You have already reviewed this product"); });

        Review review = Review.builder()
            .product(product).user(user)
            .rating(request.getRating()).title(request.getTitle()).comment(request.getComment())
            .approved(false).verified(false)
            .build();

        Review saved = reviewRepository.save(review);

        // Update product rating
        Double avg = reviewRepository.getAverageRating(productId);
        long count = reviewRepository.countApprovedReviews(productId);
        product.setAvgRating(avg != null ? avg : 0.0);
        product.setReviewCount((int) count);
        productRepository.save(product);

        return ResponseEntity.ok(saved);
    }

    @Data
    public static class ReviewRequest {
        @NotNull @Min(1) @Max(5)
        private Integer rating;
        @Size(max = 200) private String title;
        private String comment;
    }
}
