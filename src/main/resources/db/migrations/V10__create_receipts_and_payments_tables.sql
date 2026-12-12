CREATE TABLE IF NOT EXISTS receipts (
                                        receipt_id     BIGSERIAL      PRIMARY KEY,
                                        receipt_number VARCHAR(64)    NOT NULL UNIQUE,
                                        order_id       BIGINT         NOT NULL UNIQUE,
                                        cafeteria_name VARCHAR(150)   NOT NULL,
                                        total_amount   NUMERIC(10, 2) NOT NULL CHECK (total_amount > 0),
                                        issued_at      TIMESTAMP(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                        CONSTRAINT fk_receipts_order FOREIGN KEY (order_id) REFERENCES orders(order_id)
);

CREATE INDEX IF NOT EXISTS idx_receipts_order_id ON receipts(order_id);

CREATE TABLE IF NOT EXISTS payments (
                                        payment_id               BIGSERIAL      PRIMARY KEY,
                                        receipt_id               BIGINT         NOT NULL UNIQUE,
                                        payment_method           VARCHAR(30)    NOT NULL DEFAULT 'CASH'
                                            CHECK (payment_method IN ('CASH')),
                                        amount                   NUMERIC(10, 2) NOT NULL CHECK (amount > 0),
                                        paid_at                  TIMESTAMP(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                        confirmed_by_employee_id BIGINT         NOT NULL,
                                        CONSTRAINT fk_payments_receipt FOREIGN KEY (receipt_id) REFERENCES receipts(receipt_id),
                                        CONSTRAINT fk_payments_confirmed_by_employee FOREIGN KEY (confirmed_by_employee_id) REFERENCES people(person_id)
);

CREATE INDEX IF NOT EXISTS idx_payments_receipt_id ON payments(receipt_id);
CREATE INDEX IF NOT EXISTS idx_payments_confirmed_by_employee_id ON payments(confirmed_by_employee_id);