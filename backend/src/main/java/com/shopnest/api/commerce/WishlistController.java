package com.shopnest.api.commerce;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.constraints.Positive;

import com.shopnest.api.catalog.CatalogService.ProductView;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public List<ProductView> wishlist(@AuthenticationPrincipal Long userId) {
        return wishlistService.list(userId);
    }

    @PostMapping("/{productId}")
    public List<ProductView> add(
            @AuthenticationPrincipal Long userId,
            @PathVariable @Positive long productId) {
        return wishlistService.add(userId, productId);
    }

    @DeleteMapping("/{productId}")
    public List<ProductView> remove(
            @AuthenticationPrincipal Long userId,
            @PathVariable @Positive long productId) {
        return wishlistService.remove(userId, productId);
    }
}
