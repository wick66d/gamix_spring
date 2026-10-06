ALTER TABLE listing
    ADD COLUMN inventory_status VARCHAR(255),
    ADD COLUMN created_at TIMESTAMPTZ,
    ADD COLUMN updated_at TIMESTAMPTZ,
    ADD COLUMN submitted_at TIMESTAMPTZ,
    ADD COLUMN approved_at TIMESTAMPTZ,
    ADD COLUMN rejected_at TIMESTAMPTZ,
    ADD COLUMN rejection_reason VARCHAR(500),
    ADD COLUMN paused_at TIMESTAMPTZ,
    ADD COLUMN pause_reason VARCHAR(500),
    ADD COLUMN deleted_at TIMESTAMPTZ;

UPDATE public.listing
SET inventory_status =
    CASE
        WHEN status = 'RESERVED' THEN 'RESERVED'
        WHEN status = 'SOLD' THEN 'SOLD_OUT'
        WHEN COALESCE(quantity_in_stock, 0) = 0 THEN 'SOLD_OUT'
        ELSE 'AVAILABLE'
    END;

UPDATE public.listing
SET status =
        CASE
            WHEN status IN ('RESERVED', 'SOLD') THEN 'ACTIVE'
            WHEN status IS NULL THEN 'DRAFT'
            ELSE status
            END;

UPDATE public.listing
SET created_at = CURRENT_TIMESTAMP,
    updated_at = CURRENT_TIMESTAMP
WHERE created_at IS NULL
   OR updated_at IS NULL;

ALTER TABLE public.listing
    DROP CONSTRAINT listing_status_check;

ALTER TABLE public.listing
    ALTER COLUMN status SET NOT NULL,
    ALTER COLUMN inventory_status SET NOT NULL,
    ALTER COLUMN created_at SET NOT NULL,
    ALTER COLUMN updated_at SET NOT NULL,

    ADD CONSTRAINT listing_status_check
        CHECK (status IN (
                          'DRAFT',
                          'PENDING_REVIEW',
                          'REJECTED',
                          'ACTIVE',
                          'PAUSED',
                          'DELETED'
            )),

    ADD CONSTRAINT listing_inventory_status_check
        CHECK (inventory_status IN (
                                    'AVAILABLE',
                                    'RESERVED',
                                    'SOLD_OUT'
            ));

DELETE from public.search_listing
WHERE status IS DISTINCT FROM 'ACTIVE';

ALTER TABLE public.search_listing
    DROP CONSTRAINT search_listing_status_check,
    ALTER COLUMN status SET NOT NULL,
    ADD CONSTRAINT search_listing_status_check
        CHECK ( status = 'ACTIVE' );