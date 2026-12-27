package com.shopnest.api.commerce;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.shopnest.api.commerce.CartService.CartLine;
import com.shopnest.api.commerce.CartService.CartView;

@Service
public class OrderService {

    private static final List<String> PAYMENT_METHODS = List.of("COD", "UPI_DEMO", "CARD_DEMO", "NET_BANKING_DEMO");

    private final JdbcTemplate jdbcTemplate;
    private final CartService cartService;

    public OrderService(JdbcTemplate jdbcTemplate, CartService cartService) {
        this.jdbcTemplate = jdbcTemplate;
        this.cartService = cartService;
    }

    @Transactional
    public OrderView placeOrder(long userId, CheckoutRequest request) {
        String paymentMethod = request.paymentMethod().trim().toUpperCase(Locale.ROOT);
        if (!PAYMENT_METHODS.contains(paymentMethod)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a supported demo payment method.");
        }
        Integer addressCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM addresses WHERE id = ? AND user_id = ?",
                Integer.class,
                request.addressId(),
                userId);
        if (addressCount == null || addressCount == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose one of your saved delivery addresses.");
        }

        CartView cart = cartService.getCart(userId, request.couponCode());
        if (cart.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Your bag is empty.");
        }
        String orderNumber = "SN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
        jdbcTemplate.update("""
                INSERT INTO orders
                    (order_number, user_id, address_id, status, stock_reserved, subtotal, discount_amount,
                     shipping_amount, tax_amount, total_amount)
                VALUES (?, ?, ?, 'PLACED', TRUE, ?, ?, ?, ?, ?)
                """,
                orderNumber,
                userId,
                request.addressId(),
                cart.subtotal(),
                cart.discount(),
                cart.shipping(),
                cart.tax(),
                cart.total());
        long orderId = jdbcTemplate.queryForObject(
                "SELECT id FROM orders WHERE order_number = ?", Long.class, orderNumber);

        for (CartLine item : cart.items()) {
            decrementStock(item);
            jdbcTemplate.update("""
                    INSERT INTO order_items
                        (order_id, product_id, variant_id, product_name, sku, unit_price, quantity)
                    SELECT ?, p.id, ?, p.name, p.sku, ?, ?
                    FROM products p
                    WHERE p.id = ?
                    """,
                    orderId,
                    item.variantId(),
                    item.unitPrice(),
                    item.quantity(),
                    item.productId());
        }

        String paymentStatus = paymentMethod.equals("COD") ? "AWAITING_COD" : "SIMULATED_PAID";
        jdbcTemplate.update("""
                INSERT INTO payments (order_id, method, status, amount, demo_reference)
                VALUES (?, ?, ?, ?, ?)
                """,
                orderId,
                paymentMethod,
                paymentStatus,
                cart.total(),
                paymentMethod.equals("COD") ? null : "DEMO-" + orderNumber);
        jdbcTemplate.update("""
                INSERT INTO shipments (order_id, carrier, tracking_number, status)
                VALUES (?, 'SHOPNEST DEMO COURIER', ?, 'PROCESSING')
                """,
                orderId,
                "DEMO-" + orderNumber);

        if (cart.couponCode() != null) {
            Long couponId = jdbcTemplate.queryForObject(
                    "SELECT id FROM coupons WHERE code = ?", Long.class, cart.couponCode());
            jdbcTemplate.update(
                    "INSERT INTO coupon_usage (coupon_id, user_id, order_id) VALUES (?, ?, ?)",
                    couponId,
                    userId,
                    orderId);
        }

