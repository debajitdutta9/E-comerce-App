package com.shopnest.api;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.shopnest.api.catalog.Brand;
import com.shopnest.api.catalog.BrandRepository;
import com.shopnest.api.catalog.Category;
import com.shopnest.api.catalog.CategoryRepository;
import com.shopnest.api.catalog.Product;
import com.shopnest.api.catalog.ProductRepository;

@Component
public class DemoDataSeeder implements ApplicationRunner {

    private static final List<CategorySeed> CATEGORY_DATA = List.of(
            new CategorySeed("Electronics", "Smart everyday technology and home electronics.",
                    "photo-1505740420928-5e560c06d30e", 1499,
                    List.of("Wireless Noise-Cancelling Headphones", "Portable Bluetooth Speaker",
                            "4K UHD IPS Monitor", "Hot-Swap Mechanical Keyboard", "Ergonomic Wireless Mouse",
                            "8-in-1 USB-C Docking Station", "4K Autofocus Streaming Webcam",
                            "Smart Colour LED Bulb", "2TB Portable SSD", "Dual-Band Wi-Fi 7 Router"),
                    List.of("Sony", "Samsung", "JBL", "Logitech"), List.of()),
            new CategorySeed("Mobiles & Accessories", "Phones and dependable accessories for everyday use.",
                    "photo-1511707171634-5f897ff02aa9", 899,
                    List.of("Nova 5G Smartphone 256GB", "Orbit Android Phone 128GB", "MagSafe Clear Phone Case",
                            "65W GaN USB-C Charger", "Tempered Glass Screen Guard 2-Pack",
                            "20,000mAh Fast-Charge Power Bank", "True Wireless Earbuds Pro",
                            "Braided USB-C Cable 2m", "Foldable Wireless Charging Stand",
                            "Universal Travel Adapter 65W"),
                    List.of("Apple", "OnePlus", "Xiaomi", "Samsung"), List.of()),
            new CategorySeed("Fashion - Men", "Modern wardrobe essentials, made for daily wear.",
                    "photo-1523381210434-271e8be1f52b", 799,
                    List.of("Classic Oxford Cotton Shirt", "Relaxed Fit Denim Jeans", "Everyday Pique Polo",
                            "Lightweight Bomber Jacket", "Premium Crew-Neck T-Shirt", "Tailored Chino Trousers",
                            "Merino Blend Zip Sweater", "Linen Weekend Shirt", "Water-Resistant Windbreaker",
                            "Cotton Lounge Joggers"),
                    List.of("Levi's", "H&M", "Nike", "Adidas"), List.of("S", "M", "L", "XL", "XXL")),
            new CategorySeed("Fashion - Women", "Thoughtful silhouettes and versatile wardrobe favourites.",
                    "photo-1483985988355-763728e1935b", 899,
                    List.of("Floral Wrap Midi Dress", "Soft Knit Cardigan", "High-Rise Straight Jeans",
                            "Relaxed Linen Co-Ord Set", "Everyday Cotton Kurta", "Tailored Wide-Leg Trousers",
                            "Ribbed Layering Top", "Lightweight Puffer Jacket", "Pleated Occasion Skirt",
                            "Classic Trench Coat"),
                    List.of("Zara", "H&M", "Puma", "Levi's"), List.of("XS", "S", "M", "L", "XL")),
            new CategorySeed("Home & Kitchen", "Useful, well-designed pieces for a more comfortable home.",
                    "photo-1616486338812-3dadae4b4ace", 499,
                    List.of("Ceramic Pour-Over Coffee Set", "Cotton Percale Bedsheet Set",
                            "Cast-Iron Dutch Oven 5L", "Bamboo Storage Basket Set", "Rechargeable Table Lamp",
                            "Stainless Steel Kettle 1.7L", "Stoneware Dinner Set 16-Piece",
                            "Memory Foam Pillow Pair", "Digital Kitchen Scale", "Handwoven Cotton Throw"),
                    List.of("Philips", "Prestige", "IKEA", "Home Centre"), List.of()),
            new CategorySeed("Beauty & Personal Care", "Trusted daily-care essentials and feel-good rituals.",
                    "photo-1596462502278-27bfdc403348", 249,
                    List.of("Hydrating Face Serum 30ml", "Daily Mineral Sunscreen SPF 50",
                            "Nourishing Shampoo 400ml", "Vitamin C Brightening Moisturizer",
                            "Gentle Foaming Cleanser", "Argan Repair Hair Mask", "Matte Lip Colour Set",
                            "Rosewater Body Lotion", "Electric Facial Cleansing Brush",
                            "Overnight Repair Hand Cream"),
                    List.of("Lakme", "Mamaearth", "Nykaa", "Philips"), List.of()),
            new CategorySeed("Sports & Fitness", "Reliable gear for training, recovery, and the outdoors.",
                    "photo-1461896836934-ffe607ba8211", 399,
                    List.of("Adjustable Dumbbell Pair 2-10kg", "Non-Slip Yoga Mat 6mm",
                            "Stainless Steel Shaker Bottle", "Performance Running T-Shirt",
                            "Resistance Band Set 5-Piece", "Digital Jump Rope", "Compact Foam Roller",
                            "Breathable Training Shorts", "Insulated Sports Water Bottle",
                            "Lightweight Trail Running Cap"),
                    List.of("Decathlon", "Puma", "Adidas", "Nike"), List.of("S", "M", "L", "XL")),
            new CategorySeed("Books", "Stories, ideas, and practical guides worth keeping.",
                    "photo-1507842217343-583bb7270b66", 199,
                    List.of("The Art of Slow Living", "The Practical Home Cook", "A Beginner's Guide to Investing",
                            "The Illustrated Atlas of Earth", "Small Gardens, Big Ideas",
                            "The Essential Science Reader", "Modern Indian Short Stories",
                            "Everyday Design Principles", "The Complete Bread Handbook",
                            "A Pocket Guide to Mindfulness"),
                    List.of("Penguin", "HarperCollins", "Oxford", "Tata"), List.of()),
            new CategorySeed("Grocery", "Pantry staples and thoughtfully sourced everyday favourites.",
                    "photo-1542838132-92c53300491e", 99,
                    List.of("Organic Darjeeling Tea 250g", "Cold-Pressed Groundnut Oil 1L",
                            "Single-Origin Coffee Beans 500g", "Raw Forest Honey 500g",
                            "Wholegrain Rolled Oats 1kg", "Unpolished Basmati Rice 5kg",
                            "Roasted Almonds 400g", "Classic Masala Chai Blend",
                            "Stone-Ground Peanut Butter 500g", "Organic Jaggery Powder 1kg"),
                    List.of("Tata", "Amul", "Organic India", "Tata"), List.of()),
            new CategorySeed("Watches", "Precise timepieces with considered everyday design.",
                    "photo-1523275335684-37898b6baf30", 1199,
                    List.of("Minimalist Quartz Watch 40mm", "Classic Leather Strap Watch",
                            "Digital Sports Watch 100m", "Solar Powered Field Watch",
                            "Stainless Steel Mesh Watch", "Automatic Skeleton Watch",
                            "Slim Rose-Gold Dress Watch", "Chronograph Everyday Watch",
                            "Kids' Water-Resistant Watch", "Smart Fitness Watch with GPS"),
                    List.of("Titan", "Casio", "Fossil", "Samsung"), List.of()),
            new CategorySeed("Footwear", "Comfort-first footwear for work, weekends, and movement.",
                    "photo-1542291026-7eec264c27ff", 999,
                    List.of("Everyday Knit Running Shoes", "Classic Low-Top Canvas Sneakers",
                            "Cushioned Walking Shoes", "Leather Derby Office Shoes",
                            "Lightweight Trail Trainers", "Adjustable Comfort Sandals",
                            "Slip-On Knit Loafers", "High-Top Court Sneakers",
                            "Water-Resistant Hiking Boots", "Minimal Leather Slides"),
                    List.of("Nike", "Adidas", "Puma", "Decathlon"), List.of("6", "7", "8", "9", "10", "11")),
            new CategorySeed("Gaming", "Immersive gear and accessories for every kind of player.",
                    "photo-1593305841991-05c297ba4575", 599,
                    List.of("Wireless Gaming Headset 7.1", "Mechanical RGB Gaming Keyboard",
                            "Precision Optical Gaming Mouse", "27-inch 165Hz Gaming Monitor",
                            "Wireless Bluetooth Game Controller", "Ergonomic Gaming Chair",
                            "USB Streaming Microphone Kit", "Portable Handheld Game Console",
                            "High-Speed 1TB NVMe SSD", "Dual-Fan Laptop Cooling Stand"),
                    List.of("Sony", "Nintendo", "Logitech", "Samsung"), List.of()));

