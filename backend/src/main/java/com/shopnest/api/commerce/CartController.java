package com.shopnest.api.commerce;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.shopnest.api.commerce.CartService.AddItemRequest;
import com.shopnest.api.commerce.CartService.CartView;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartView cart(@AuthenticationPrincipal Long userId, @RequestParam(required = false) String coupon) {
        return cartService.getCart(userId, coupon);
    }

    @PostMapping("/items")
    public CartView addItem(@AuthenticationPrincipal Long userId, @Valid @RequestBody AddItemBody body) {
        return cartService.addItem(userId,
                new AddItemRequest(body.productId(), body.size(), body.color(), body.quantity()));
    }

    @PatchMapping("/items/{itemId}")
    public CartView setQuantity(
            @AuthenticationPrincipal Long userId,
            @PathVariable long itemId,
            @Valid @RequestBody QuantityBody body) {
        return cartService.setQuantity(userId, itemId, body.quantity());
    }

    @DeleteMapping("/items/{itemId}")
    public CartView removeItem(@AuthenticationPrincipal Long userId, @PathVariable long itemId) {
        return cartService.removeItem(userId, itemId);
    }

    public record AddItemBody(
            @Min(1) long productId,
            String size,
            String color,
            @Min(1) @Max(20) int quantity) {}

    public record QuantityBody(@NotNull @Min(1) @Max(20) Integer quantity) {}
}
