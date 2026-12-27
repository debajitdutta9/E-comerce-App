package com.shopnest.api.catalog;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, unique = true, length = 80)
    private String sku;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "image_url", nullable = false, length = 1000)
    private String imageUrl;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "discount_price", precision = 12, scale = 2)
    private BigDecimal discountPrice;

    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;

    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal rating;

    @Column(name = "review_count", nullable = false)
    private int reviewCount;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private List<String> sizes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private List<String> colors;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private Map<String, String> specifications;

    @Column(nullable = false)
    private boolean featured;

    @Column(name = "best_seller", nullable = false)
    private boolean bestSeller;

    @Column(nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Product() {
    }

    public Product(
            String name,
            String slug,
            String description,
            String sku,
            Brand brand,
            Category category,
            String imageUrl,
            BigDecimal price,
            BigDecimal discountPrice,
            int stockQuantity,
            BigDecimal rating,
            int reviewCount,
            List<String> sizes,
            List<String> colors,
            Map<String, String> specifications,
            boolean featured,
            boolean bestSeller) {
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.sku = sku;
        this.brand = brand;
        this.category = category;
        this.imageUrl = imageUrl;
        this.price = price;
        this.discountPrice = discountPrice;
        this.stockQuantity = stockQuantity;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.sizes = sizes;
        this.colors = colors;
        this.specifications = specifications;
        this.featured = featured;
        this.bestSeller = bestSeller;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getDescription() { return description; }
    public String getSku() { return sku; }
    public Brand getBrand() { return brand; }
    public Category getCategory() { return category; }
    public String getImageUrl() { return imageUrl; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getDiscountPrice() { return discountPrice; }
    public int getStockQuantity() { return stockQuantity; }
    public BigDecimal getRating() { return rating; }
    public int getReviewCount() { return reviewCount; }
    public List<String> getSizes() { return sizes; }
    public List<String> getColors() { return colors; }
    public Map<String, String> getSpecifications() { return specifications; }
    public boolean isFeatured() { return featured; }
    public boolean isBestSeller() { return bestSeller; }
    public Instant getCreatedAt() { return createdAt; }
}
