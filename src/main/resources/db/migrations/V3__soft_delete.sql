-- V3: Soft delete for people and cafeterias (deleted_at)
-- Flyway is not installed, so run this once by hand on every local database
-- (IntelliJ Database tool), AFTER pulling the entity changes. Safe to run twice.

-- 1. Soft-delete column: NULL = active, a timestamp = deleted at that time
ALTER TABLE people     ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP(6);
ALTER TABLE cafeterias ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP(6);

-- 2. Drop the old full UNIQUE constraints (email, cafeteria name, cafeteria phone).
--    Hibernate generated some of the names, so look them up instead of hard-coding.
DO $$
DECLARE r RECORD;
BEGIN
FOR r IN
SELECT conrelid::regclass AS tbl, conname
FROM pg_constraint
WHERE contype = 'u'
  AND conrelid IN ('people'::regclass, 'cafeterias'::regclass)
    LOOP
        EXECUTE format('ALTER TABLE %s DROP CONSTRAINT %I', r.tbl, r.conname);
END LOOP;
END $$;

-- 3. Unique among ACTIVE rows only, so a deleted email/name/phone can be reused
CREATE UNIQUE INDEX IF NOT EXISTS ux_people_email_active
    ON people (LOWER(email)) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_cafeterias_name_active
    ON cafeterias (LOWER(name)) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_cafeterias_phone_active
    ON cafeterias (phone) WHERE deleted_at IS NULL;