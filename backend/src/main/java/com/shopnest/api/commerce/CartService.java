package com.shopnest.api.commerce;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CartService {

    private final JdbcTemplate jdbcTemplate;

    public CartService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public CartView getCart(long userId, String couponCode) {
        long cartId = getOrCreateCart(userId);
        List<CartLine> items = jdbcTemplate.query("""
                SELECT ci.id AS item_id, p.id AS product_id, ci.variant_id, p.name, p.slug,
                       b.name AS brand, p.image_url, ci.quantity,
                       COALESCE(p.discount_price, p.price) + COALESCE(pv.price_delta, 0) AS unit_price,
                       p.stock_quantity AS product_stock,
                       COALESCE(pv.stock_quantity, p.stock_quantity) AS available_stock,
                       pv.size, pv.color
                FROM cart_items ci
                JOIN products p ON p.id = ci.product_id
                JOIN brands b ON b.id = p.brand_id
                LEFT JOIN product_variants pv ON pv.id = ci.variant_id
                WHERE ci.cart_id = ?
                ORDER BY ci.id
                """,
                (result, rowNumber) -> new CartLine(
                        result.getLong("item_id"),
                        result.getLong("product_id"),
                        result.getObject("variant_id", Long.class),
                        result.getString("name"),
                        result.getString("slug"),
                        result.getString("brand"),
                        result.getString("image_url"),
                        result.getBigDecimal("unit_price"),
                        result.getInt("available_stock"),
                        result.getString("size"),
                        result.getString("color"),
                        result.getInt("quantity")),
                cartId);
        return summarize(userId, items, couponCode);
    }

    @Transactional
    public CartView addItem(long userId, AddItemRequest request) {
        if (request.quantity() < 1 || request.quantity() > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be between 1 and 20.");
        }
        Integer productCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products WHERE id = ? AND active = TRUE",
                Integer.class,
                request.productId());
        if (productCount == null || productCount == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
        }

        Long variantId = findVariant(request);
        int available = variantId == null
                ? jdbcTemplate.queryForObject("SELECT stock_quantity FROM products WHERE id = ?", Integer.class, request.productId())
                : jdbcTemplate.queryForObject("SELECT stock_quantity FROM product_variants WHERE id = ?", Integer.class, variantId);
        long cartId = getOrCreateCart(userId);
        List<Long> existingItems = variantId == null
                ? jdbcTemplate.queryForList(
                        "SELECT id FROM cart_items WHERE cart_id = ? AND product_id = ? AND variant_id IS NULL",
                        Long.class,
                        cartId,
                        request.productId())
                : jdbcTemplate.queryForList(
                        "SELECT id FROM cart_items WHERE cart_id = ? AND product_id = ? AND variant_id = ?",
                        Long.class,
                        cartId,
                        request.productId(),
                        variantId);
        int currentQuantity = existingItems.isEmpty()
                ? 0
                : jdbcTemplate.queryForObject(
                        "SELECT quantity FROM cart_items WHERE id = ?", Integer.class, existingItems.getFirst());
        if (currentQuantity + request.quantity() > available) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The requested quantity is not available.");
        }
        if (existingItems.isEmpty()) {
            jdbcTemplate.update("""
                    INSERT INTO cart_items (cart_id, product_id, variant_id, quantity)
                    VALUES (?, ?, ?, ?)
                    """,
                    cartId, request.productId(), variantId, request.quantity());
        } else {
            jdbcTemplate.update(
                    "UPDATE cart_items SET quantity = quantity + ? WHERE id = ?",
                    request.quantity(),
                    existingItems.getFirst());
        }
        return getCart(userId, null);
    }

    @Transactional
    public CartView setQuantity(long userId, long itemId, int quantity) {
        if (quantity < 1 || quantity > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be between 1 and 20.");
        }
        long cartId = getOrCreateCart(userId);
        Integer changed = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM cart_items ci
                LEFT JOIN product_variants pv ON pv.id = ci.variant_id
                JOIN products p ON p.id = ci.product_id
                WHERE ci.id = ? AND ci.cart_id = ?
                  AND ? <= COALESCE(pv.stock_quantity, p.stock_quantity)
                """,
                Integer.class,
                itemId,
                cartId,
                quantity);
        if (changed == null || changed == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Item not found in your bag or quantity is unavailable.");
        }
        jdbcTemplate.update("UPDATE cart_items SET quantity = ? WHERE id = ? AND cart_id = ?", quantity, itemId, cartId);
        return getCart(userId, null);
    }

    @Transactional
    public CartView removeItem(long userId, long itemId) {
        long cartId = getOrCreateCart(userId);
        jdbcTemplate.update("DELETE FROM cart_items WHERE id = ? AND cart_id = ?", itemId, cartId);
        return getCart(userId, null);
    }

    @Transactional
    public void clear(long userId) {
        long cartId = getOrCreateCart(userId);
        jdbcTemplate.update("DELETE FROM cart_items WHERE cart_id = ?", cartId);
    }

    private long getOrCreateCart(long userId) {
        jdbcTemplate.update("""
                INSERT INTO carts (user_id) VALUES (?)
                ON DUPLICATE KEY UPDATE id = LAST_INSERT_ID(id)
                """,
                userId);
        return jdbcTemplate.queryForObject("SELECT id FROM carts WHERE user_id = ?", Long.class, userId);
    }

    private Long findVariant(AddItemRequest request) {
        if (request.size() == null && request.color() == null) return null;
        List<Long> ids = jdbcTemplate.queryForList("""
                SELECT id FROM product_variants
                WHERE product_id = ?
                  AND ((size IS NULL AND ? IS NULL) OR size = ?)
                  AND ((color IS NULL AND ? IS NULL) OR color = ?)
                ORDER BY id
                LIMIT 1
                """,
                Long.class,
                request.productId(),
                request.size(),
                request.size(),
                request.color(),
                request.color());
        if (ids.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That size and colour combination is unavailable.");
        }
        return ids.getFirst();
    }

    private CartView summarize(long userId, List<CartLine> items, String couponCode) {
        BigDecimal subtotal = items.stream()
                .map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discount = BigDecimal.ZERO;
        String appliedCoupon = null;
        if (couponCode != null && !couponCode.isBlank()) {
            Coupon coupon = lookupCoupon(userId, couponCode.trim().toUpperCase(Locale.ROOT), subtotal);
            discount = coupon.type().equals("PERCENT")
                    ? subtotal.multiply(coupon.value()).movePointLeft(2).setScale(2, RoundingMode.HALF_UP)
                    : coupon.value();
            discount = discount.min(subtotal);
            appliedCoupon = coupon.code();
        }
        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal shipping = taxable.compareTo(BigDecimal.valueOf(2000)) >= 0 || taxable.signum() == 0
                ? BigDecimal.ZERO : BigDecimal.valueOf(99);
        BigDecimal tax = taxable.multiply(new BigDecimal("0.05")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = taxable.add(shipping).add(tax);
        return new CartView(items, subtotal, discount, shipping, tax, total, appliedCoupon);
    }

    private Coupon lookupCoupon(long userId, String code, BigDecimal subtotal) {
        List<Coupon> coupons = jdbcTemplate.query("""
                SELECT id, code, discount_type, discount_value, minimum_order, usage_limit
                FROM coupons
                WHERE code = ? AND active = TRUE
                  AND starts_at <= CURRENT_TIMESTAMP AND expires_at > CURRENT_TIMESTAMP
                """,
                (result, rowNumber) -> new Coupon(
                        result.getLong("id"),
                        result.getString("code"),
                        result.getString("discount_type"),
                        result.getBigDecimal("discount_value"),
                        result.getBigDecimal("minimum_order"),
                        result.getInt("usage_limit")),
                code);
        if (coupons.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This coupon is not available.");
        }
        Coupon coupon = coupons.getFirst();
        if (subtotal.compareTo(coupon.minimumOrder()) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your bag does not meet this coupon's minimum order.");
        }
        Integer used = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM coupon_usage WHERE coupon_id = ?",
                Integer.class,
                coupon.id());
        Integer usedByUser = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM coupon_usage WHERE coupon_id = ? AND user_id = ?",
                Integer.class,
                coupon.id(),
                userId);
        if ((coupon.usageLimit() > 0 && used != null && used >= coupon.usageLimit())
                || (usedByUser != null && usedByUser > 0)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This coupon has already been used or reached its limit.");
        }
        return coupon;
    }

    public record AddItemRequest(long productId, String size, String color, int quantity) {}

    public record CartLine(
            long itemId,
            long productId,
            Long variantId,
            String productName,
            String slug,
            String brand,
            String imageUrl,
            BigDecimal unitPrice,
            int availableStock,
            String size,
            String color,
            int quantity) {}

    public record CartView(
            List<CartLine> items,
            BigDecimal subtotal,
            BigDecimal discount,
            BigDecimal shipping,
            BigDecimal tax,
            BigDecimal total,
            String couponCode) {}

    private record Coupon(
            long id,
            String code,
            String type,
            BigDecimal value,
            BigDecimal minimumOrder,
            int usageLimit) {}
}
