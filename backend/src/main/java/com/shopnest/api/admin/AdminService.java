package com.shopnest.api.admin;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopnest.api.commerce.OrderService;

@Service
public class AdminService {

    private static final List<String> ORDER_STATUSES =
            List.of("PENDING", "PLACED", "PROCESSING", "SHIPPED", "DELIVERED", "CANCELLED");

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final OrderService orderService;

    public AdminService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper, OrderService orderService) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.orderService = orderService;
    }

    @Transactional(readOnly = true)
    public DashboardView dashboard() {
        Metrics metrics = jdbcTemplate.queryForObject("""
                SELECT
                    COALESCE((SELECT SUM(total_amount) FROM orders WHERE status <> 'CANCELLED'), 0) AS revenue,
                    (SELECT COUNT(*) FROM orders) AS total_orders,
                    (SELECT COUNT(*)
                     FROM users u
                     JOIN user_roles ur ON ur.user_id = u.id
                     JOIN roles r ON r.id = ur.role_id AND r.name = 'CUSTOMER'
                     WHERE u.status = 'ACTIVE') AS customers,
                    (SELECT COUNT(*) FROM products WHERE active = TRUE) AS products,
                    (SELECT COUNT(*) FROM orders WHERE status IN ('PENDING', 'PLACED', 'PROCESSING')) AS pending_orders,
                    (SELECT COUNT(*) FROM orders WHERE status = 'DELIVERED') AS delivered_orders,
                    (SELECT COUNT(*) FROM products WHERE active = TRUE AND stock_quantity <= 8) AS low_stock
                """,
                (result, rowNumber) -> new Metrics(
                        result.getBigDecimal("revenue"),
                        result.getLong("total_orders"),
                        result.getLong("customers"),
                        result.getLong("products"),
                        result.getLong("pending_orders"),
                        result.getLong("delivered_orders"),
                        result.getLong("low_stock")));
        List<MonthlyRevenue> monthly = jdbcTemplate.query("""
                SELECT DATE_FORMAT(created_at, '%Y-%m') AS month,
                       COALESCE(SUM(total_amount), 0) AS revenue,
                       COUNT(*) AS order_count
                FROM orders
                WHERE created_at >= DATE_SUB(CURRENT_DATE, INTERVAL 5 MONTH)
                  AND status <> 'CANCELLED'
                GROUP BY DATE_FORMAT(created_at, '%Y-%m')
                ORDER BY month
                """,
                (result, rowNumber) -> new MonthlyRevenue(
                        result.getString("month"),
                        result.getBigDecimal("revenue"),
                        result.getLong("order_count")));
        List<AdminOrder> recentOrders = jdbcTemplate.query("""
                SELECT o.order_number, u.full_name, o.status, o.total_amount, o.created_at
                FROM orders o
                JOIN users u ON u.id = o.user_id
                ORDER BY o.created_at DESC
                LIMIT 8
                """,
                (result, rowNumber) -> new AdminOrder(
                        result.getString("order_number"),
                        result.getString("full_name"),
                        result.getString("status"),
                        result.getBigDecimal("total_amount"),
                        result.getTimestamp("created_at").toInstant()));
        return new DashboardView(metrics, monthly, recentOrders);
    }

    @Transactional(readOnly = true)
    public ProductPage products(String query, int page, int size) {
        validatePage(page, size);
        String search = query == null ? "" : query.trim();
        String contains = "%" + search + "%";
        List<AdminProduct> content = jdbcTemplate.query("""
                SELECT p.id, p.name, p.description, p.sku, p.slug, p.price, p.discount_price,
                       p.stock_quantity, p.active, p.featured, p.best_seller,
                       c.name AS category, b.name AS brand, p.image_url
                FROM products p
                JOIN categories c ON c.id = p.category_id
                JOIN brands b ON b.id = p.brand_id
                WHERE (? = '' OR p.name LIKE ? OR p.sku LIKE ? OR b.name LIKE ?)
                ORDER BY p.created_at DESC, p.id DESC
                LIMIT ? OFFSET ?
                """,
                (result, rowNumber) -> new AdminProduct(
                        result.getLong("id"),
                        result.getString("name"),
                        result.getString("description"),
                        result.getString("sku"),
                        result.getString("slug"),
                        result.getBigDecimal("price"),
                        result.getBigDecimal("discount_price"),
                        result.getInt("stock_quantity"),
                        result.getBoolean("active"),
                        result.getBoolean("featured"),
                        result.getBoolean("best_seller"),
                        result.getString("category"),
                        result.getString("brand"),
                        result.getString("image_url")),
                search, contains, contains, contains, size, page * size);
        Long total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM products p JOIN brands b ON b.id = p.brand_id
                WHERE (? = '' OR p.name LIKE ? OR p.sku LIKE ? OR b.name LIKE ?)
                """,
                Long.class,
                search, contains, contains, contains);
        return new ProductPage(content, page, size, total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public List<CategoryView> categories() {
        return jdbcTemplate.query("""
                SELECT id, name, slug, description, image_url, active
                FROM categories ORDER BY name
                """,
                (result, rowNumber) -> new CategoryView(
                        result.getLong("id"), result.getString("name"), result.getString("slug"),
                        result.getString("description"), result.getString("image_url"),
                        result.getBoolean("active")));
    }

    @Transactional
    public CategoryView createCategory(CategoryInput input) {
        String name = input.name().trim();
        String slug = requiredSlug(name);
        jdbcTemplate.update("""
                INSERT INTO categories (name, slug, description, image_url, active)
                VALUES (?, ?, ?, ?, ?)
                """,
                name, slug, input.description().trim(), input.imageUrl().trim(), input.active());
        Long id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return categoryById(id);
    }

    @Transactional
    public CategoryView updateCategory(long id, CategoryInput input) {
        String name = input.name().trim();
        jdbcTemplate.update("""
                UPDATE categories
                SET name = ?, slug = ?, description = ?, image_url = ?, active = ?
                WHERE id = ?
                """,
                name, requiredSlug(name), input.description().trim(), input.imageUrl().trim(),
                input.active(), id);
        return categoryById(id);
    }

    @Transactional(readOnly = true)
    public List<AdminBrand> brands() {
        return jdbcTemplate.query("SELECT id, name, slug, logo_url FROM brands ORDER BY name",
                (result, rowNumber) -> new AdminBrand(
                        result.getLong("id"), result.getString("name"), result.getString("slug"),
                        result.getString("logo_url")));
    }

    @Transactional
    public AdminBrand createBrand(BrandInput input) {
        String name = input.name().trim();
        jdbcTemplate.update("""
                INSERT INTO brands (name, slug, logo_url)
                VALUES (?, ?, ?)
                """,
                name, requiredSlug(name), normalizeOptional(input.logoUrl()));
        Long id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return brandById(id);
    }

    @Transactional
    public AdminBrand updateBrand(long id, BrandInput input) {
        String name = input.name().trim();
        jdbcTemplate.update("""
                UPDATE brands SET name = ?, slug = ?, logo_url = ? WHERE id = ?
                """,
                name, requiredSlug(name), normalizeOptional(input.logoUrl()), id);
        return brandById(id);
    }

    @Transactional
    public AdminProduct createProduct(ProductInput input) {
        validateProduct(input);
        requireExists("categories", input.categoryId());
        requireExists("brands", input.brandId());
        String slug = slug(input.name()) + "-" + slug(input.sku());
        String sizes = toJson(input.sizes());
        String colors = toJson(input.colors());
        String specifications = toJson(input.specifications());
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO products
                        (name, slug, description, sku, brand_id, category_id, image_url,
                         price, discount_price, stock_quantity, sizes, colors, specifications,
                         featured, best_seller, active)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS JSON), CAST(? AS JSON),
                            CAST(? AS JSON), ?, ?, TRUE)
                    """,
                    new String[] {"id"});
            statement.setString(1, input.name().trim());
            statement.setString(2, slug);
            statement.setString(3, input.description().trim());
            statement.setString(4, input.sku().trim().toUpperCase(Locale.ROOT));
            statement.setLong(5, input.brandId());
            statement.setLong(6, input.categoryId());
            statement.setString(7, input.imageUrl().trim());
            statement.setBigDecimal(8, input.price());
            statement.setBigDecimal(9, input.discountPrice());
            statement.setInt(10, input.stockQuantity());
            statement.setString(11, sizes);
            statement.setString(12, colors);
            statement.setString(13, specifications);
            statement.setBoolean(14, input.featured());
            statement.setBoolean(15, input.bestSeller());
            return statement;
        }, keyHolder);
        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("The database did not return an ID for the new product.");
        }
        long productId = generatedId.longValue();
        jdbcTemplate.update("""
                INSERT INTO product_images (product_id, image_url, alt_text, sort_order)
                VALUES (?, ?, ?, 0)
                """,
                productId, input.imageUrl().trim(), input.name().trim());
        jdbcTemplate.update(
                "INSERT INTO inventory (product_id, quantity, low_stock_threshold) VALUES (?, ?, 8)",
                productId,
                input.stockQuantity());
        createVariants(productId, input);
        return getProduct(productId);
    }

    @Transactional
    public AdminProduct updateProduct(long id, ProductInput input) {
        validateProduct(input);
        requireExists("categories", input.categoryId());
        requireExists("brands", input.brandId());
        int updated = jdbcTemplate.update("""
                UPDATE products
                SET name = ?, slug = ?, description = ?, sku = ?, brand_id = ?, category_id = ?,
                    image_url = ?, price = ?, discount_price = ?, featured = ?, best_seller = ?
                WHERE id = ? AND active = TRUE
                """,
                input.name().trim(),
                slug(input.name()) + "-" + slug(input.sku()),
                input.description().trim(),
                input.sku().trim().toUpperCase(Locale.ROOT),
                input.brandId(),
                input.categoryId(),
                input.imageUrl().trim(),
                input.price(),
                input.discountPrice(),
                input.featured(),
                input.bestSeller(),
                id);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active product not found.");
        }
        jdbcTemplate.update("""
                UPDATE product_images SET image_url = ?, alt_text = ?
                WHERE product_id = ? AND sort_order = 0
                """,
                input.imageUrl().trim(), input.name().trim(), id);
        return getProduct(id);
    }

    @Transactional
    public void deactivateProduct(long id) {
        int updated = jdbcTemplate.update("UPDATE products SET active = FALSE WHERE id = ?", id);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
        }
    }

    @Transactional
    public AdminProduct updateStock(long id, int quantity) {
        if (quantity < 0 || quantity > 100_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stock must be between 0 and 100,000.");
        }
        int updated = jdbcTemplate.update(
                "UPDATE products SET stock_quantity = ? WHERE id = ? AND active = TRUE",
                quantity, id);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active product not found.");
        }
        jdbcTemplate.update(
                "UPDATE inventory SET quantity = ?, updated_at = CURRENT_TIMESTAMP WHERE product_id = ?",
                quantity, id);
        List<Long> variants = jdbcTemplate.queryForList(
                "SELECT id FROM product_variants WHERE product_id = ? ORDER BY id",
                Long.class,
                id);
        if (!variants.isEmpty()) {
            int each = quantity / variants.size();
            int remainder = quantity % variants.size();
            for (int index = 0; index < variants.size(); index++) {
                jdbcTemplate.update(
                        "UPDATE product_variants SET stock_quantity = ? WHERE id = ?",
                        each + (index < remainder ? 1 : 0),
                        variants.get(index));
            }
        }
        return getProduct(id);
    }

    @Transactional(readOnly = true)
    public List<AdminOrder> orders(String query, String status) {
        String search = query == null ? "" : query.trim();
        String statusFilter = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        return jdbcTemplate.query("""
                SELECT o.order_number, u.full_name, o.status, o.total_amount, o.created_at
                FROM orders o JOIN users u ON u.id = o.user_id
                WHERE (? = '' OR o.order_number LIKE ? OR u.full_name LIKE ?)
                  AND (? = '' OR o.status = ?)
                ORDER BY o.created_at DESC
                LIMIT 200
                """,
                (result, rowNumber) -> new AdminOrder(
                        result.getString("order_number"),
                        result.getString("full_name"),
                        result.getString("status"),
                        result.getBigDecimal("total_amount"),
                        result.getTimestamp("created_at").toInstant()),
                search, "%" + search + "%", "%" + search + "%", statusFilter, statusFilter);
    }

    @Transactional
    public AdminOrder updateOrderStatus(String orderNumber, String newStatus) {
        String normalized = newStatus.trim().toUpperCase(Locale.ROOT);
        if (!ORDER_STATUSES.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported order status.");
        }
        List<String> existing = jdbcTemplate.queryForList(
                "SELECT status FROM orders WHERE order_number = ?",
                String.class,
                orderNumber);
        if (existing.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found.");
        }
        String current = existing.getFirst();
        if (current.equals(normalized)) return getOrder(orderNumber);
        if (!allowedTransition(current, normalized)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That order status transition is not allowed.");
        }
        if (normalized.equals("CANCELLED")) {
            orderService.cancelOrderAsAdmin(orderNumber);
        } else {
            jdbcTemplate.update("UPDATE orders SET status = ? WHERE order_number = ?", normalized, orderNumber);
            String shipmentStatus = switch (normalized) {
                case "SHIPPED" -> "IN_TRANSIT";
                case "DELIVERED" -> "DELIVERED";
                default -> "PROCESSING";
            };
            jdbcTemplate.update(
                    "UPDATE shipments SET status = ?, shipped_at = CASE WHEN ? = 'SHIPPED' THEN CURRENT_TIMESTAMP ELSE shipped_at END, delivered_at = CASE WHEN ? = 'DELIVERED' THEN CURRENT_TIMESTAMP ELSE delivered_at END WHERE order_id = (SELECT id FROM orders WHERE order_number = ?)",
                    shipmentStatus,
                    normalized,
                    normalized,
                    orderNumber);
        }
        return getOrder(orderNumber);
    }

    @Transactional(readOnly = true)
    public List<CustomerView> customers(String query, String status) {
        String search = query == null ? "" : query.trim();
        String statusFilter = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        return jdbcTemplate.query("""
                SELECT u.id, u.full_name, u.email, u.phone, u.status, u.created_at,
                       COUNT(DISTINCT o.id) AS order_count,
                       COALESCE(SUM(CASE WHEN o.status <> 'CANCELLED' THEN o.total_amount ELSE 0 END), 0) AS spend
                FROM users u
                JOIN user_roles ur ON ur.user_id = u.id
                JOIN roles r ON r.id = ur.role_id AND r.name = 'CUSTOMER'
                LEFT JOIN orders o ON o.user_id = u.id
                WHERE (? = '' OR u.full_name LIKE ? OR u.email LIKE ?)
                  AND (? = '' OR u.status = ?)
                GROUP BY u.id, u.full_name, u.email, u.phone, u.status, u.created_at
                ORDER BY u.created_at DESC
                LIMIT 200
                """,
                (result, rowNumber) -> new CustomerView(
                        result.getLong("id"),
                        result.getString("full_name"),
                        result.getString("email"),
                        result.getString("phone"),
                        result.getString("status"),
                        result.getTimestamp("created_at").toInstant(),
                        result.getLong("order_count"),
                        result.getBigDecimal("spend")),
                search, "%" + search + "%", "%" + search + "%", statusFilter, statusFilter);
    }

    @Transactional
    public CustomerView updateCustomerStatus(long id, String status) {
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!List.of("ACTIVE", "SUSPENDED").contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer status must be ACTIVE or SUSPENDED.");
        }
        int updated = jdbcTemplate.update("""
                UPDATE users u
                JOIN user_roles ur ON ur.user_id = u.id
                JOIN roles r ON r.id = ur.role_id AND r.name = 'CUSTOMER'
                SET u.status = ?
                WHERE u.id = ?
                """,
                normalized, id);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer account not found.");
        }
        return customersById(id);
    }

    @Transactional(readOnly = true)
    public List<CouponView> coupons() {
        return jdbcTemplate.query("""
                SELECT id, code, description, discount_type, discount_value, minimum_order,
                       usage_limit, starts_at, expires_at, active
                FROM coupons
                ORDER BY id DESC
                """,
                (result, rowNumber) -> new CouponView(
                        result.getLong("id"),
                        result.getString("code"),
                        result.getString("description"),
                        result.getString("discount_type"),
                        result.getBigDecimal("discount_value"),
                        result.getBigDecimal("minimum_order"),
                        result.getInt("usage_limit"),
                        result.getTimestamp("starts_at").toLocalDateTime(),
                        result.getTimestamp("expires_at").toLocalDateTime(),
                        result.getBoolean("active")));
    }

    @Transactional
    public CouponView createCoupon(CouponInput input) {
        if (!List.of("PERCENT", "FIXED").contains(input.discountType().toUpperCase(Locale.ROOT))
                || input.discountValue().signum() <= 0
                || input.minimumOrder().signum() < 0
                || input.usageLimit() < 0
                || !input.expiresAt().isAfter(input.startsAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coupon terms are invalid.");
        }
        String code = input.code().trim().toUpperCase(Locale.ROOT);
        jdbcTemplate.update("""
                INSERT INTO coupons
                    (code, description, discount_type, discount_value, minimum_order,
                     usage_limit, starts_at, expires_at, active)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, TRUE)
                """,
                code,
                input.description().trim(),
                input.discountType().toUpperCase(Locale.ROOT),
                input.discountValue(),
                input.minimumOrder(),
                input.usageLimit(),
                Timestamp.valueOf(input.startsAt()),
                Timestamp.valueOf(input.expiresAt()));
        return coupons().stream().filter(coupon -> coupon.code().equals(code)).findFirst().orElseThrow();
    }

    @Transactional
    public CouponView updateCouponActive(long id, boolean active) {
        int updated = jdbcTemplate.update("UPDATE coupons SET active = ? WHERE id = ?", active, id);
        if (updated == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Coupon not found.");
        return coupons().stream().filter(coupon -> coupon.id() == id).findFirst().orElseThrow();
    }

    @Transactional(readOnly = true)
    public List<BannerView> banners() {
        return jdbcTemplate.query("""
                SELECT id, title, subtitle, image_url, link_url, position, active, starts_at, expires_at
                FROM banners ORDER BY id DESC
                """,
                (result, rowNumber) -> new BannerView(
                        result.getLong("id"), result.getString("title"), result.getString("subtitle"),
                        result.getString("image_url"), result.getString("link_url"), result.getString("position"),
                        result.getBoolean("active"), result.getTimestamp("starts_at").toLocalDateTime(),
                        result.getTimestamp("expires_at").toLocalDateTime()));
    }

    @Transactional
    public BannerView createBanner(BannerInput input) {
        if (!input.expiresAt().isAfter(input.startsAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Banner end date must follow its start date.");
        }
        jdbcTemplate.update("""
                INSERT INTO banners (title, subtitle, image_url, link_url, position, active, starts_at, expires_at)
                VALUES (?, ?, ?, ?, ?, TRUE, ?, ?)
                """,
                input.title().trim(),
                input.subtitle().trim(),
                input.imageUrl().trim(),
                input.linkUrl().trim(),
                input.position().trim().toUpperCase(Locale.ROOT),
                Timestamp.valueOf(input.startsAt()),
                Timestamp.valueOf(input.expiresAt()));
        Long id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return banners().stream().filter(banner -> banner.id() == id).findFirst().orElseThrow();
    }

    @Transactional
    public BannerView updateBannerActive(long id, boolean active) {
        int updated = jdbcTemplate.update("UPDATE banners SET active = ? WHERE id = ?", active, id);
        if (updated == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Banner not found.");
        return banners().stream().filter(banner -> banner.id() == id).findFirst().orElseThrow();
    }

    private AdminProduct getProduct(long id) {
        List<AdminProduct> products = jdbcTemplate.query("""
                SELECT p.id, p.name, p.description, p.sku, p.slug, p.price, p.discount_price,
                       p.stock_quantity, p.active, p.featured, p.best_seller,
                       c.name AS category, b.name AS brand, p.image_url
                FROM products p
                JOIN categories c ON c.id = p.category_id
                JOIN brands b ON b.id = p.brand_id
                WHERE p.id = ?
                """,
                (result, rowNumber) -> new AdminProduct(
                        result.getLong("id"), result.getString("name"), result.getString("description"), result.getString("sku"),
                        result.getString("slug"), result.getBigDecimal("price"),
                        result.getBigDecimal("discount_price"), result.getInt("stock_quantity"),
                        result.getBoolean("active"), result.getBoolean("featured"),
                        result.getBoolean("best_seller"), result.getString("category"),
                        result.getString("brand"), result.getString("image_url")),
                id);
        if (products.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
        return products.getFirst();
    }

    private CategoryView categoryById(Long id) {
        if (id == null) throw new IllegalStateException("The database did not return an ID for the category.");
        List<CategoryView> results = jdbcTemplate.query("""
                SELECT id, name, slug, description, image_url, active
                FROM categories WHERE id = ?
                """,
                (result, rowNumber) -> new CategoryView(
                        result.getLong("id"), result.getString("name"), result.getString("slug"),
                        result.getString("description"), result.getString("image_url"),
                        result.getBoolean("active")),
                id);
        if (results.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found.");
        return results.getFirst();
    }

    private AdminBrand brandById(Long id) {
        if (id == null) throw new IllegalStateException("The database did not return an ID for the brand.");
        List<AdminBrand> results = jdbcTemplate.query("""
                SELECT id, name, slug, logo_url FROM brands WHERE id = ?
                """,
                (result, rowNumber) -> new AdminBrand(
                        result.getLong("id"), result.getString("name"), result.getString("slug"),
                        result.getString("logo_url")),
                id);
        if (results.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Brand not found.");
        return results.getFirst();
    }

    private AdminOrder getOrder(String number) {
        return jdbcTemplate.queryForObject("""
                SELECT o.order_number, u.full_name, o.status, o.total_amount, o.created_at
                FROM orders o JOIN users u ON u.id = o.user_id
                WHERE o.order_number = ?
                """,
                (result, rowNumber) -> new AdminOrder(
                        result.getString("order_number"), result.getString("full_name"),
                        result.getString("status"), result.getBigDecimal("total_amount"),
                        result.getTimestamp("created_at").toInstant()),
                number);
    }

    private CustomerView customersById(long id) {
        List<CustomerView> results = customers("", "").stream().filter(customer -> customer.id() == id).toList();
        if (results.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found.");
        return results.getFirst();
    }

    private void createVariants(long productId, ProductInput input) {
        List<String> sizes = input.sizes().isEmpty() ? java.util.Collections.singletonList(null) : input.sizes();
        List<String> colors = input.colors().isEmpty() ? java.util.Collections.singletonList(null) : input.colors();
        int count = sizes.size() * colors.size();
        int each = count == 0 ? 0 : input.stockQuantity() / count;
        int remainder = count == 0 ? 0 : input.stockQuantity() % count;
        int index = 0;
        for (String size : sizes) {
            for (String color : colors) {
                        String variation = (size == null ? "OS" : slug(size).toUpperCase(Locale.ROOT))
                                + (color == null ? "" : "-" + slug(color).toUpperCase(Locale.ROOT));
                jdbcTemplate.update("""
                        INSERT INTO product_variants (product_id, sku, size, color, stock_quantity, price_delta)
                        VALUES (?, ?, ?, ?, ?, 0)
                        """,
                        productId,
                        input.sku().trim().toUpperCase(Locale.ROOT) + "-" + variation,
                        size,
                        color,
                        each + (index++ < remainder ? 1 : 0));
            }
        }
    }

    private void validateProduct(ProductInput input) {
        if (input.sizes().stream().distinct().count() != input.sizes().size()
                || input.colors().stream().distinct().count() != input.colors().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product sizes and colours must be unique.");
        }
        if (input.price().signum() <= 0
                || input.discountPrice() != null && (input.discountPrice().signum() < 0
                        || input.discountPrice().compareTo(input.price()) >= 0)
                || input.stockQuantity() < 0
                || input.stockQuantity() > 100_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product price, discount, or stock is invalid.");
        }
    }

    private void requireExists(String table, long id) {
        if (!List.of("categories", "brands").contains(table)) throw new IllegalArgumentException("Unsupported lookup table.");
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE id = ?", Integer.class, id);
        if (count == null || count == 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid category and brand.");
    }

    private boolean allowedTransition(String current, String target) {
        return switch (current) {
            case "PENDING", "PLACED" -> List.of("PROCESSING", "CANCELLED").contains(target);
            case "PROCESSING" -> List.of("SHIPPED", "CANCELLED").contains(target);
            case "SHIPPED" -> target.equals("DELIVERED");
            default -> false;
        };
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be 1-100.");
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Could not serialize product data.", exception);
        }
    }

    private String slug(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    private String requiredSlug(String value) {
        String result = slug(value);
        if (result.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name must contain a letter or number.");
        }
        return result;
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record Metrics(BigDecimal revenue, long totalOrders, long customers, long products,
                          long pendingOrders, long deliveredOrders, long lowStock) {}
    public record MonthlyRevenue(String month, BigDecimal revenue, long orderCount) {}
    public record DashboardView(Metrics metrics, List<MonthlyRevenue> monthlyRevenue, List<AdminOrder> recentOrders) {}
    public record AdminOrder(String orderNumber, String customerName, String status, BigDecimal total, java.time.Instant createdAt) {}
    public record AdminProduct(long id, String name, String description, String sku, String slug, BigDecimal price,
                               BigDecimal discountPrice, int stockQuantity, boolean active, boolean featured,
                               boolean bestSeller, String category, String brand, String imageUrl) {}
    public record ProductPage(List<AdminProduct> content, int page, int size, long totalElements) {}
    public record CategoryInput(String name, String description, String imageUrl, boolean active) {}
    public record CategoryView(long id, String name, String slug, String description, String imageUrl, boolean active) {}
    public record BrandInput(String name, String logoUrl) {}
    public record AdminBrand(long id, String name, String slug, String logoUrl) {}
    public record ProductInput(
            String name, String description, String sku, long brandId, long categoryId, String imageUrl,
            BigDecimal price, BigDecimal discountPrice, int stockQuantity, List<String> sizes,
            List<String> colors, Map<String, String> specifications, boolean featured, boolean bestSeller) {}
    public record CustomerView(long id, String fullName, String email, String phone, String status,
                               java.time.Instant createdAt, long orderCount, BigDecimal spend) {}
    public record CouponInput(String code, String description, String discountType, BigDecimal discountValue,
                              BigDecimal minimumOrder, int usageLimit, LocalDateTime startsAt, LocalDateTime expiresAt) {}
    public record CouponView(long id, String code, String description, String discountType, BigDecimal discountValue,
                             BigDecimal minimumOrder, int usageLimit, LocalDateTime startsAt, LocalDateTime expiresAt,
                             boolean active) {}
    public record BannerInput(String title, String subtitle, String imageUrl, String linkUrl, String position,
                              LocalDateTime startsAt, LocalDateTime expiresAt) {}
    public record BannerView(long id, String title, String subtitle, String imageUrl, String linkUrl, String position,
                             boolean active, LocalDateTime startsAt, LocalDateTime expiresAt) {}
}
