-- Add soft delete columns and partial unique indexes for active records

ALTER TABLE cafeterias
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP(6) NULL;

ALTER TABLE people
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP(6) NULL;

-- إزالة القيود الفريدة القديمة إن وجدت حتى لا تمنع إعادة الاستخدام بعد Soft Delete
ALTER TABLE people DROP CONSTRAINT IF EXISTS uk_people_email;
ALTER TABLE people DROP CONSTRAINT IF EXISTS people_email_key;
ALTER TABLE cafeterias DROP CONSTRAINT IF EXISTS cafeterias_name_key;
ALTER TABLE cafeterias DROP CONSTRAINT IF EXISTS cafeterias_phone_key;

-- Partial Unique Indexes للسجلات الفعّالة فقط (deleted_at IS NULL)
CREATE UNIQUE INDEX IF NOT EXISTS ux_people_email_active
    ON people (LOWER(email))
    WHERE deleted_at IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_cafeterias_name_active
    ON cafeterias (LOWER(name))
    WHERE deleted_at IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_cafeterias_phone_active
    ON cafeterias (phone)
    WHERE deleted_at IS NULL;

-- جدول العناصر والفهارس الخاصة به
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