ALTER TABLE ingredient_stock_updates
    ADD COLUMN discarded_quantity NUMERIC(14, 3) NOT NULL DEFAULT 0,
    ADD CONSTRAINT chk_ingredient_stock_updates_discarded_qty CHECK (discarded_quantity >= 0);
