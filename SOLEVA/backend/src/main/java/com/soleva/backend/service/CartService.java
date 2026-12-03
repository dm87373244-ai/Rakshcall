package com.soleva.backend.service;

import com.soleva.backend.dto.CartDTO;
import com.soleva.backend.entity.*;
import com.soleva.backend.exception.*;
import com.soleva.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final CouponRepository couponRepository;
    private final UserRepository userRepository;

    public CartDTO.Response getCart(Long userId) {
        Cart cart = cartRepository.findByUserId(userId)
            .orElseGet(() -> createCart(userId));
        return toResponse(cart);
    }

    @Transactional
    public CartDTO.Response addItem(Long userId, CartDTO.AddItemRequest request) {
        Cart cart = cartRepository.findByUserId(userId)
            .orElseGet(() -> createCart(userId));

        Product product = productRepository.findById(request.getProductId())
            .orElseThrow(() -> new ResourceNotFoundException("Product", request.getProductId()));

        if (!product.getActive()) throw new BadRequestException("Product is not available");

        ProductVariant variant = variantRepository.findById(request.getVariantId())
            .orElseThrow(() -> new ResourceNotFoundException("Variant", request.getVariantId()));

        if (variant.getStockQuantity() <= 0) throw new InsufficientStockException("Product is out of stock");
        if (request.getQuantity() > variant.getStockQuantity()) {
            throw new InsufficientStockException("Only " + variant.getStockQuantity() + " units available");
        }

        BigDecimal price = product.getDiscountedPrice() != null ? product.getDiscountedPrice() : product.getPrice();

        // Check if item already exists
        cart.getItems().stream()
            .filter(item -> item.getVariant().getId().equals(request.getVariantId()))
            .findFirst()
            .ifPresentOrElse(
                existing -> {
                    int newQty = existing.getQuantity() + request.getQuantity();
                    if (newQty > variant.getStockQuantity()) {
                        throw new InsufficientStockException("Cannot add more. Only " + variant.getStockQuantity() + " units available.");
                    }
                    existing.setQuantity(newQty);
                },
                () -> {
                    CartItem newItem = CartItem.builder()
                        .cart(cart).product(product).variant(variant)
                        .quantity(request.getQuantity()).priceAtAdd(price)
                        .build();
                    cart.getItems().add(newItem);
                }
            );

        cartRepository.save(cart);
        return toResponse(cart);
    }

    @Transactional
    public CartDTO.Response updateItem(Long userId, Long cartItemId, CartDTO.UpdateItemRequest request) {
        Cart cart = cartRepository.findByUserId(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Cart not found"));

        CartItem item = cart.getItems().stream()
            .filter(i -> i.getId().equals(cartItemId))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        if (request.getQuantity() > item.getVariant().getStockQuantity()) {
            throw new InsufficientStockException("Only " + item.getVariant().getStockQuantity() + " units available");
        }

        item.setQuantity(request.getQuantity());
        cartRepository.save(cart);
        return toResponse(cart);
    }

    @Transactional
    public CartDTO.Response removeItem(Long userId, Long cartItemId) {
        Cart cart = cartRepository.findByUserId(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Cart not found"));

        cart.getItems().removeIf(i -> i.getId().equals(cartItemId));
        cartRepository.save(cart);
        return toResponse(cart);
    }

    @Transactional
    public void clearCart(Long userId) {
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });
    }

    public CartDTO.CouponResponse applyCoupon(CartDTO.ApplyCouponRequest request) {
        Coupon coupon = couponRepository.findByCode(request.getCouponCode().toUpperCase())
            .orElseThrow(() -> new BadRequestException("Invalid coupon code"));

        if (!coupon.isValid()) throw new BadRequestException("Coupon is expired or inactive");

        BigDecimal discount = coupon.calculateDiscount(request.getSubtotal());
        if (discount.compareTo(BigDecimal.ZERO) == 0) {
            throw new BadRequestException("Minimum order amount is ₹" + coupon.getMinimumOrderAmount());
        }

        return CartDTO.CouponResponse.builder()
            .code(coupon.getCode())
            .discountAmount(discount)
            .message("Coupon applied! You save ₹" + discount)
            .build();
    }

    private Cart createCart(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Cart cart = Cart.builder().user(user).build();
        return cartRepository.save(cart);
    }

    private CartDTO.Response toResponse(Cart cart) {
        List<CartDTO.CartItemResponse> items = cart.getItems().stream()
            .map(item -> {
                Product p = item.getProduct();
                ProductVariant v = item.getVariant();
                BigDecimal price = p.getDiscountedPrice() != null ? p.getDiscountedPrice() : p.getPrice();
                String img = p.getImages().stream()
                    .filter(ProductImage::getIsPrimary).map(ProductImage::getImageUrl)
                    .findFirst().orElse(p.getImages().isEmpty() ? null : p.getImages().get(0).getImageUrl());

                return CartDTO.CartItemResponse.builder()
                    .cartItemId(item.getId())
                    .productId(p.getId()).productName(p.getName()).productSlug(p.getSlug())
                    .productImage(img)
                    .variantId(v.getId()).size(v.getSize()).color(v.getColor()).variantSku(v.getVariantSku())
                    .quantity(item.getQuantity()).unitPrice(price)
                    .lineTotal(price.multiply(BigDecimal.valueOf(item.getQuantity())))
                    .maxQuantity(v.getStockQuantity())
                    .build();
            })
            .collect(Collectors.toList());

        BigDecimal subtotal = items.stream()
            .map(CartDTO.CartItemResponse::getLineTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalItems = items.stream().mapToInt(CartDTO.CartItemResponse::getQuantity).sum();

        return CartDTO.Response.builder()
            .cartId(cart.getId()).items(items).subtotal(subtotal).totalItems(totalItems)
            .build();
    }
}
