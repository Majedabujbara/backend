ALTER TABLE ingredients RENAME COLUMN unit_price TO buy_price;
ALTER TABLE ingredient_stock_updates RENAME COLUMN employee_id TO performed_by_user_id;
ALTER TABLE stock_updates RENAME COLUMN employee_id TO performed_by_user_id;
CREATE UNIQUE INDEX IF NOT EXISTS ux_ingredients_name_active ON ingredients (LOWER(name)) WHERE deleted_at IS NULL;
