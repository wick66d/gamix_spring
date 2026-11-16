CREATE TABLE delivery_codes
(
    id                UUID PRIMARY KEY,
    listing_id        BIGINT      NOT NULL REFERENCES listing (id),
    secret_ciphertext TEXT        NOT NULL,
    seller_id         UUID        NOT NULL,
    fingerprint       VARCHAR(64) NOT NULL, --HMAC-SHA256 hex is always 64 chars
    status            VARCHAR(20) NOT NULL,
    reservation_id    UUID,
    created_at        timestamptz NOT NULL,
    delivered_at      timestamptz,
    removed_at        timestamptz,

    constraint delivery_codes_status_check
        check (status in ('AVAILABLE', 'DELIVERED', 'REMOVED'))
);

CREATE UNIQUE INDEX uq_delivery_codes_seller_fingerprint
    ON delivery_codes (seller_id, fingerprint)
    WHERE status <> 'REMOVED';

CREATE INDEX idx_delivery_codes_listing_status
    ON delivery_codes (listing_id, status);

CREATE INDEX idx_delivery_codes_reservation_id
    ON delivery_codes (reservation_id);
