package com.shopnest.api.catalog;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.shopnest.api.catalog.CatalogService.ReviewView;

@Service
public class ReviewService {

    private final JdbcTemplate jdbcTemplate;

    public ReviewService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public ReviewView addReview(long userId, String slug, ReviewRequest request) {
        List<Long> productIds = jdbcTemplate.queryForList(
                "SELECT id FROM products WHERE slug = ? AND active = TRUE",
                Long.class,
                slug);
        if (productIds.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
        long productId = productIds.getFirst();
        Integer customerRole = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                WHERE ur.user_id = ? AND r.name = 'CUSTOMER'
                """,
                Integer.class,
                userId);
        if (customerRole == null || customerRole == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only customer accounts can write reviews.");
        }
        jdbcTemplate.update("""
                INSERT INTO reviews (product_id, user_id, rating, title, body)
                VALUES (?, ?, ?, ?, ?)
                """,
                productId,
                userId,
                request.rating(),
                request.title().trim(),
                request.body().trim());
        jdbcTemplate.update("""
                UPDATE products
                SET rating = ROUND(((rating * review_count) + ?) / (review_count + 1), 2),
                    review_count = review_count + 1
                WHERE id = ?
                """,
                request.rating(),
                productId);
        return jdbcTemplate.queryForObject("""
                SELECT r.id, r.rating, r.title, r.body, r.created_at, u.full_name
                FROM reviews r JOIN users u ON u.id = r.user_id
                WHERE r.product_id = ? AND r.user_id = ?
                """,
                (result, rowNumber) -> new ReviewView(
                        result.getLong("id"),
                        result.getInt("rating"),
                        result.getString("title"),
                        result.getString("body"),
                        result.getTimestamp("created_at").toInstant(),
                        result.getString("full_name")),
                productId,
                userId);
    }

    public record ReviewRequest(int rating, String title, String body) {}
}
