package com.shopnest.api.commerce;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.shopnest.api.catalog.CatalogService;
import com.shopnest.api.catalog.CatalogService.ProductView;

@Service
public class WishlistService {

    private final JdbcTemplate jdbcTemplate;
    private final CatalogService catalogService;

    public WishlistService(JdbcTemplate jdbcTemplate, CatalogService catalogService) {
        this.jdbcTemplate = jdbcTemplate;
        this.catalogService = catalogService;
    }

    @Transactional(readOnly = true)
    public List<ProductView> list(long userId) {
        List<String> slugs = jdbcTemplate.queryForList("""
                SELECT p.slug
                FROM wishlist_items wi
                JOIN wishlists w ON w.id = wi.wishlist_id
                JOIN products p ON p.id = wi.product_id AND p.active = TRUE
                WHERE w.user_id = ?
                ORDER BY wi.created_at DESC
                """,
                String.class,
                userId);
        return slugs.stream().map(catalogService::getProduct).toList();
    }

    @Transactional
    public List<ProductView> add(long userId, long productId) {
        Integer activeProduct = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products WHERE id = ? AND active = TRUE",
                Integer.class,
                productId);
        if (activeProduct == null || activeProduct == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
        }
        long wishlistId = getOrCreateWishlist(userId);
        jdbcTemplate.update("""
                INSERT INTO wishlist_items (wishlist_id, product_id)
                VALUES (?, ?)
                ON DUPLICATE KEY UPDATE product_id = VALUES(product_id)
                """,
                wishlistId,
                productId);
        return list(userId);
    }

    @Transactional
    public List<ProductView> remove(long userId, long productId) {
        jdbcTemplate.update("""
                DELETE wi FROM wishlist_items wi
                JOIN wishlists w ON w.id = wi.wishlist_id
                WHERE w.user_id = ? AND wi.product_id = ?
                """,
                userId,
                productId);
        return list(userId);
    }

    private long getOrCreateWishlist(long userId) {
        jdbcTemplate.update("""
                INSERT INTO wishlists (user_id) VALUES (?)
                ON DUPLICATE KEY UPDATE id = LAST_INSERT_ID(id)
                """,
                userId);
        return jdbcTemplate.queryForObject("SELECT id FROM wishlists WHERE user_id = ?", Long.class, userId);
    }
}
