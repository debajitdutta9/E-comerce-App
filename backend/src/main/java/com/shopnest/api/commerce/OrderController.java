package com.shopnest.api.commerce;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopnest.api.commerce.OrderService.CheckoutRequest;
import com.shopnest.api.commerce.OrderService.OrderView;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public List<OrderView> orders(@AuthenticationPrincipal Long userId) {
        return orderService.listOrders(userId);
    }

    @GetMapping("/{orderNumber}")
    public OrderView order(@AuthenticationPrincipal Long userId, @PathVariable String orderNumber) {
        return orderService.getOrder(userId, orderNumber);
    }

    @PostMapping
    public OrderView checkout(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody CheckoutBody body) {
        return orderService.placeOrder(userId,
                new CheckoutRequest(body.addressId(), body.paymentMethod(), body.couponCode()));
    }

    @PostMapping("/{orderNumber}/cancel")
    public OrderView cancel(@AuthenticationPrincipal Long userId, @PathVariable String orderNumber) {
        return orderService.cancelOrder(userId, orderNumber);
    }

    public record CheckoutBody(
            @Positive long addressId,
            @NotBlank @Size(max = 24) String paymentMethod,
            @Size(max = 40) String couponCode) {}
}
