ALTER TABLE public.search_listing
    ADD COLUMN inventory_status VARCHAR(255) NOT NULL DEFAULT 'AVAILABLE';

UPDATE public.search_listing search_row
SET inventory_status = listing.inventory_status
FROM public.listing listing
WHERE listing.id = search_row.id;

ALTER TABLE public.search_listing
    ADD CONSTRAINT search_listing_inventory_status_check
        CHECK ( search_listing.inventory_status IN (
            'AVAILABLE',
            'RESERVED',
            'SOLD_OUT'
        ));