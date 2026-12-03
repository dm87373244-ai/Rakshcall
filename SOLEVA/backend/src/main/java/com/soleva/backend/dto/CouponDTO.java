package com.soleva.backend.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CouponDTO {

    @Data
    public static class Request {
        @NotBlank @Size(max = 50) private String code;
        private String description;
        @NotNull private String discountType; // PERCENTAGE or FIXED
        @NotNull @DecimalMin("0.01") private BigDecimal discountValue;
        private BigDecimal minimumOrderAmount;
        private BigDecimal maximumDiscountAmount;
        private Boolean active = true;
        private LocalDateTime expiryDate;
        private Integer usageLimit = 0;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private String code;
        private String description;
        private String discountType;
        private BigDecimal discountValue;
        private BigDecimal minimumOrderAmount;
        private BigDecimal maximumDiscountAmount;
        private Boolean active;
        private LocalDateTime expiryDate;
        private Integer usageLimit;
        private Integer usedCount;
        private LocalDateTime createdAt;
    }
}
