-- Which order took the ingredients, so cancelling gives back exactly that. NULL when no order is involved.
ALTER TABLE ingredient_stock_updates ADD COLUMN order_id BIGINT NULL;
ALTER TABLE ingredient_stock_updates
    ADD CONSTRAINT fk_ingredient_stock_updates_order FOREIGN KEY (order_id) REFERENCES orders (order_id);
CREATE INDEX idx_ingredient_stock_updates_order_id ON ingredient_stock_updates (order_id);
