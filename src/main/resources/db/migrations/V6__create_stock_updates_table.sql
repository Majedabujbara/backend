CREATE TABLE stock_updates (
                               stock_update_id BIGSERIAL PRIMARY KEY,

                               stock_id INTEGER NOT NULL,
                               employee_id BIGINT NOT NULL,

                               previous_quantity INTEGER NOT NULL,
                               new_quantity INTEGER NOT NULL,

                               updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                               CONSTRAINT fk_stock_updates_stock
                                   FOREIGN KEY (stock_id)
                                       REFERENCES stock(stock_id),

                               CONSTRAINT fk_stock_updates_employee
                                   FOREIGN KEY (employee_id)
                                       REFERENCES people(person_id),

                               CONSTRAINT chk_stock_updates_previous_quantity
                                   CHECK (previous_quantity >= 0),

                               CONSTRAINT chk_stock_updates_new_quantity
                                   CHECK (new_quantity > previous_quantity)
);