-- V4: Create items table and partial unique index for active items

CREATE TABLE IF NOT EXISTS items (
                                     item_id SERIAL PRIMARY KEY,
                                     name    VARCHAR(120)   NOT NULL,
                                     price   NUMERIC(10, 2) NOT NULL CHECK (price > 0),
                                     active  BOOLEAN        NOT NULL DEFAULT TRUE
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_items_name_active
    ON items (LOWER(TRIM(name)))
    WHERE active = TRUE;

CREATE INDEX IF NOT EXISTS idx_items_active
    ON items (active);