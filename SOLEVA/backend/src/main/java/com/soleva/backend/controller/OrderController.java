package com.soleva.backend.controller;

import com.soleva.backend.dto.OrderDTO;
import com.soleva.backend.entity.User;
import com.soleva.backend.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderDTO.Response> placeOrder(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody OrderDTO.PlaceOrderRequest request) {
        return ResponseEntity.ok(orderService.placeOrder(user.getId(), request));
    }

    @GetMapping
    public ResponseEntity<Page<OrderDTO.Response>> getMyOrders(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(orderService.getUserOrders(user.getId(), page, size));
    }

    @GetMapping("/{orderNumber}")
    public ResponseEntity<OrderDTO.Response> getOrder(
            @AuthenticationPrincipal User user,
            @PathVariable String orderNumber) {
        return ResponseEntity.ok(orderService.getOrderByNumber(user.getId(), orderNumber));
    }

    @PostMapping("/{orderNumber}/cancel")
    public ResponseEntity<OrderDTO.Response> cancelOrder(
            @AuthenticationPrincipal User user,
            @PathVariable String orderNumber) {
        return ResponseEntity.ok(orderService.cancelOrder(user.getId(), orderNumber));
    }

    @PostMapping("/verify-payment")
    public ResponseEntity<Void> verifyPayment(
            @Valid @RequestBody OrderDTO.PaymentVerifyRequest request) {
        orderService.verifyAndCompletePayment(request);
        return ResponseEntity.ok().build();
    }
}