    private static final List<String> BANNER_TITLES = List.of(
            "Good things, chosen well", "Make room for better", "Fresh finds for every day",
            "Small upgrades, big joy", "Style that feels like you", "A brighter kind of home",
            "Move at your own pace", "Pages for a curious mind", "Everyday, reimagined",
            "The SHOPNEST edit");

    private final JdbcTemplate jdbcTemplate;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public DemoDataSeeder(
            JdbcTemplate jdbcTemplate,
            CategoryRepository categoryRepository,
            BrandRepository brandRepository,
            ProductRepository productRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (categoryRepository.count() > 0) {
            return;
        }

        seedRoles();
        List<Category> categories = categoryRepository.saveAll(CATEGORY_DATA.stream()
                .map(seed -> new Category(seed.name(), slug(seed.name()), seed.description(), imageUrl(seed.imageId())))
                .toList());
        Map<String, Category> categoriesBySlug = categories.stream()
                .collect(Collectors.toMap(Category::getSlug, category -> category));

        Set<String> brandNames = new TreeSet<>();
        CATEGORY_DATA.forEach(category -> brandNames.addAll(category.brands()));
        List<Brand> brands = brandRepository.saveAll(brandNames.stream()
                .map(name -> new Brand(name, slug(name), null))
                .toList());
        Map<String, Brand> brandsBySlug = brands.stream()
                .collect(Collectors.toMap(Brand::getSlug, brand -> brand));

        List<Product> products = createProducts(categoriesBySlug, brandsBySlug);
        products = productRepository.saveAll(products);
        seedProductImagesAndInventory(products);

        List<SeedUser> customers = seedUsers();
        seedCoupons();
        seedBanners();
        seedReviews(customers, products);
        seedOrders(customers, products);
    }

