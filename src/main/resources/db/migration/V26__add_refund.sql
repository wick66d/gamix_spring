CREATE TABLE refund
(
    id                    UUID           NOT NULL,
    status                VARCHAR(255)   NOT NULL,
    seller_id             UUID           NOT NULL,
    order_id              UUID           NOT NULL,
    provider              VARCHAR(255)   NOT NULL,
    provider_refund_id    VARCHAR(255),
    currency              VARCHAR(255)   NOT NULL,
    amount                numeric(19, 2) NOT NULL,
    idempotency_key       UUID           NOT NULL,
    version               BIGINT,
    created_at            timestamptz,
    started_processing_at timestamptz,
    completed_at          timestamptz,
    failed_at             timestamptz,
    failure_reason        VARCHAR(255),
    CONSTRAINT pk_refund PRIMARY KEY (id)
);

ALTER TABLE refund
    ADD CONSTRAINT uc_refund_idempotency_key UNIQUE (idempotency_key);