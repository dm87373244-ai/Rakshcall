package com.soleva.backend.controller;

import com.soleva.backend.dto.CartDTO;
import com.soleva.backend.entity.User;
import com.soleva.backend.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<CartDTO.Response> getCart(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(cartService.getCart(user.getId()));
    }

    @PostMapping("/add")
    public ResponseEntity<CartDTO.Response> addItem(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CartDTO.AddItemRequest request) {
        return ResponseEntity.ok(cartService.addItem(user.getId(), request));
    }

    @PutMapping("/items/{cartItemId}")
    public ResponseEntity<CartDTO.Response> updateItem(
            @AuthenticationPrincipal User user,
            @PathVariable Long cartItemId,
            @Valid @RequestBody CartDTO.UpdateItemRequest request) {
        return ResponseEntity.ok(cartService.updateItem(user.getId(), cartItemId, request));
    }

    @DeleteMapping("/items/{cartItemId}")
    public ResponseEntity<CartDTO.Response> removeItem(
            @AuthenticationPrincipal User user,
            @PathVariable Long cartItemId) {
        return ResponseEntity.ok(cartService.removeItem(user.getId(), cartItemId));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart(@AuthenticationPrincipal User user) {
        cartService.clearCart(user.getId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/apply-coupon")
    public ResponseEntity<CartDTO.CouponResponse> applyCoupon(
            @Valid @RequestBody CartDTO.ApplyCouponRequest request) {
        return ResponseEntity.ok(cartService.applyCoupon(request));
    }
}