    private void seedRoles() {
        for (String role : List.of("CUSTOMER", "ADMIN", "STAFF")) {
            jdbcTemplate.update("INSERT INTO roles (name) VALUES (?)", role);
        }
    }

    private List<Product> createProducts(Map<String, Category> categories, Map<String, Brand> brands) {
        List<Product> products = new ArrayList<>();
        int sequence = 0;
        for (CategorySeed category : CATEGORY_DATA) {
            String categorySlug = slug(category.name());
            for (int index = 0; index < category.products().size(); index++) {
                String name = category.products().get(index);
                String productSlug = slug(name) + "-" + categorySlug;
                String sku = "SN-" + String.format("%03d", ++sequence);
                BigDecimal price = BigDecimal.valueOf(category.basePrice() + (index * 379L) + (sequence % 5) * 127L);
                BigDecimal discount = sequence % 3 == 0
                        ? null
                        : price.multiply(new BigDecimal("0.85")).setScale(2, RoundingMode.HALF_UP);
                Brand brand = brands.get(slug(category.brands().get(index % category.brands().size())));
                Category entityCategory = categories.get(categorySlug);
                BigDecimal rating = BigDecimal.valueOf(41 + sequence % 9).movePointLeft(1).setScale(2);
                List<String> colors = List.of("Midnight", "Ivory", "Sage");
                Map<String, String> specifications = new LinkedHashMap<>();
                specifications.put("Brand", brand.getName());
                specifications.put("Category", category.name());
                specifications.put("Collection", "SHOPNEST Everyday");
                specifications.put("Warranty", "1 year limited warranty");
                products.add(new Product(
                        name,
                        productSlug,
                        name + " by " + brand.getName()
                                + " is selected for dependable everyday performance, considered materials, "
                                + "and a comfortable balance of quality and value.",
                        sku,
                        brand,
                        entityCategory,
                        imageUrl(category.imageId()),
                        price,
                        discount,
                        12 + (sequence * 7) % 180,
                        rating,
                        25 + (sequence * 13) % 740,
                        category.sizes(),
                        colors,
                        specifications,
                        sequence % 7 == 0,
                        sequence % 4 == 0));
            }
        }
        return products;
    }

    private void seedProductImagesAndInventory(List<Product> products) {
        for (Product product : products) {
            jdbcTemplate.update(
                    "INSERT INTO product_images (product_id, image_url, alt_text, sort_order) VALUES (?, ?, ?, ?)",
                    product.getId(), product.getImageUrl(), product.getName(), 0);
            jdbcTemplate.update(
                    "INSERT INTO product_images (product_id, image_url, alt_text, sort_order) VALUES (?, ?, ?, ?)",
                    product.getId(), product.getImageUrl() + "&auto=format&fit=crop&w=900&q=85",
                    product.getName() + " detail", 1);
            jdbcTemplate.update(
                    "INSERT INTO inventory (product_id, quantity, low_stock_threshold) VALUES (?, ?, ?)",
                    product.getId(), product.getStockQuantity(), 8);

            if (!product.getSizes().isEmpty()) {
                for (String size : product.getSizes()) {
                    jdbcTemplate.update("""
                            INSERT INTO product_variants (product_id, sku, size, color, stock_quantity, price_delta)
                            VALUES (?, ?, ?, ?, ?, 0)
                            """,
                            product.getId(),
                            product.getSku() + "-" + slug(size).toUpperCase(),
                            size,
                            "Midnight",
                            Math.max(1, product.getStockQuantity() / product.getSizes().size()));
                }
            }
        }
    }

