ALTER TABLE refund
    ADD CONSTRAINT uk_refund_provider_reference
        UNIQUE (provider, provider_refund_id);

-- At most one refund per order that isn't FAILED, so a retry can never send the money twice.
CREATE UNIQUE INDEX uq_refund_order_id_not_failed
    ON refund (order_id)
    WHERE status <> 'FAILED';
