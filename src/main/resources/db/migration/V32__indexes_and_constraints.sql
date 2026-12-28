-- Match @Size(max = 500) on ListingReasonRequest
ALTER TABLE listing
    ALTER COLUMN last_deletion_reason TYPE VARCHAR(500);

-- Missing hot indexes (ledger_transfer FKs, scheduled jobs, search, orders, refunds)

-- every payout or balance payment calls SellerBalanceService.java:38,109 → balanceOf(account),
-- which sums to_account_id and from_account_id
-- while holding a row lock on ledger_account.
-- Without these indexes, Postgres scans the entire ledger_transfer table twice per balance check.
CREATE INDEX idx_ledger_transfer_to_account ON ledger_transfer (to_account_id);
CREATE INDEX idx_ledger_transfer_from_account ON ledger_transfer (from_account_id);
CREATE INDEX idx_ledger_transfer_posting ON ledger_transfer (ledger_posting_id);

-- A partial index that only stores currently PENDING_PAYMENT rows instead of millions of old COMPLETED/EXPIRED rows
CREATE INDEX idx_orders_pending_expires_at ON orders (expires_at)
    WHERE order_status = 'PENDING_PAYMENT';
CREATE INDEX idx_orders_buyer_created_at ON orders (buyer_id, created_at DESC);
CREATE UNIQUE INDEX uq_orders_reservation_id ON orders (reservation_id); --1:1 guarantee

CREATE INDEX idx_order_item_seller_id ON order_item (seller_id);
CREATE INDEX idx_order_item_listing_id ON order_item (listing_id);

CREATE UNIQUE INDEX uq_payments_order_id_not_failed ON payments (order_id)
    WHERE status <> 'FAILED'; --Guarantees at most one live/captured payment per order
CREATE INDEX idx_payments_order_status ON payments (order_id, status);

CREATE INDEX idx_refund_order_created_at ON refund (order_id, created_at DESC);
CREATE INDEX idx_refund_status_created_at ON refund (status, created_at);

CREATE INDEX idx_disputes_status_created_at ON disputes (status, created_at);
CREATE INDEX idx_payout_seller_created_at ON payout (seller_id, created_at DESC);

CREATE INDEX idx_listing_status_submitted_at ON listing (status, submitted_at DESC);
CREATE INDEX idx_listing_seller_status ON listing (seller_id, status);

CREATE INDEX idx_search_listing_browse ON search_listing (market_type, product_id, category_id, status, inventory_status);
CREATE INDEX idx_search_listing_seller ON search_listing (seller_id, status, inventory_status);
CREATE INDEX idx_search_platform_product ON search_platform (product_id);
CREATE INDEX idx_search_region_product ON search_region (product_id);

-- Missing CHECK constraints on financial & lifecycle tables
ALTER TABLE refund
    ADD CONSTRAINT refund_status_check CHECK (status IN ('REQUESTED', 'IN_PROGRESS', 'COMPLETED', 'FAILED')),
    ADD CONSTRAINT refund_amount_positive CHECK (amount > 0);

ALTER TABLE payout
    ADD CONSTRAINT payout_status_check CHECK (status IN ('REQUESTED', 'IN_PROGRESS', 'COMPLETED', 'FAILED')),
    ADD CONSTRAINT payout_amount_positive CHECK (amount > 0);

ALTER TABLE ledger_account
    ADD CONSTRAINT ledger_account_type_check CHECK (type IN (
                                                             'PROVIDER', 'SELLER_PENDING', 'SELLER_AVAILABLE',
                                                             'BALANCE_CLEARING',
                                                             'SELLER_PAYOUT_PENDING', 'PLATFORM_PENDING',
                                                             'COMMISSION_REVENUE', 'BUYER_FEE_REVENUE'
        ));

ALTER TABLE ledger_posting
    ADD CONSTRAINT ledger_posting_type_check CHECK (type IN (
                                                             'ORDER_PAID', 'ORDER_COMPLETED', 'BALANCE_PAYMENT',
                                                             'PAYOUT_PENDING', 'PAYOUT_COMPLETE', 'PAYOUT_FAILED',
                                                             'ORDER_REFUNDED'
        ));

ALTER TABLE order_item
    ALTER COLUMN category_type_snapshot SET NOT NULL,
    ADD CONSTRAINT order_item_category_type_check CHECK (category_type_snapshot IN (
                                                                                    'CURRENCY', 'ACCOUNT', 'ITEMS',
                                                                                    'SERVICE', 'TOPUPS',
                                                                                    'GAMES', 'SOFTWARE', 'GIFTCARDS',
                                                                                    'COURSES', 'SUBSCRIPTIONS'
        ));