    private List<SeedUser> seedUsers() {
        long customerRole = roleId("CUSTOMER");
        long adminRole = roleId("ADMIN");
        long staffRole = roleId("STAFF");
        List<SeedUser> customers = new ArrayList<>();
        for (int index = 0; index < 30; index++) {
            String email = index == 0 ? "customer@shopnest.com" : "customer%02d@shopnest.com".formatted(index + 1);
            long userId = createUser(
                    "ShopNest Customer " + (index + 1),
                    email,
                    index == 0 ? "Customer@123" : "Customer@123",
                    customerRole,
                    index + 1);
            long addressId = jdbcTemplate.queryForObject(
                    "SELECT id FROM addresses WHERE user_id = ? AND is_default = TRUE", Long.class, userId);
            customers.add(new SeedUser(userId, addressId));
        }

        List<StaffSeed> staff = List.of(
                new StaffSeed("SHOPNEST Admin", "admin@shopnest.com", "Admin@123", adminRole),
                new StaffSeed("SHOPNEST Operations", "operations@shopnest.com", "Staff@123", staffRole),
                new StaffSeed("SHOPNEST Catalog", "catalog@shopnest.com", "Staff@123", staffRole),
                new StaffSeed("SHOPNEST Support", "support@shopnest.com", "Staff@123", staffRole),
                new StaffSeed("SHOPNEST Inventory", "inventory@shopnest.com", "Staff@123", staffRole));
        for (int index = 0; index < staff.size(); index++) {
            StaffSeed seed = staff.get(index);
            createUser(seed.name(), seed.email(), seed.password(), seed.roleId(), 40 + index);
        }
        return customers;
    }

    private long createUser(String name, String email, String password, long roleId, int addressNumber) {
        jdbcTemplate.update(
                "INSERT INTO users (full_name, email, password_hash, phone) VALUES (?, ?, ?, ?)",
                name, email, passwordEncoder.encode(password), "+91-90000-%05d".formatted(addressNumber));
        long userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
        jdbcTemplate.update("INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)", userId, roleId);
        jdbcTemplate.update("""
                INSERT INTO addresses
                    (user_id, label, recipient_name, phone, line1, city, state, postal_code, country, is_default)
                VALUES (?, 'Home', ?, ?, ?, ?, ?, ?, 'India', TRUE)
                """,
                userId, name, "+91-90000-%05d".formatted(addressNumber),
                "%d Sample Market Road".formatted(addressNumber),
                "Kolkata", "West Bengal", "700%03d".formatted(addressNumber));
        return userId;
    }

    private long roleId(String role) {
        return jdbcTemplate.queryForObject("SELECT id FROM roles WHERE name = ?", Long.class, role);
    }

