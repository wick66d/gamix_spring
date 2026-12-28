-- A seller who wins before delivering goes back to work. If they then deliver nothing or the wrong thing, the buyer has to
-- be able to dispute the same order again. So: one active dispute per order, instead of one forever.
ALTER TABLE disputes
    DROP CONSTRAINT uq_disputes_order_id;

CREATE UNIQUE INDEX uq_disputes_order_id_active
    ON disputes (order_id)
    WHERE status IN ('OPEN', 'SELLER_CONTESTED');

-- Finding the newest dispute of an order.
CREATE INDEX idx_disputes_order_created_at
    ON disputes (order_id, created_at DESC);
