ALTER TABLE orders
    ADD COLUMN buyer_fee              numeric(19, 2),
    ADD COLUMN buyer_percentage_rate  numeric(7, 6),
    ADD COLUMN buyer_fixed_rate       numeric(19, 2),
    ADD COLUMN commission             numeric(19, 2),
    ADD COLUMN seller_net             numeric(19, 2),
    ADD COLUMN seller_percentage_rate numeric(7, 6),
    ADD COLUMN seller_fixed_rate      numeric(19, 2);

ALTER TABLE order_item
    ADD COLUMN category_type_snapshot character varying(255);

ALTER TABLE listing
    ADD COLUMN currency character varying(255) NOT NULL DEFAULT 'EUR';
ALTER TABLE listing
    ADD CONSTRAINT listing_currency_check
        CHECK (((currency)::text = ANY
                ((ARRAY ['EUR'::character varying, 'USD'::character varying, 'JPY'::character varying, 'RUB'::character varying])::text[])));

UPDATE orders o
SET buyer_fee              = COALESCE(o.platform_fee_amount, 0),
    buyer_percentage_rate  = 0,
    buyer_fixed_rate       = COALESCE(o.platform_fee_amount, 0),
    commission             = 0,
    seller_net             = oi.line_total,
    seller_percentage_rate = 0,
    seller_fixed_rate      = 0
FROM order_item oi
WHERE oi.order_id = o.id;

UPDATE order_item oi
SET category_type_snapshot = c.category_type
FROM category c
WHERE c.id = oi.category_id;

ALTER TABLE orders
    ALTER COLUMN buyer_fee SET NOT NULL,
    ALTER COLUMN commission SET NOT NULL,
    ALTER COLUMN seller_net SET NOT NULL,
    ALTER COLUMN seller_percentage_rate SET NOT NULL,
    ALTER COLUMN seller_fixed_rate SET NOT NULL,
    ALTER COLUMN buyer_percentage_rate SET NOT NULL,
    ALTER COLUMN buyer_fixed_rate SET NOT NULL;

ALTER TABLE orders
    DROP COLUMN platform_fee_amount;

ALTER TABLE orders
    DROP CONSTRAINT orders_currency_check;
ALTER TABLE orders
    ADD CONSTRAINT orders_currency_check
        CHECK (((currency)::text = ANY
                ((ARRAY ['EUR'::character varying, 'USD'::character varying, 'JPY'::character varying, 'RUB'::character varying])::text[])));

ALTER TABLE payments
    DROP CONSTRAINT payments_currency_check;
ALTER TABLE payments
    ADD CONSTRAINT payments_currency_check
        CHECK (((currency)::text = ANY
                ((ARRAY ['EUR'::character varying, 'USD'::character varying, 'JPY'::character varying, 'RUB'::character varying])::text[])));