    private void seedCoupons() {
        Instant start = Instant.now().minus(30, ChronoUnit.DAYS);
        Instant expiry = Instant.now().plus(365, ChronoUnit.DAYS);
        for (int index = 1; index <= 15; index++) {
            String code = index == 1 ? "NEST10" : "SHOP%02d".formatted(index);
            String type = index % 3 == 0 ? "FIXED" : "PERCENT";
            BigDecimal value = type.equals("FIXED")
                    ? BigDecimal.valueOf(100 + index * 25)
                    : BigDecimal.valueOf(5 + index % 16);
            jdbcTemplate.update("""
                    INSERT INTO coupons
                        (code, description, discount_type, discount_value, minimum_order, usage_limit, starts_at, expires_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    code, "SHOPNEST demo savings offer " + index, type, value, BigDecimal.valueOf(499),
                    500, Timestamp.from(start), Timestamp.from(expiry));
        }
    }

    private void seedBanners() {
        Instant start = Instant.now().minus(1, ChronoUnit.DAYS);
        Instant expiry = Instant.now().plus(180, ChronoUnit.DAYS);
        for (int index = 0; index < BANNER_TITLES.size(); index++) {
            CategorySeed category = CATEGORY_DATA.get(index % CATEGORY_DATA.size());
            jdbcTemplate.update("""
                    INSERT INTO banners
                        (title, subtitle, image_url, link_url, position, starts_at, expires_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    BANNER_TITLES.get(index),
                    "Explore considered picks in " + category.name() + ".",
                    imageUrl(category.imageId()),
                    "/category/" + slug(category.name()),
                    index < 3 ? "HERO" : "PROMOTION",
                    Timestamp.from(start),
                    Timestamp.from(expiry));
        }
    }

    private void seedReviews(List<SeedUser> customers, List<Product> products) {
        for (int index = 0; index < 40; index++) {
            SeedUser customer = customers.get(index % customers.size());
            Product product = products.get(index);
            jdbcTemplate.update("""
                    INSERT INTO reviews (product_id, user_id, rating, title, body)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    product.getId(),
                    customer.id(),
                    4 + index % 2,
                    List.of("A lovely everyday pick", "Great quality for the price", "Exactly what I needed")
                            .get(index % 3),
                    "The " + product.getName()
                            + " arrived in good condition and has been dependable in everyday use.");
        }
    }

    private void seedOrders(List<SeedUser> customers, List<Product> products) {
        List<String> statuses = List.of("DELIVERED", "DELIVERED", "SHIPPED", "PROCESSING", "PENDING");
        List<String> methods = List.of("COD", "UPI_DEMO", "CARD_DEMO", "NET_BANKING_DEMO");
        for (int index = 0; index < 50; index++) {
            SeedUser customer = customers.get(index % customers.size());
            Product product = products.get((index * 7) % products.size());
            int quantity = 1 + index % 3;
            BigDecimal unitPrice = product.getDiscountPrice() == null ? product.getPrice() : product.getDiscountPrice();
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
            BigDecimal shipping = subtotal.compareTo(BigDecimal.valueOf(2000)) >= 0
                    ? BigDecimal.ZERO : BigDecimal.valueOf(99);
            BigDecimal tax = subtotal.multiply(new BigDecimal("0.05")).setScale(2, RoundingMode.HALF_UP);
            BigDecimal total = subtotal.add(shipping).add(tax);
            String orderNumber = "SN-DEMO-%05d".formatted(index + 1);
            String status = statuses.get(index % statuses.size());
            jdbcTemplate.update("""
                    INSERT INTO orders
                        (order_number, user_id, address_id, status, subtotal, discount_amount,
                         shipping_amount, tax_amount, total_amount)
                    VALUES (?, ?, ?, ?, ?, 0, ?, ?, ?)
                    """,
                    orderNumber, customer.id(), customer.addressId(), status, subtotal, shipping, tax, total);
            long orderId = jdbcTemplate.queryForObject(
                    "SELECT id FROM orders WHERE order_number = ?", Long.class, orderNumber);
            jdbcTemplate.update("""
                    INSERT INTO order_items (order_id, product_id, product_name, sku, unit_price, quantity)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    orderId, product.getId(), product.getName(), product.getSku(), unitPrice, quantity);
            String paymentMethod = methods.get(index % methods.size());
            jdbcTemplate.update("""
                    INSERT INTO payments (order_id, method, status, amount, demo_reference)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    orderId,
                    paymentMethod,
                    paymentMethod.equals("COD") ? "PENDING" : "SIMULATED_PAID",
                    total,
                    paymentMethod.equals("COD") ? null : "DEMO-PAY-%05d".formatted(index + 1));
            String shipmentStatus = status.equals("DELIVERED") ? "DELIVERED"
                    : status.equals("SHIPPED") ? "IN_TRANSIT" : "LABEL_CREATED";
            jdbcTemplate.update("""
                    INSERT INTO shipments (order_id, carrier, tracking_number, status)
                    VALUES (?, 'SHOPNEST DEMO COURIER', ?, ?)
                    """,
                    orderId, "DEMO-TRACK-%05d".formatted(index + 1), shipmentStatus);
        }
    }

    private static String slug(String value) {
        return value.toLowerCase()
                .replace("&", "and")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }

    private static String imageUrl(String imageId) {
        return "https://images.unsplash.com/" + imageId + "?auto=format&fit=crop&w=700&q=85";
    }

    private record CategorySeed(
            String name,
            String description,
            String imageId,
            int basePrice,
            List<String> products,
            List<String> brands,
            List<String> sizes) {}

    private record SeedUser(long id, long addressId) {}

    private record StaffSeed(String name, String email, String password, long roleId) {}
}
