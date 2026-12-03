package com.soleva.backend.dto;

import com.soleva.backend.entity.Order;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderDTO {

    @Data
    public static class PlaceOrderRequest {
        @NotNull private Long addressId;
        @NotNull private Order.PaymentMethod paymentMethod;
        private String couponCode;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private Long id;
        private String orderNumber;
        private List<OrderItemResponse> items;
        private AddressDTO.Response shippingAddress;
        private BigDecimal subtotal;
        private BigDecimal discountAmount;
        private BigDecimal shippingCost;
        private BigDecimal totalAmount;
        private String couponCode;
        private Order.OrderStatus status;
        private Order.PaymentMethod paymentMethod;
        private Order.PaymentStatus paymentStatus;
        private String razorpayOrderId;
        private String trackingNumber;
        private String notes;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private String customerName;
        private String customerEmail;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemResponse {
        private Long id;
        private Long productId;
        private String productName;
        private String productSku;
        private String size;
        private String color;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal totalPrice;
        private String productImageUrl;
    }

    @Data
    public static class UpdateStatusRequest {
        @NotNull private Order.OrderStatus status;
        private String trackingNumber;
        private String notes;
    }

    @Data
    public static class PaymentVerifyRequest {
        @NotBlank private String razorpayOrderId;
        @NotBlank private String razorpayPaymentId;
        @NotBlank private String razorpaySignature;
        @NotBlank private String orderNumber;
    }
}
