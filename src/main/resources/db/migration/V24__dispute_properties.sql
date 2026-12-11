ALTER TABLE orders
    ADD disputed_at         timestamptz,
    ADD refund_started_at   timestamptz,
    ADD refunded_at         timestamptz,
    ADD resolved_dispute_at timestamptz;

ALTER TABLE orders
    DROP CONSTRAINT orders_order_status_check;

ALTER TABLE orders
    ADD CONSTRAINT orders_order_status_check
        CHECK (order_status IN ('PENDING_PAYMENT', 'PROCESSING_PAYMENT', 'CONFIRMED',
                                'IN_FULFILLMENT', 'DELIVERED', 'COMPLETED',
                                'EXPIRED', 'CANCELLED', 'DISPUTED', 'REFUND_PENDING', 'REFUNDED'));

