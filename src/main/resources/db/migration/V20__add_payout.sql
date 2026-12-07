ALTER TABLE ONLY public.ledger_posting
    RENAME COLUMN order_id TO reference_id;


ALTER TABLE ONLY public.ledger_account
    DROP CONSTRAINT ledger_account_owner_matches_type,
    ADD CONSTRAINT ledger_account_owner_matches_type CHECK (
        (type IN ('SELLER_PENDING', 'SELLER_AVAILABLE', 'SELLER_PAYOUT_PENDING') AND owner_id IS NOT NULL)
            OR
        (type NOT IN ('SELLER_PENDING', 'SELLER_AVAILABLE', 'SELLER_PAYOUT_PENDING') AND owner_id IS NULL)
        );

CREATE TABLE public.payout
(
    id                    uuid                   NOT NULL,
    status                character varying(255) NOT NULL,
    seller_id             uuid                   NOT NULL,
    provider              character varying(255) NOT NULL,
    provider_payout_id    character varying(255),
    currency              character varying(255) NOT NULL,
    amount                numeric(19, 2)         NOT NULL,
    idempotency_key       uuid                   NOT NULL,
    version               bigint,
    created_at            timestamptz,
    started_processing_at timestamptz,
    completed_at          timestamptz,
    failed_at             timestamptz,
    failure_reason        character varying(255)

);

ALTER TABLE payout
    ADD CONSTRAINT uk_payout_idempotency_key
        UNIQUE (idempotency_key),
    ADD CONSTRAINT uk_payout_provider_reference
        UNIQUE (provider, provider_payout_id);