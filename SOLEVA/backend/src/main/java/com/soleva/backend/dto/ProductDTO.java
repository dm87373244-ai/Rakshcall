package com.soleva.backend.dto;

import com.soleva.backend.entity.Product;
import com.soleva.backend.entity.ProductVariant;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ProductDTO {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {
        @NotBlank(message = "Product name is required")
        @Size(max = 200)
        private String name;

        @NotBlank(message = "Brand is required")
        @Size(max = 100)
        private String brand;

        @NotBlank(message = "Description is required")
        private String description;

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        private BigDecimal price;

        private BigDecimal discountedPrice;

        @NotNull(message = "Category ID is required")
        private Long categoryId;

        @NotBlank(message = "Gender is required")
        private String gender;

        private Boolean active = true;
        private Boolean featured = false;
        private Boolean bestSeller = false;
        private Boolean newArrival = false;

        @NotEmpty(message = "At least one variant is required")
        private List<VariantRequest> variants;
    }

    @Data
    public static class VariantRequest {
        @NotBlank private String size;
        @NotBlank private String color;
        @NotNull @Min(0) private Integer stockQuantity;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private String sku;
        private String name;
        private String slug;
        private String brand;
        private String description;
        private BigDecimal price;
        private BigDecimal discountedPrice;
        private Integer discountPercentage;
        private String gender;
        private String categoryName;
        private Long categoryId;
        private Boolean active;
        private Boolean featured;
        private Boolean bestSeller;
        private Boolean newArrival;
        private Integer soldCount;
        private Double avgRating;
        private Integer reviewCount;
        private Integer totalStock;
        private String stockStatus;
        private List<String> images;
        private String primaryImage;
        private List<VariantResponse> variants;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariantResponse {
        private Long id;
        private String variantSku;
        private String size;
        private String color;
        private Integer stockQuantity;
        private ProductVariant.StockStatus stockStatus;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Summary {
        private Long id;
        private String name;
        private String brand;
        private BigDecimal price;
        private BigDecimal discountedPrice;
        private Integer discountPercentage;
        private String primaryImage;
        private Double avgRating;
        private Integer reviewCount;
        private String slug;
        private Boolean bestSeller;
        private Boolean newArrival;
        private Integer totalStock;
        private String stockStatus;
    }
}
