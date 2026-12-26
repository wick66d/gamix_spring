CREATE TABLE disputes
(
    id                       uuid PRIMARY KEY,
    order_id                 uuid          NOT NULL REFERENCES orders (id),
    buyer_id                 uuid          NOT NULL,
    seller_id                uuid          NOT NULL,
    status                   varchar(50)   NOT NULL,
    reason                   varchar(50)   NOT NULL,
    buyer_evidence           varchar(2000) NOT NULL,
    seller_response          varchar(2000),
    seller_response_deadline timestamptz   NOT NULL,
    resolved_by              uuid,
    resolution_note          varchar(1000),
    created_at               timestamptz   NOT NULL,
    resolved_at              timestamptz,
    version                  bigint        NOT NULL,

    CONSTRAINT uq_disputes_order_id UNIQUE (order_id),
    CONSTRAINT disputes_status_check
        CHECK (status IN ('OPEN', 'SELLER_CONTESTED', 'RESOLVED_BUYER', 'RESOLVED_SELLER')),
    CONSTRAINT disputes_reason_check
        CHECK (reason IN ('LATE_DELIVERY', 'NOT_RECEIVED', 'NOT_AS_DESCRIBED',
                          'CODE_NOT_WORKING', 'ACCOUNT_RECOVERED', 'OTHER'))
);

-- The deadline job looks for these every minute.
CREATE INDEX idx_disputes_open_deadline
    ON disputes (seller_response_deadline)
    WHERE status = 'OPEN';

CREATE INDEX idx_disputes_seller_status
    ON disputes (seller_id, status, created_at);
