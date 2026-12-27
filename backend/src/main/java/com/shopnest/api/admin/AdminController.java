package com.shopnest.api.admin;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.shopnest.api.admin.AdminService.AdminOrder;
import com.shopnest.api.admin.AdminService.AdminProduct;
import com.shopnest.api.admin.AdminService.AdminBrand;
import com.shopnest.api.admin.AdminService.BannerInput;
import com.shopnest.api.admin.AdminService.BannerView;
import com.shopnest.api.admin.AdminService.CategoryInput;
import com.shopnest.api.admin.AdminService.CategoryView;
import com.shopnest.api.admin.AdminService.CouponInput;
import com.shopnest.api.admin.AdminService.CouponView;
import com.shopnest.api.admin.AdminService.CustomerView;
import com.shopnest.api.admin.AdminService.DashboardView;
import com.shopnest.api.admin.AdminService.ProductInput;
import com.shopnest.api.admin.AdminService.ProductPage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public DashboardView dashboard() {
        return adminService.dashboard();
    }

    @GetMapping("/products")
    public ProductPage products(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return adminService.products(q, page, size);
    }

    @GetMapping("/brands")
    public List<AdminBrand> brands() {
        return adminService.brands();
    }

    @GetMapping("/categories")
    public List<CategoryView> categories() {
        return adminService.categories();
    }

    @PostMapping("/categories")
    public CategoryView createCategory(@Valid @RequestBody CategoryBody body) {
        return adminService.createCategory(body.toInput());
    }

    @PutMapping("/categories/{id}")
    public CategoryView updateCategory(@PathVariable @Positive long id, @Valid @RequestBody CategoryBody body) {
        return adminService.updateCategory(id, body.toInput());
    }

    @PostMapping("/brands")
    public AdminBrand createBrand(@Valid @RequestBody BrandBody body) {
        return adminService.createBrand(body.toInput());
    }

    @PutMapping("/brands/{id}")
    public AdminBrand updateBrand(@PathVariable @Positive long id, @Valid @RequestBody BrandBody body) {
        return adminService.updateBrand(id, body.toInput());
    }

    @PostMapping("/products")
    public AdminProduct createProduct(@Valid @RequestBody ProductBody body) {
        return adminService.createProduct(body.toInput());
    }

    @PutMapping("/products/{id}")
    public AdminProduct updateProduct(@PathVariable @Positive long id, @Valid @RequestBody ProductBody body) {
        return adminService.updateProduct(id, body.toInput());
    }

    @DeleteMapping("/products/{id}")
    public void deactivateProduct(@PathVariable @Positive long id) {
        adminService.deactivateProduct(id);
    }

    @PatchMapping("/products/{id}/stock")
    public AdminProduct updateStock(@PathVariable @Positive long id, @Valid @RequestBody StockBody body) {
        return adminService.updateStock(id, body.quantity());
    }

    @GetMapping("/orders")
    public List<AdminOrder> orders(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status) {
        return adminService.orders(q, status);
    }

    @PatchMapping("/orders/{orderNumber}")
    public AdminOrder updateOrder(
            @PathVariable String orderNumber,
            @Valid @RequestBody OrderStatusBody body) {
        return adminService.updateOrderStatus(orderNumber, body.status());
    }

    @GetMapping("/customers")
    public List<CustomerView> customers(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status) {
        return adminService.customers(q, status);
    }

    @PatchMapping("/customers/{id}")
    public CustomerView updateCustomer(
            @PathVariable @Positive long id,
            @Valid @RequestBody CustomerStatusBody body,
            @AuthenticationPrincipal Long currentUserId) {
        if (id == currentUserId) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Administrators cannot suspend their own account.");
        }
        return adminService.updateCustomerStatus(id, body.status());
    }

    @GetMapping("/coupons")
    public List<CouponView> coupons() {
        return adminService.coupons();
    }

    @PostMapping("/coupons")
    public CouponView createCoupon(@Valid @RequestBody CouponBody body) {
        return adminService.createCoupon(body.toInput());
    }

    @PatchMapping("/coupons/{id}")
    public CouponView setCouponActive(
            @PathVariable @Positive long id,
            @Valid @RequestBody ActiveBody body) {
        return adminService.updateCouponActive(id, body.active());
    }

    @GetMapping("/banners")
    public List<BannerView> banners() {
        return adminService.banners();
    }

    @PostMapping("/banners")
    public BannerView createBanner(@Valid @RequestBody BannerBody body) {
        return adminService.createBanner(body.toInput());
    }

    @PatchMapping("/banners/{id}")
    public BannerView setBannerActive(
            @PathVariable @Positive long id,
            @Valid @RequestBody ActiveBody body) {
        return adminService.updateBannerActive(id, body.active());
    }

    public record ProductBody(
            @NotBlank @Size(max = 180) String name,
            @NotBlank String description,
            @NotBlank @Size(max = 80) String sku,
            @Positive long brandId,
            @Positive long categoryId,
            @NotBlank @Size(max = 1000) String imageUrl,
            @NotNull @DecimalMin(value = "0.01") java.math.BigDecimal price,
            @DecimalMin(value = "0.00") java.math.BigDecimal discountPrice,
            @Min(0) @Max(100000) int stockQuantity,
            @NotNull @Size(max = 30) List<@NotBlank @Size(max = 40) String> sizes,
            @NotNull @Size(max = 30) List<@NotBlank @Size(max = 60) String> colors,
            @NotNull Map<String, String> specifications,
            boolean featured,
            boolean bestSeller) {
        ProductInput toInput() {
            return new ProductInput(name, description, sku, brandId, categoryId, imageUrl, price,
                    discountPrice, stockQuantity, sizes, colors, specifications, featured, bestSeller);
        }
    }

    public record StockBody(@Min(0) @Max(100000) int quantity) {}
    public record OrderStatusBody(@NotBlank @Size(max = 24) String status) {}
    public record CustomerStatusBody(@NotBlank @Size(max = 24) String status) {}
    public record ActiveBody(boolean active) {}
    public record CategoryBody(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 500) String description,
            @NotBlank @Size(max = 1000) String imageUrl,
            boolean active) {
        CategoryInput toInput() {
            return new CategoryInput(name, description, imageUrl, active);
        }
    }
    public record BrandBody(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 1000) String logoUrl) {
        AdminService.BrandInput toInput() {
            return new AdminService.BrandInput(name, logoUrl);
        }
    }
    public record CouponBody(
            @NotBlank @Size(max = 40) String code,
            @NotBlank @Size(max = 255) String description,
            @NotBlank @Size(max = 16) String discountType,
            @NotNull @DecimalMin(value = "0.01") java.math.BigDecimal discountValue,
            @NotNull @DecimalMin(value = "0.00") java.math.BigDecimal minimumOrder,
            @Min(0) int usageLimit,
            @NotNull java.time.LocalDateTime startsAt,
            @NotNull java.time.LocalDateTime expiresAt) {
        CouponInput toInput() {
            return new CouponInput(code, description, discountType, discountValue, minimumOrder,
                    usageLimit, startsAt, expiresAt);
        }
    }
    public record BannerBody(
            @NotBlank @Size(max = 160) String title,
            @NotBlank @Size(max = 255) String subtitle,
            @NotBlank @Size(max = 1000) String imageUrl,
            @NotBlank @Size(max = 500) String linkUrl,
            @NotBlank @Size(max = 40) String position,
            @NotNull java.time.LocalDateTime startsAt,
            @NotNull java.time.LocalDateTime expiresAt) {
        BannerInput toInput() {
            return new BannerInput(title, subtitle, imageUrl, linkUrl, position, startsAt, expiresAt);
        }
    }
}
