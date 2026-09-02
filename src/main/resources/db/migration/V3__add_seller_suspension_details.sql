ALTER TABLE seller_profiles
    ADD COLUMN suspension_reason VARCHAR(500),
    ADD COLUMN suspended_by UUID;

ALTER TABLE seller_profiles
    ADD CONSTRAINT fk_seller_profiles_suspended_by
    FOREIGN KEY (suspended_by)
    REFERENCES users(id)