-- TEARDOWN for local test-branch (Sprint 6 fake merge) -- run with backend STOPPED.
-- Reverses migrations applied by test-branch on the existing DB:
--   V14 add recipe_based to order_items            (PR #75)
--   V15 add order_id to ingredient_stock_updates   (PR #75)
--   V16 add item image and description             (PR #76, renamed from V14)
-- Deleting flyway_schema_history rows ALONE is not enough: these migrations are
-- not idempotent, so the columns/constraint/index must be dropped first.
-- Run: docker exec -i cafeteria_postgres psql -U postgres -d cafeteria_db < TEARDOWN_test-branch.sql

BEGIN;

-- V15 artifacts (constraint must go before its column)
ALTER TABLE ingredient_stock_updates DROP CONSTRAINT IF EXISTS fk_ingredient_stock_updates_order;
DROP INDEX IF EXISTS idx_ingredient_stock_updates_order_id;

-- V14 / V15 / V16 columns
ALTER TABLE order_items DROP COLUMN IF EXISTS recipe_based;
ALTER TABLE ingredient_stock_updates DROP COLUMN IF EXISTS order_id;
ALTER TABLE items DROP COLUMN IF EXISTS image_url;
ALTER TABLE items DROP COLUMN IF EXISTS description;

-- Flyway bookkeeping for the test-branch migrations
DELETE FROM flyway_schema_history
WHERE version IN ('14', '15', '16');

COMMIT;

-- Optional: remove Sprint 6 test data created by bruno-collection-sprint6 runs.
-- Uncomment only rows you created in the test run (ids/names below are examples):
-- DELETE FROM cafeteria_ingredients WHERE ingredient_id IN (SELECT ingredient_id FROM ingredients WHERE name LIKE 'Sprint6%');
-- DELETE FROM item_ingredients WHERE item_id IN (SELECT item_id FROM items WHERE name LIKE 'Sprint6%');
-- DELETE FROM ingredients WHERE name LIKE 'Sprint6%';
-- DELETE FROM items WHERE name LIKE 'Sprint6%';

-- Verify afterwards: started on main should boot clean, and this returns no rows:
-- SELECT version, description FROM flyway_schema_history WHERE version IN ('14','15','16');
