package com.shopnest.api.catalog;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class CatalogService {

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "newest", "createdAt",
            "rating", "rating",
            "price-asc", "discountPrice",
            "price-desc", "discountPrice",
            "popularity", "reviewCount",
            "name", "name");

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final JdbcTemplate jdbcTemplate;

    public CatalogService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            JdbcTemplate jdbcTemplate) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    public CatalogPage listProducts(
            String query,
            String category,
            String brand,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            BigDecimal minRating,
            Boolean inStock,
            String sort,
            int page,
            int size) {
        if (page < 0 || size < 1 || size > 48) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be 1-48.");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum price cannot exceed maximum price.");
        }
        if (minRating != null && (minRating.compareTo(BigDecimal.ONE) < 0
                || minRating.compareTo(BigDecimal.valueOf(5)) > 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum rating must be between 1 and 5.");
        }

        String sortKey = sort == null || sort.isBlank() ? "popularity" : sort.toLowerCase();
        String sortField = SORT_FIELDS.get(sortKey);
        if (sortField == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported sort option.");
        }
        Sort.Direction direction = "price-desc".equals(sortKey) ? Sort.Direction.DESC : Sort.Direction.ASC;
        if (List.of("popularity", "rating").contains(sortKey)) {
            direction = Sort.Direction.DESC;
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortField));

        Specification<Product> filter = (root, criteriaQuery, builder) -> builder.and(
                builder.isTrue(root.get("active")),
                builder.isTrue(root.get("category").get("active")));
        if (query != null && !query.isBlank()) {
            String search = "%" + query.trim().toLowerCase() + "%";
            filter = filter.and((root, criteriaQuery, builder) -> builder.or(
                    builder.like(builder.lower(root.get("name")), search),
                    builder.like(builder.lower(root.get("description")), search),
                    builder.like(builder.lower(root.get("brand").get("name")), search)));
        }
        if (category != null && !category.isBlank()) {
            filter = filter.and((root, criteriaQuery, builder) ->
                    builder.equal(root.get("category").get("slug"), category.toLowerCase()));
        }
        if (brand != null && !brand.isBlank()) {
            filter = filter.and((root, criteriaQuery, builder) ->
                    builder.equal(root.get("brand").get("slug"), brand.toLowerCase()));
        }
        if (minPrice != null) {
            filter = filter.and((root, criteriaQuery, builder) -> builder.greaterThanOrEqualTo(
                    builder.coalesce(root.<BigDecimal>get("discountPrice"), root.<BigDecimal>get("price")),
                    minPrice));
        }
        if (maxPrice != null) {
            filter = filter.and((root, criteriaQuery, builder) -> builder.lessThanOrEqualTo(
                    builder.coalesce(root.<BigDecimal>get("discountPrice"), root.<BigDecimal>get("price")),
                    maxPrice));
        }
        if (minRating != null) {
            filter = filter.and((root, criteriaQuery, builder) ->
                    builder.greaterThanOrEqualTo(root.get("rating"), minRating));
        }
        if (Boolean.TRUE.equals(inStock)) {
            filter = filter.and((root, criteriaQuery, builder) -> builder.greaterThan(root.get("stockQuantity"), 0));
        }

        Page<Product> products = productRepository.findAll(filter, pageable);
        return new CatalogPage(
                products.getContent().stream().map(ProductView::from).toList(),
                products.getNumber(),
                products.getSize(),
                products.getTotalElements(),
                products.getTotalPages());
    }

    public ProductView getProduct(String slug) {
        return productRepository.findBySlugAndActiveTrueAndCategoryActiveTrue(slug)
                .map(ProductView::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
    }

    public List<CategoryView> getCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(category -> new CategoryView(
                        category.getId(), category.getName(), category.getSlug(),
                        category.getDescription(), category.getImageUrl()))
                .toList();
    }

    public List<ReviewView> getReviews(String slug) {
        return jdbcTemplate.query("""
                SELECT r.id, r.rating, r.title, r.body, r.created_at, u.full_name
                FROM reviews r
                JOIN products p ON p.id = r.product_id
                JOIN users u ON u.id = r.user_id
                WHERE p.slug = ?
                ORDER BY r.created_at DESC, r.id DESC
                LIMIT 20
                """,
                (result, rowNumber) -> new ReviewView(
                        result.getLong("id"),
                        result.getInt("rating"),
                        result.getString("title"),
                        result.getString("body"),
                        result.getTimestamp("created_at").toInstant(),
                        result.getString("full_name")),
                slug);
    }

    public StorefrontView getStorefront() {
        return new StorefrontView(
                getBanners(),
                getCategories(),
                productRepository.findTop8ByFeaturedTrueAndActiveTrueAndCategoryActiveTrueOrderByRatingDesc().stream()
                        .map(ProductView::from).toList(),
                productRepository.findTop8ByBestSellerTrueAndActiveTrueAndCategoryActiveTrueOrderByReviewCountDesc().stream()
                        .map(ProductView::from).toList());
    }

    public List<BannerView> getBanners() {
        return jdbcTemplate.query("""
                SELECT id, title, subtitle, image_url, link_url, position
                FROM banners
                WHERE active = TRUE AND starts_at <= CURRENT_TIMESTAMP AND expires_at > CURRENT_TIMESTAMP
                ORDER BY id
                """,
                (result, rowNumber) -> new BannerView(
                        result.getLong("id"),
                        result.getString("title"),
                        result.getString("subtitle"),
                        result.getString("image_url"),
                        result.getString("link_url"),
                        result.getString("position")));
    }

    public record BannerView(Long id, String title, String subtitle, String imageUrl, String linkUrl, String position) {}

    public record ReviewView(Long id, int rating, String title, String body, Instant createdAt, String customerName) {}

    public record CatalogPage(List<ProductView> content, int page, int size, long totalElements, int totalPages) {}

    public record CategoryView(Long id, String name, String slug, String description, String imageUrl) {}

    public record StorefrontView(
            List<BannerView> banners,
            List<CategoryView> categories,
            List<ProductView> featuredProducts,
            List<ProductView> bestSellers) {}

    public record ProductView(
            Long id,
            String name,
            String slug,
            String description,
            String sku,
            String brand,
            String brandSlug,
            String category,
            String categorySlug,
            String imageUrl,
            BigDecimal price,
            BigDecimal discountPrice,
            int stockQuantity,
            BigDecimal rating,
            int reviewCount,
            List<String> sizes,
            List<String> colors,
            java.util.Map<String, String> specifications,
            boolean featured,
            boolean bestSeller) {
        static ProductView from(Product product) {
            return new ProductView(
                    product.getId(), product.getName(), product.getSlug(), product.getDescription(),
                    product.getSku(), product.getBrand().getName(), product.getBrand().getSlug(),
                    product.getCategory().getName(), product.getCategory().getSlug(), product.getImageUrl(),
                    product.getPrice(), product.getDiscountPrice(), product.getStockQuantity(),
                    product.getRating(), product.getReviewCount(), product.getSizes(), product.getColors(),
                    product.getSpecifications(), product.isFeatured(), product.isBestSeller());
        }
    }
}
