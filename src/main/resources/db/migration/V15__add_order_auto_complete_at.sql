ALTER TABLE orders
    ADD COLUMN auto_complete_at timestamp(6) with time zone;

UPDATE orders o
SET auto_complete_at = COALESCE(o.delivered_at, now()) +
                       CASE oi.listing_type_snapshot
                           WHEN 'AUTODELIVERY' THEN interval '24 hours'
                           ELSE INTERVAL '72 hours'
                           END
FROM order_item oi
WHERE oi.order_id = o.id
  AND o.order_status = 'DELIVERED';

CREATE INDEX idx_orders_delivered_auto_complete_at
    ON orders (auto_complete_at)
    WHERE order_status = 'DELIVERED';