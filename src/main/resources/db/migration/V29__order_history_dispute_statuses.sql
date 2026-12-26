-- Disputes and refunds are now written to the order history. Its lists were made in V13, before these statuses
-- existed, so they would reject the new rows. ADMIN is whoever decides a dispute or refunds a completed order.
ALTER TABLE order_status_changes
    DROP CONSTRAINT order_status_changes_from_status_check,
    DROP CONSTRAINT order_status_changes_to_status_check,
    DROP CONSTRAINT order_status_changes_actor_type_check;

ALTER TABLE order_status_changes
    ADD CONSTRAINT order_status_changes_from_status_check
        CHECK (from_status IN ('PENDING_PAYMENT', 'PROCESSING_PAYMENT', 'CONFIRMED',
                               'IN_FULFILLMENT', 'DELIVERED', 'COMPLETED',
                               'EXPIRED', 'CANCELLED', 'DISPUTED', 'REFUND_PENDING', 'REFUNDED')),
    ADD CONSTRAINT order_status_changes_to_status_check
        CHECK (to_status IN ('PENDING_PAYMENT', 'PROCESSING_PAYMENT', 'CONFIRMED',
                             'IN_FULFILLMENT', 'DELIVERED', 'COMPLETED',
                             'EXPIRED', 'CANCELLED', 'DISPUTED', 'REFUND_PENDING', 'REFUNDED')),
    ADD CONSTRAINT order_status_changes_actor_type_check
        CHECK (actor_type IN ('BUYER', 'SELLER', 'ADMIN', 'SYSTEM'));

-- Orders that were already paid when V27 added the deadlines have none. A NULL never matches the accept-by job,
-- and a seller can't start an order without accept_by, so those orders would be stuck.
UPDATE orders
SET accept_by = now() + interval '24 hours'
WHERE order_status = 'CONFIRMED'
  AND accept_by IS NULL;

UPDATE orders
SET deliver_by = now() + interval '24 hours'
WHERE order_status = 'IN_FULFILLMENT'
  AND deliver_by IS NULL;

-- The accept-by job looks for these every minute.
CREATE INDEX idx_orders_confirmed_accept_by
    ON orders (accept_by)
    WHERE order_status = 'CONFIRMED';
