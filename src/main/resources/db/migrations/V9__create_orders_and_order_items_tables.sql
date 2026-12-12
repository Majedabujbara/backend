CREATE TABLE IF NOT EXISTS orders (
                                      order_id     BIGSERIAL      PRIMARY KEY,
                                      customer_id  BIGINT         NOT NULL,
                                      cafeteria_id BIGINT         NOT NULL,
                                      total_price  NUMERIC(10, 2) NOT NULL CHECK (total_price > 0),
    status       VARCHAR(20)    NOT NULL DEFAULT 'PENDING'
    CHECK (status IN ('PENDING', 'ACCEPTED', 'COMPLETED', 'CANCELLED')),
    created_at   TIMESTAMP(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES people(person_id),
    CONSTRAINT fk_orders_cafeteria FOREIGN KEY (cafeteria_id) REFERENCES cafeterias(cafeteria_id)
    );

CREATE INDEX IF NOT EXISTS idx_orders_customer_id ON orders(customer_id);
CREATE INDEX IF NOT EXISTS idx_orders_cafeteria_id ON orders(cafeteria_id);
CREATE INDEX IF NOT EXISTS idx_orders_status ON orders(status);

CREATE TABLE IF NOT EXISTS order_items (
                                           order_item_id BIGSERIAL      PRIMARY KEY,
                                           order_id      BIGINT         NOT NULL,
                                           stock_id      BIGINT         NOT NULL,
                                           item_name     VARCHAR(120)   NOT NULL,
    unit_price    NUMERIC(10, 2) NOT NULL CHECK (unit_price > 0),
    quantity      INTEGER        NOT NULL CHECK (quantity > 0),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_stock FOREIGN KEY (stock_id) REFERENCES stock(stock_id)
    );

CREATE INDEX IF NOT EXISTS idx_order_items_order_id ON order_items(order_id);
CREATE INDEX IF NOT EXISTS idx_order_items_stock_id ON order_items(stock_id);