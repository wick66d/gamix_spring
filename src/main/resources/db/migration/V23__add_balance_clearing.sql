WITH currencies(currency) AS (VALUES ('EUR'),
                                     ('USD'))
INSERT
INTO ledger_account (id, type, owner_id, currency)
SELECT gen_random_uuid(),
       'BALANCE_CLEARING',
       NULL,
       c.currency
FROM currencies c
WHERE NOT EXISTS (SELECT 1
                  FROM ledger_account la
                  WHERE la.type = 'BALANCE_CLEARING'
                    AND la.owner_id IS NULL
                    AND la.currency = c.currency);

ALTER TABLE orders
    ADD COLUMN payment_method character varying(255),
    ADD CONSTRAINT orders_payment_method_check
        CHECK (payment_method IN ('EXTERNAL', 'BALANCE'));

UPDATE orders
SET payment_method = 'EXTERNAL'
WHERE order_status IN ('PROCESSING_PAYMENT', 'CONFIRMED', 'IN_FULFILLMENT', 'DELIVERED', 'COMPLETED');