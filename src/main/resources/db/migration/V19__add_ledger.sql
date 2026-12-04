CREATE TABLE public.ledger_account
(
    id       uuid PRIMARY KEY       NOT NULL,
    type     character varying(255) NOT NULL,
    owner_id uuid                   NULL,
    currency character varying(255) NOT NULL
);

CREATE TABLE public.ledger_transfer
(
    id                uuid PRIMARY KEY NOT NULL,
    from_account_id   uuid             NOT NULL,
    to_account_id     uuid             NOT NULL,
    ledger_posting_id uuid             NOT NULL,
    amount            numeric(19, 2)   NOT NULL
);

CREATE TABLE public.ledger_posting
(
    id          uuid PRIMARY KEY       NOT NULL,
    type        character varying(255) NOT NULL,
    order_id    uuid                   NOT NULL,
    occurred_at timestamptz            NOT NULL
);

ALTER TABLE ONLY public.ledger_transfer
    ADD CONSTRAINT fk_ledger_from_account_constraint FOREIGN KEY (from_account_id) REFERENCES public.ledger_account (id),
    ADD CONSTRAINT fk_ledger_to_account_constraint FOREIGN KEY (to_account_id) REFERENCES public.ledger_account (id),
    ADD CONSTRAINT fk_ledger_posting_constraint FOREIGN KEY (ledger_posting_id) REFERENCES public.ledger_posting (id),
    ADD CONSTRAINT amount_positive CHECK ( amount > 0 ),
    ADD CONSTRAINT ledger_transfer_different_accounts CHECK (from_account_id <> to_account_id);

ALTER TABLE ONLY public.ledger_account
    ADD CONSTRAINT ledger_account_owner_matches_type CHECK (
        (type IN ('SELLER_PENDING', 'SELLER_AVAILABLE') AND owner_id IS NOT NULL)
            OR
        (type NOT IN ('SELLER_PENDING', 'SELLER_AVAILABLE') AND owner_id IS NULL)
        );

CREATE UNIQUE INDEX uq_ledger_account_created
    ON ledger_account (type, owner_id, currency) NULLS NOT DISTINCT;

CREATE UNIQUE INDEX uq_ledger_posting_created
    ON ledger_posting (type, order_id);

WITH ledger_types(type) AS (VALUES ('PROVIDER'),
                                   ('PLATFORM_PENDING'),
                                   ('COMMISSION_REVENUE'),
                                   ('BUYER_FEE_REVENUE')),
     currencies(currency) AS (VALUES ('EUR'),
                                     ('JPY'),
                                     ('RUB'),
                                     ('USD'))
INSERT
INTO ledger_account (id, type, owner_id, currency)
SELECT gen_random_uuid(),
       lt.type,
       NULL,
       c.currency
FROM ledger_types lt
         CROSS JOIN currencies c
WHERE NOT EXISTS (SELECT 1
                  FROM ledger_account la
                  WHERE la.type = lt.type
                    AND la.owner_id IS NULL
                    AND la.currency = c.currency);