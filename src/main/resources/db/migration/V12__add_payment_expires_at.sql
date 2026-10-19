ALTER TABLE payments
    ADD COLUMN expires_at timestamp(6) with time zone;

-- Payments already in flight get a deadline; a NULL never matches "expires_at <= now".
UPDATE payments
SET expires_at = created_at + interval '30 minutes'
WHERE status = 'PROCESSING';

-- The job's query filters on status and sorts by expires_at.
CREATE INDEX idx_payments_status_expires_at ON payments (status, expires_at);