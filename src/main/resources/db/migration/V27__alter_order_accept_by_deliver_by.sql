ALTER TABLE orders
    ADD COLUMN accept_by  timestamptz,
    ADD COLUMN deliver_by timestamptz