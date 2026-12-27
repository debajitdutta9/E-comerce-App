package com.shopnest.api.catalog;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.shopnest.api.catalog.CatalogService.CatalogPage;
import com.shopnest.api.catalog.CatalogService.BannerView;
import com.shopnest.api.catalog.CatalogService.CategoryView;
import com.shopnest.api.catalog.CatalogService.ProductView;
import com.shopnest.api.catalog.CatalogService.ReviewView;
import com.shopnest.api.catalog.CatalogService.StorefrontView;

@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalogService;
    private final ReviewService reviewService;

    public CatalogController(CatalogService catalogService, ReviewService reviewService) {
        this.catalogService = catalogService;
        this.reviewService = reviewService;
    }

    @GetMapping("/products")
    public CatalogPage products(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) BigDecimal minRating,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(defaultValue = "popularity") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return catalogService.listProducts(
                q, category, brand, minPrice, maxPrice, minRating, inStock, sort, page, size);
    }

    @GetMapping("/products/{slug}")
    public ProductView product(@PathVariable String slug) {
        return catalogService.getProduct(slug);
    }

    @GetMapping("/products/{slug}/reviews")
    public List<ReviewView> reviews(@PathVariable String slug) {
        return catalogService.getReviews(slug);
    }

    @PostMapping("/products/{slug}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewView addReview(
            @AuthenticationPrincipal Long userId,
            @PathVariable String slug,
            @Valid @RequestBody ReviewBody body) {
        return reviewService.addReview(userId, slug,
                new ReviewService.ReviewRequest(body.rating(), body.title(), body.body()));
    }

    @GetMapping("/categories")
    public List<CategoryView> categories() {
        return catalogService.getCategories();
    }

    @GetMapping("/banners")
    public List<BannerView> banners() {
        return catalogService.getBanners();
    }

    @GetMapping("/storefront")
    public StorefrontView storefront() {
        return catalogService.getStorefront();
    }

    public record ReviewBody(
            @Min(1) @Max(5) int rating,
            @NotBlank @Size(max = 160) String title,
            @NotBlank @Size(max = 4000) String body) {}
}
