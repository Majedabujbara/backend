CREATE TABLE IF NOT EXISTS orders (
                                      order_id BIGSERIAL PRIMARY KEY,
                                      customer_id BIGINT NOT NULL,
                                      cafeteria_id INTEGER NOT NULL,
                                      status VARCHAR(30) NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES people (person_id),
    CONSTRAINT fk_orders_cafeteria FOREIGN KEY (cafeteria_id) REFERENCES cafeterias (cafeteria_id)
    );

CREATE TABLE IF NOT EXISTS order_items (
                                           order_item_id BIGSERIAL PRIMARY KEY,
                                           order_id BIGINT NOT NULL,
                                           item_name VARCHAR(150) NOT NULL,
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (order_id) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS receipts (
                                        receipt_id BIGSERIAL PRIMARY KEY,
                                        receipt_number VARCHAR(50) NOT NULL UNIQUE,
    order_id BIGINT NOT NULL UNIQUE,
    total_amount NUMERIC(12, 2) NOT NULL,
    payment_method VARCHAR(50) NOT NULL,
    payment_date_time TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_receipts_order FOREIGN KEY (order_id) REFERENCES orders (order_id)
    );