        cartService.clear(userId);
        return new OrderView(
                orderNumber,
                "PLACED",
                cart.subtotal(),
                cart.discount(),
                cart.shipping(),
                cart.tax(),
                cart.total(),
                cart.items().size());
    }

    @Transactional(readOnly = true)
    public List<OrderView> listOrders(long userId) {
        return jdbcTemplate.query("""
                SELECT order_number, status, subtotal, discount_amount, shipping_amount, tax_amount,
                       total_amount, created_at,
                       (SELECT COUNT(*) FROM order_items oi WHERE oi.order_id = o.id) AS item_count
                FROM orders o
                WHERE user_id = ?
                ORDER BY created_at DESC
                """,
                (result, rowNumber) -> new OrderView(
                        result.getString("order_number"),
                        result.getString("status"),
                        result.getBigDecimal("subtotal"),
                        result.getBigDecimal("discount_amount"),
                        result.getBigDecimal("shipping_amount"),
                        result.getBigDecimal("tax_amount"),
                        result.getBigDecimal("total_amount"),
                        result.getInt("item_count")),
                userId);
    }

    @Transactional(readOnly = true)
    public OrderView getOrder(long userId, String orderNumber) {
        List<OrderView> orders = jdbcTemplate.query("""
                SELECT order_number, status, subtotal, discount_amount, shipping_amount, tax_amount,
                       total_amount,
                       (SELECT COUNT(*) FROM order_items oi WHERE oi.order_id = o.id) AS item_count
                FROM orders o
                WHERE user_id = ? AND order_number = ?
                """,
                (result, rowNumber) -> new OrderView(
                        result.getString("order_number"),
                        result.getString("status"),
                        result.getBigDecimal("subtotal"),
                        result.getBigDecimal("discount_amount"),
                        result.getBigDecimal("shipping_amount"),
                        result.getBigDecimal("tax_amount"),
                        result.getBigDecimal("total_amount"),
                        result.getInt("item_count")),
                userId,
                orderNumber);
        if (orders.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found.");
        }
        return orders.getFirst();
    }

    @Transactional
    public OrderView cancelOrder(long userId, String orderNumber) {
        List<CancelCandidate> candidates = jdbcTemplate.query("""
                SELECT id, stock_reserved FROM orders
                WHERE user_id = ? AND order_number = ? AND status IN ('PENDING', 'PLACED', 'PROCESSING')
                FOR UPDATE
                """,
                (result, rowNumber) -> new CancelCandidate(result.getLong("id"), result.getBoolean("stock_reserved")),
                userId, orderNumber);
        if (candidates.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order can no longer be cancelled.");
        }
        long orderId = candidates.getFirst().id();
        if (candidates.getFirst().stockReserved()) {
            List<StockRestore> items = jdbcTemplate.query("""
                    SELECT oi.product_id, oi.quantity, oi.variant_id
                    FROM order_items oi
                    WHERE oi.order_id = ?
                    """,
                    (result, rowNumber) -> new StockRestore(
                            result.getLong("product_id"),
                            result.getInt("quantity"),
                            result.getObject("variant_id", Long.class)),
                    orderId);
            for (StockRestore item : items) {
                if (item.variantId() != null) {
                    jdbcTemplate.update(
                            "UPDATE product_variants SET stock_quantity = stock_quantity + ? WHERE id = ?",
                            item.quantity(),
                            item.variantId());
                }
                jdbcTemplate.update(
                        "UPDATE products SET stock_quantity = stock_quantity + ? WHERE id = ?",
                        item.quantity(),
                        item.productId());
                jdbcTemplate.update(
                        "UPDATE inventory SET quantity = quantity + ? WHERE product_id = ?",
                        item.quantity(),
                        item.productId());
            }
        }
        jdbcTemplate.update("UPDATE orders SET status = 'CANCELLED', stock_reserved = FALSE WHERE id = ?", orderId);
        jdbcTemplate.update("""
                UPDATE payments
                SET status = CASE WHEN method = 'COD' THEN 'CANCELLED' ELSE 'REFUND_SIMULATED' END
                WHERE order_id = ?
                """,
                orderId);
        jdbcTemplate.update("UPDATE shipments SET status = 'CANCELLED' WHERE order_id = ?", orderId);
        jdbcTemplate.update("DELETE FROM coupon_usage WHERE order_id = ?", orderId);
        return getOrder(userId, orderNumber);
    }

    @Transactional
    public void cancelOrderAsAdmin(String orderNumber) {
        Long userId = jdbcTemplate.query("""
                SELECT user_id
                FROM orders
                WHERE order_number = ? AND status IN ('PENDING', 'PLACED', 'PROCESSING')
                """,
                result -> result.next() ? result.getLong("user_id") : null,
                orderNumber);
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order can no longer be cancelled.");
        }
        cancelOrder(userId, orderNumber);
    }

    private void decrementStock(CartLine item) {
        int inventoryChanged = jdbcTemplate.update("""
                UPDATE inventory SET quantity = quantity - ?, updated_at = CURRENT_TIMESTAMP
                WHERE product_id = ? AND quantity >= ?
                """,
                item.quantity(),
                item.productId(),
                item.quantity());
        int productChanged = jdbcTemplate.update("""
                UPDATE products SET stock_quantity = stock_quantity - ?
                WHERE id = ? AND stock_quantity >= ?
                """,
                item.quantity(),
                item.productId(),
                item.quantity());
        if (inventoryChanged != 1 || productChanged != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock changed while placing your order. Refresh your bag.");
        }
        if (item.variantId() != null) {
            int variantChanged = jdbcTemplate.update("""
                    UPDATE product_variants SET stock_quantity = stock_quantity - ?
                    WHERE id = ? AND stock_quantity >= ?
                    """,
                    item.quantity(),
                    item.variantId(),
                    item.quantity());
            if (variantChanged != 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Selected variant is no longer available.");
            }
        }
    }

    public record CheckoutRequest(long addressId, String paymentMethod, String couponCode) {}

    public record OrderView(
            String orderNumber,
            String status,
            BigDecimal subtotal,
            BigDecimal discount,
            BigDecimal shipping,
            BigDecimal tax,
            BigDecimal total,
            int itemCount) {}

    private record StockRestore(long productId, int quantity, Long variantId) {}
    private record CancelCandidate(long id, boolean stockReserved) {}
}
