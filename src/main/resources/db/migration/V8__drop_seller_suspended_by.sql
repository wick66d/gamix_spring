ALTER TABLE seller_profiles
    DROP CONSTRAINT fk_seller_profiles_suspended_by;

ALTER TABLE seller_profiles
    DROP
        COLUMN suspended_by;