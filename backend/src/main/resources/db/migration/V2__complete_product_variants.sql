INSERT IGNORE INTO product_variants
    (product_id, sku, size, color, stock_quantity, price_delta)
SELECT
    p.id,
    CASE
        WHEN c.color = 'Midnight' AND s.size IS NOT NULL
            THEN CONCAT(p.sku, '-', UPPER(REPLACE(s.size, ' ', '')))
        WHEN c.color = 'Midnight'
            THEN CONCAT(p.sku, '-OS')
        ELSE CONCAT(
            p.sku, '-', COALESCE(UPPER(REPLACE(s.size, ' ', '')), 'OS'),
            '-', UPPER(REPLACE(c.color, ' ', ''))
        )
    END,
    s.size,
    c.color,
    GREATEST(
        1,
        FLOOR(p.stock_quantity / GREATEST(JSON_LENGTH(p.sizes), 1) / JSON_LENGTH(p.colors))
    ),
    0
FROM products p
JOIN JSON_TABLE(p.colors, '$[*]' COLUMNS (color VARCHAR(60) PATH '$')) c
LEFT JOIN JSON_TABLE(p.sizes, '$[*]' COLUMNS (size VARCHAR(40) PATH '$')) s ON TRUE;
