CREATE TABLE seller_profiles(
    user_id UUID PRIMARY KEY,
    onboarding_status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    submitted_at TIMESTAMPTZ,
    verified_at TIMESTAMPTZ,
    rejected_at TIMESTAMPTZ,
    suspended_at TIMESTAMPTZ,
    rejection_reason VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_seller_profiles_user
        FOREIGN KEY (user_id)
        REFERENCES users(id),

    CONSTRAINT ck_seller_profiles_status
        CHECK (onboarding_status IN (
            'DRAFT',
            'PENDING_REVIEW',
            'VERIFIED',
            'REJECTED',
            'SUSPENDED'
            ))

);

CREATE INDEX idx_seller_profiles_onboarding_status
    ON seller_profiles(onboarding_status);