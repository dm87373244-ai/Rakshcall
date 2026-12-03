package com.soleva.backend.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public class CartDTO {

    @Data
    public static class AddItemRequest {
        @NotNull private Long productId;
        @NotNull private Long variantId;
        @NotNull @Min(1) @Max(10) private Integer quantity;
    }

    @Data
    public static class UpdateItemRequest {
        @NotNull @Min(1) @Max(10) private Integer quantity;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long cartId;
        private List<CartItemResponse> items;
        private BigDecimal subtotal;
        private int totalItems;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CartItemResponse {
        private Long cartItemId;
        private Long productId;
        private String productName;
        private String productSlug;
        private String productImage;
        private Long variantId;
        private String size;
        private String color;
        private String variantSku;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal lineTotal;
        private Integer maxQuantity;
    }

    @Data
    public static class ApplyCouponRequest {
        @NotBlank private String couponCode;
        @NotNull private BigDecimal subtotal;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CouponResponse {
        private String code;
        private BigDecimal discountAmount;
        private String message;
    }
}
