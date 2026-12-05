CREATE TABLE stock (
                       stock_id SERIAL PRIMARY KEY,
                       cafeteria_id INT NOT NULL,
                       item_id INT NOT NULL,
                       quantity INT NOT NULL CHECK (quantity >= 0),
                       active BOOLEAN NOT NULL DEFAULT TRUE,

                       CONSTRAINT fk_stock_cafeteria FOREIGN KEY (cafeteria_id) REFERENCES cafeterias(cafeteria_id),
                       CONSTRAINT fk_stock_item FOREIGN KEY (item_id) REFERENCES items(item_id),
                       CONSTRAINT uq_stock_cafeteria_item UNIQUE (cafeteria_id, item_id)
);