package com.soleva.backend.service;

import com.soleva.backend.dto.AddressDTO;
import com.soleva.backend.dto.CartDTO;
import com.soleva.backend.dto.OrderDTO;
import com.soleva.backend.entity.*;
import com.soleva.backend.exception.*;
import com.soleva.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final CouponRepository couponRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductService productService;
    private final ReviewRepository reviewRepository;

    @Transactional
    public OrderDTO.Response placeOrder(Long userId, OrderDTO.PlaceOrderRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        Address address = addressRepository.findById(request.getAddressId())
            .orElseThrow(() -> new ResourceNotFoundException("Address", request.getAddressId()));

        if (!address.getUser().getId().equals(userId)) {
            throw new BadRequestException("Address does not belong to user");
        }

        Cart cart = cartRepository.findByUserId(userId)
            .orElseThrow(() -> new BadRequestException("Cart is empty"));

        if (cart.getItems().isEmpty()) throw new BadRequestException("Cart is empty");

        // Verify stock and calculate total (server-side)
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : cart.getItems()) {
            ProductVariant variant = variantRepository.findByIdForUpdate(item.getVariant().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Variant not found"));

            if (variant.getStockQuantity() < item.getQuantity()) {
                throw new InsufficientStockException(
                    "Insufficient stock for " + item.getProduct().getName() +
                    " (Size: " + variant.getSize() + ", Color: " + variant.getColor() + ")");
            }

            BigDecimal unitPrice = item.getProduct().getDiscountedPrice() != null
                ? item.getProduct().getDiscountedPrice()
                : item.getProduct().getPrice();
            subtotal = subtotal.add(unitPrice.multiply(BigDecimal.valueOf(item.getQuantity())));
        }

        // Apply coupon
        BigDecimal discount = BigDecimal.ZERO;
        String couponCode = null;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            Coupon coupon = couponRepository.findByCode(request.getCouponCode().toUpperCase())
                .orElseThrow(() -> new BadRequestException("Invalid coupon code"));
            if (!coupon.isValid()) throw new BadRequestException("Coupon is expired or inactive");
            discount = coupon.calculateDiscount(subtotal);
            coupon.setUsedCount(coupon.getUsedCount() + 1);
            couponRepository.save(coupon);
            couponCode = coupon.getCode();
        }

        BigDecimal total = subtotal.subtract(discount);
        String orderNumber = "SOL-" + System.currentTimeMillis();

        Order order = Order.builder()
            .orderNumber(orderNumber)
            .user(user)
            .shippingAddress(address)
            .subtotal(subtotal)
            .discountAmount(discount)
            .shippingCost(BigDecimal.ZERO)
            .totalAmount(total)
            .couponCode(couponCode)
            .paymentMethod(request.getPaymentMethod())
            .status(Order.OrderStatus.PENDING)
            .paymentStatus(request.getPaymentMethod() == Order.PaymentMethod.CASH_ON_DELIVERY
                ? Order.PaymentStatus.PENDING : Order.PaymentStatus.PENDING)
            .build();

        orderRepository.save(order);

        // Create order items and reduce stock
        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem cartItem : cart.getItems()) {
            ProductVariant variant = variantRepository.findByIdForUpdate(cartItem.getVariant().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Variant not found"));

            BigDecimal unitPrice = cartItem.getProduct().getDiscountedPrice() != null
                ? cartItem.getProduct().getDiscountedPrice()
                : cartItem.getProduct().getPrice();

            String img = cartItem.getProduct().getImages().stream()
                .filter(ProductImage::getIsPrimary).map(ProductImage::getImageUrl)
                .findFirst().orElse(null);

            OrderItem oi = OrderItem.builder()
                .order(order)
                .product(cartItem.getProduct())
                .variant(variant)
                .productName(cartItem.getProduct().getName())
                .productSku(cartItem.getProduct().getSku())
                .size(variant.getSize())
                .color(variant.getColor())
                .quantity(cartItem.getQuantity())
                .unitPrice(unitPrice)
                .totalPrice(unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity())))
                .productImageUrl(img)
                .build();
            orderItems.add(oi);

            // Reduce stock
            productService.decreaseStock(variant, cartItem.getQuantity(), orderNumber);

            // Update sold count
            cartItem.getProduct().setSoldCount(cartItem.getProduct().getSoldCount() + cartItem.getQuantity());
        }

        order.setItems(orderItems);
        orderRepository.save(order);

        // Clear cart
        cartService.clearCart(userId);

        return toResponse(order);
    }

    public Page<OrderDTO.Response> getUserOrders(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return orderRepository.findByUserId(userId, pageable).map(this::toResponse);
    }

    public OrderDTO.Response getOrderByNumber(Long userId, String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getId().equals(userId)) throw new BadRequestException("Order does not belong to user");
        return toResponse(order);
    }

    @Transactional
    public OrderDTO.Response cancelOrder(Long userId, String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getUser().getId().equals(userId)) throw new BadRequestException("Not authorized");
        if (!order.isCancellable()) throw new BadRequestException("Order cannot be cancelled in its current state");

        order.setStatus(Order.OrderStatus.CANCELLED);
        // Restore stock
        for (OrderItem item : order.getItems()) {
            ProductVariant variant = variantRepository.findById(item.getVariant().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Variant not found"));
            productService.increaseStock(variant, item.getQuantity(), orderNumber);
        }

        orderRepository.save(order);
        return toResponse(order);
    }

    // Admin
    public Page<OrderDTO.Response> getAllOrders(Order.OrderStatus status, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return orderRepository.findAllWithFilters(status, search, pageable).map(this::toResponse);
    }

    @Transactional
    public OrderDTO.Response updateOrderStatus(Long orderId, OrderDTO.UpdateStatusRequest request) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));

        // If cancelling from admin, restore stock
        if (request.getStatus() == Order.OrderStatus.CANCELLED && order.isCancellable()) {
            for (OrderItem item : order.getItems()) {
                ProductVariant variant = variantRepository.findById(item.getVariant().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Variant not found"));
                productService.increaseStock(variant, item.getQuantity(), order.getOrderNumber());
            }
        }

        order.setStatus(request.getStatus());
        if (request.getTrackingNumber() != null) order.setTrackingNumber(request.getTrackingNumber());
        if (request.getNotes() != null) order.setNotes(request.getNotes());

        // Auto-set payment status for COD delivery
        if (request.getStatus() == Order.OrderStatus.DELIVERED
            && order.getPaymentMethod() == Order.PaymentMethod.CASH_ON_DELIVERY) {
            order.setPaymentStatus(Order.PaymentStatus.PAID);
        }

        orderRepository.save(order);
        return toResponse(order);
    }

    @Transactional
    public void verifyAndCompletePayment(OrderDTO.PaymentVerifyRequest request) {
        Order order = orderRepository.findByOrderNumber(request.getOrderNumber())
            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        // Verify signature
        boolean valid = verifyRazorpaySignature(
            request.getRazorpayOrderId(), request.getRazorpayPaymentId(),
            request.getRazorpaySignature());

        if (!valid) throw new BadRequestException("Payment verification failed");

        order.setRazorpayOrderId(request.getRazorpayOrderId());
        order.setRazorpayPaymentId(request.getRazorpayPaymentId());
        order.setRazorpaySignature(request.getRazorpaySignature());
        order.setPaymentStatus(Order.PaymentStatus.PAID);
        order.setStatus(Order.OrderStatus.CONFIRMED);
        orderRepository.save(order);
    }

    private boolean verifyRazorpaySignature(String orderId, String paymentId, String signature) {
        try {
            String data = orderId + "|" + paymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                System.getenv().getOrDefault("RAZORPAY_KEY_SECRET", "").getBytes(), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString().equals(signature);
        } catch (Exception e) {
            return false;
        }
    }

    private OrderDTO.Response toResponse(Order o) {
        List<OrderDTO.OrderItemResponse> items = o.getItems().stream()
            .map(i -> OrderDTO.OrderItemResponse.builder()
                .id(i.getId()).productId(i.getProduct().getId())
                .productName(i.getProductName()).productSku(i.getProductSku())
                .size(i.getSize()).color(i.getColor())
                .quantity(i.getQuantity()).unitPrice(i.getUnitPrice())
                .totalPrice(i.getTotalPrice()).productImageUrl(i.getProductImageUrl())
                .build())
            .collect(Collectors.toList());

        AddressDTO.Response addr = null;
        if (o.getShippingAddress() != null) {
            Address a = o.getShippingAddress();
            addr = AddressDTO.Response.builder()
                .id(a.getId()).fullName(a.getFullName()).phone(a.getPhone())
                .addressLine1(a.getAddressLine1()).addressLine2(a.getAddressLine2())
                .city(a.getCity()).state(a.getState()).pinCode(a.getPinCode())
                .country(a.getCountry()).addressType(a.getAddressType()).isDefault(a.getIsDefault())
                .build();
        }

        return OrderDTO.Response.builder()
            .id(o.getId()).orderNumber(o.getOrderNumber())
            .items(items).shippingAddress(addr)
            .subtotal(o.getSubtotal()).discountAmount(o.getDiscountAmount())
            .shippingCost(o.getShippingCost()).totalAmount(o.getTotalAmount())
            .couponCode(o.getCouponCode()).status(o.getStatus())
            .paymentMethod(o.getPaymentMethod()).paymentStatus(o.getPaymentStatus())
            .razorpayOrderId(o.getRazorpayOrderId())
            .trackingNumber(o.getTrackingNumber()).notes(o.getNotes())
            .createdAt(o.getCreatedAt()).updatedAt(o.getUpdatedAt())
            .customerName(o.getUser().getName()).customerEmail(o.getUser().getEmail())
            .build();
    }
}
