ALTER TABLE order_item
    ADD COLUMN listing_type_snapshot VARCHAR(255);

UPDATE order_item oi
SET listing_type_snapshot = l.listing_type
FROM listing l
WHERE l.id = oi.listing_id;

ALTER TABLE order_item
    ALTER COLUMN listing_type_snapshot SET NOT NULL;

ALTER TABLE order_item
    ADD CONSTRAINT order_item_listing_type_snapshot_check
        CHECK ( listing_type_snapshot IN ('INGAMEMANUALTRADE', 'AUTODELIVERY'));