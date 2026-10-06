CREATE TABLE listing_moderation_actions
(
    id          UUID        NOT NULL,
    listing_id  BIGINT      NOT NULL,
    action_type VARCHAR(50) NOT NULL,
    from_status VARCHAR(50),
    to_status   VARCHAR(50) NOT NULL,
    actor_type  VARCHAR(20) NOT NULL,
    actor_id    UUID,
    reason      VARCHAR(1000),
    occurred_at timestamptz NOT NULL,
    CONSTRAINT pk_listing_moderation_actions PRIMARY KEY (id)
);

CREATE TABLE listing_reservations
(
    listing_id     BIGINT NOT NULL,
    quantity       BIGINT NOT NULL,
    reservation_id UUID   NOT NULL,
    CONSTRAINT pk_listing_reservations PRIMARY KEY (listing_id, reservation_id)
);


ALTER TABLE listing
    RENAME COLUMN approved_at TO last_approved_at;
ALTER TABLE listing
    RENAME COLUMN deleted_at TO last_deleted_at;
ALTER TABLE listing
    RENAME COLUMN paused_at TO last_paused_at;
ALTER TABLE listing
    RENAME COLUMN pause_reason TO last_pause_reason;
ALTER TABLE listing
    RENAME COLUMN rejected_at TO last_rejected_at;
ALTER TABLE listing
    RENAME COLUMN rejection_reason TO last_rejection_reason;
ALTER TABLE listing
    RENAME COLUMN updated_at TO last_updated_at;

ALTER TABLE listing
    ADD last_approved_by UUID;

ALTER TABLE listing
    ADD last_delete_source VARCHAR(255);

ALTER TABLE listing
    ADD last_deleted_by UUID;

ALTER TABLE listing
    ADD last_deletion_reason VARCHAR(255);

ALTER TABLE listing
    ADD last_pause_source VARCHAR(255);

ALTER TABLE listing
    ADD last_paused_by UUID;

ALTER TABLE listing
    ADD last_rejected_by UUID;

ALTER TABLE listing
    ADD last_resumed_at timestamptz;

ALTER TABLE listing
    ADD last_resumed_by UUID;

ALTER TABLE listing
    ADD title_key VARCHAR(512);

ALTER TABLE orders
    ADD reservation_id UUID;

UPDATE listing
SET title_key = lower(btrim(regexp_replace(normalize(title, NFKC), '[[:space:]]+', ' ', 'g')));

ALTER TABLE listing
    ALTER COLUMN title_key SET NOT NULL;

CREATE INDEX idx_listing_moderation_actions_listing_time ON listing_moderation_actions (listing_id, occurred_at);

ALTER TABLE listing_moderation_actions
    ADD CONSTRAINT FK_LISTING_MODERATION_ACTIONS_ON_LISTING FOREIGN KEY (listing_id) REFERENCES listing (id);

ALTER TABLE listing_reservations
    ADD CONSTRAINT fk_listing_reservations_on_listing FOREIGN KEY (listing_id) REFERENCES listing (id);

ALTER TABLE listing
    DROP
        COLUMN minimum_quantity;

ALTER TABLE search_listing
    ALTER COLUMN quantity_in_stock TYPE bigint;

ALTER TABLE search_listing
    DROP
        COLUMN category_type;

ALTER TABLE listing
    ALTER
        COLUMN description TYPE VARCHAR(2000) USING (description::VARCHAR(2000));

ALTER TABLE category
    ALTER COLUMN product_id SET NOT NULL;

ALTER TABLE platform
    ALTER COLUMN product_id SET NOT NULL;

ALTER TABLE region
    ALTER COLUMN product_id SET NOT NULL;

ALTER TABLE listing
    ALTER
        COLUMN title TYPE VARCHAR(120) USING (title::VARCHAR(120));

ALTER TABLE listing
    ALTER COLUMN title SET NOT NULL;

CREATE UNIQUE INDEX uq_product_name_case_insensitive
    ON product (lower(name));

ALTER TABLE category
    ADD CONSTRAINT uq_category_product_name UNIQUE (product_id, name);

ALTER TABLE platform
    ADD CONSTRAINT uk_platform_product_name UNIQUE (product_id, name);

ALTER TABLE region
    ADD CONSTRAINT uk_region_product_name UNIQUE (product_id, name);

CREATE UNIQUE INDEX uq_listing_offer_fingerprint_not_deleted
    ON listing (seller_id, product_id, category_id, platform_id, region_id, title_key)
    WHERE status <> 'DELETED';