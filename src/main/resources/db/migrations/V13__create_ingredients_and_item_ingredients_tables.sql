CREATE TABLE IF NOT EXISTS public.ingredients (
                                                  ingredient_id   SERIAL PRIMARY KEY,
                                                  name            VARCHAR(120) NOT NULL,
                                                  unit_price      NUMERIC(10, 2) NOT NULL,
                                                  base_unit       VARCHAR(16) NOT NULL,
                                                  stock_quantity  NUMERIC(14, 3) NOT NULL DEFAULT 0,
                                                  active          BOOLEAN NOT NULL DEFAULT TRUE,
                                                  deleted_at      TIMESTAMP NULL,
                                                  CONSTRAINT uk_ingredients_name UNIQUE (name),
                                                  CONSTRAINT chk_ingredients_unit_price CHECK (unit_price >= 0),
                                                  CONSTRAINT chk_ingredients_stock_quantity CHECK (stock_quantity >= 0),
                                                  CONSTRAINT chk_ingredients_base_unit CHECK (base_unit IN ('KG', 'G', 'L', 'ML', 'PCS'))
);

CREATE TABLE IF NOT EXISTS public.item_ingredients (
                                                       item_id            INTEGER NOT NULL,
                                                       ingredient_id      INTEGER NOT NULL,
                                                       quantity_required  NUMERIC(12, 3) NOT NULL,
                                                       unit               VARCHAR(16) NOT NULL,
                                                       removable          BOOLEAN NOT NULL DEFAULT FALSE,
                                                       CONSTRAINT pk_item_ingredients PRIMARY KEY (item_id, ingredient_id),
                                                       CONSTRAINT uk_item_ingredient UNIQUE (item_id, ingredient_id),
                                                       CONSTRAINT fk_item_ingredients_item FOREIGN KEY (item_id)
                                                           REFERENCES public.items (item_id),
                                                       CONSTRAINT fk_item_ingredients_ingredient FOREIGN KEY (ingredient_id)
                                                           REFERENCES public.ingredients (ingredient_id),
                                                       CONSTRAINT chk_item_ingredients_qty CHECK (quantity_required > 0),
                                                       CONSTRAINT chk_item_ingredients_unit CHECK (unit IN ('KG', 'G', 'L', 'ML', 'PCS'))
);

CREATE TABLE IF NOT EXISTS public.cafeteria_ingredients (
                                                            cafeteria_ingredient_id  SERIAL PRIMARY KEY,
                                                            cafeteria_id             INTEGER NOT NULL,
                                                            ingredient_id            INTEGER NOT NULL,
                                                            quantity                 NUMERIC(14, 3) NOT NULL DEFAULT 0,
                                                            active                   BOOLEAN NOT NULL DEFAULT TRUE,
                                                            deleted_at               TIMESTAMP NULL,
                                                            CONSTRAINT uk_cafeteria_ingredient UNIQUE (cafeteria_id, ingredient_id),
                                                            CONSTRAINT fk_cafeteria_ingredients_cafeteria FOREIGN KEY (cafeteria_id)
                                                                REFERENCES public.cafeterias (cafeteria_id),
                                                            CONSTRAINT fk_cafeteria_ingredients_ingredient FOREIGN KEY (ingredient_id)
                                                                REFERENCES public.ingredients (ingredient_id),
                                                            CONSTRAINT chk_cafeteria_ingredients_qty CHECK (quantity >= 0)
);

CREATE TABLE IF NOT EXISTS public.ingredient_stock_updates (
                                                               ingredient_stock_update_id  BIGSERIAL PRIMARY KEY,
                                                               employee_id                 BIGINT NOT NULL,
                                                               ingredient_id               INTEGER NOT NULL,
                                                               cafeteria_id                INTEGER NULL,
                                                               movement_type               VARCHAR(40) NOT NULL,
                                                               previous_quantity           NUMERIC(14, 3) NOT NULL,
                                                               new_quantity                NUMERIC(14, 3) NOT NULL,
                                                               unit                        VARCHAR(16) NOT NULL,
                                                               updated_at                  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                                               CONSTRAINT fk_ingredient_stock_updates_employee FOREIGN KEY (employee_id)
                                                                   REFERENCES public.people (person_id),
                                                               CONSTRAINT fk_ingredient_stock_updates_ingredient FOREIGN KEY (ingredient_id)
                                                                   REFERENCES public.ingredients (ingredient_id),
                                                               CONSTRAINT fk_ingredient_stock_updates_cafeteria FOREIGN KEY (cafeteria_id)
                                                                   REFERENCES public.cafeterias (cafeteria_id),
                                                               CONSTRAINT chk_ingredient_stock_updates_prev_qty CHECK (previous_quantity >= 0),
                                                               CONSTRAINT chk_ingredient_stock_updates_new_qty CHECK (new_quantity >= 0),
                                                               CONSTRAINT chk_ingredient_stock_updates_unit CHECK (unit IN ('KG', 'G', 'L', 'ML', 'PCS'))
);

CREATE TABLE IF NOT EXISTS public.order_item_removed_ingredients (
                                                                     order_item_removed_ingredient_id  BIGSERIAL PRIMARY KEY,
                                                                     order_item_id                     BIGINT NOT NULL,
                                                                     ingredient_id                     INTEGER NULL,
                                                                     ingredient_name                   VARCHAR(120) NOT NULL,
                                                                     CONSTRAINT fk_order_item_removed_ingredients_order_item FOREIGN KEY (order_item_id)
                                                                         REFERENCES public.order_items (order_item_id),
                                                                     CONSTRAINT fk_order_item_removed_ingredients_ingredient FOREIGN KEY (ingredient_id)
                                                                         REFERENCES public.ingredients (ingredient_id)
);

CREATE INDEX IF NOT EXISTS idx_item_ingredients_ingredient_id
    ON public.item_ingredients (ingredient_id);

CREATE INDEX IF NOT EXISTS idx_cafeteria_ingredients_ingredient_id
    ON public.cafeteria_ingredients (ingredient_id);

CREATE INDEX IF NOT EXISTS idx_ingredient_stock_updates_ingredient_id
    ON public.ingredient_stock_updates (ingredient_id);

CREATE INDEX IF NOT EXISTS idx_ingredient_stock_updates_employee_id
    ON public.ingredient_stock_updates (employee_id);

CREATE INDEX IF NOT EXISTS idx_ingredient_stock_updates_cafeteria_id
    ON public.ingredient_stock_updates (cafeteria_id);

CREATE INDEX IF NOT EXISTS idx_order_item_removed_ingredients_order_item_id
    ON public.order_item_removed_ingredients (order_item_id);