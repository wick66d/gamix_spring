-- 1. Remove the old list first: it doesn't allow PROCESSING_PAYMENT,
--    so the UPDATE below would be rejected.
ALTER TABLE orders
    DROP CONSTRAINT orders_order_status_check;

-- 2. Orders with a payment in flight get their own status.
--    Reads payment_status, so this must run before that column is dropped.
UPDATE orders
SET order_status = 'PROCESSING_PAYMENT'
WHERE order_status = 'PENDING_PAYMENT'
  AND payment_status = 'PROCESSING';

-- 3. The new list. Adding it checks every existing row,
--    so a leftover value (e.g. DISPUTED) fails here instead of staying in the data.
ALTER TABLE orders
    ADD CONSTRAINT orders_order_status_check
        CHECK (order_status IN ('PENDING_PAYMENT', 'PROCESSING_PAYMENT', 'CONFIRMED',
                                'IN_FULFILLMENT', 'DELIVERED', 'COMPLETED',
                                'EXPIRED', 'CANCELLED'));

ALTER TABLE orders
    ALTER COLUMN order_status SET NOT NULL;

-- 4. Last: the folded columns. Their own CHECK constraints are dropped with them.
ALTER TABLE orders
    DROP COLUMN payment_status,
    DROP COLUMN fulfillment_status;

-- 5. Payments: CHARGEBACK is gone from PaymentStatus.
ALTER TABLE payments
    DROP CONSTRAINT payments_status_check;

ALTER TABLE payments
    ADD CONSTRAINT payments_status_check
        CHECK (status IN ('NOT_STARTED', 'PROCESSING', 'CAPTURED', 'FAILED', 'REFUNDED'));