DO $$
    DECLARE
        cafeteria_type text;
    BEGIN
        SELECT data_type
        INTO cafeteria_type
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'cafeterias'
          AND column_name = 'cafeteria_id';

        IF cafeteria_type = 'bigint' THEN
            -- إسقاط القيود المرتبطة بـ cafeterias.cafeteria_id فقط إذا كانت موجودة
            IF EXISTS (
                SELECT 1 FROM information_schema.table_constraints
                WHERE table_schema = 'public' AND table_name = 'people' AND constraint_name = 'fk_people_cafeteria'
            ) THEN
                ALTER TABLE public.people DROP CONSTRAINT fk_people_cafeteria;
            END IF;

            IF EXISTS (
                SELECT 1 FROM information_schema.table_constraints
                WHERE table_schema = 'public' AND table_name = 'orders' AND constraint_name = 'fk_orders_cafeteria'
            ) THEN
                ALTER TABLE public.orders DROP CONSTRAINT fk_orders_cafeteria;
            END IF;

            IF EXISTS (
                SELECT 1 FROM information_schema.table_constraints
                WHERE table_schema = 'public' AND table_name = 'stock' AND constraint_name = 'fk_stock_cafeteria'
            ) THEN
                ALTER TABLE public.stock DROP CONSTRAINT fk_stock_cafeteria;
            END IF;

            -- تحويل cafeterias أولاً
            ALTER TABLE public.cafeterias
                ALTER COLUMN cafeteria_id TYPE integer;

            -- تحويل الأعمدة التي ما زالت bigint فقط
            IF EXISTS (
                SELECT 1 FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name = 'people'
                  AND column_name = 'cafeteria_id' AND data_type = 'bigint'
            ) THEN
                ALTER TABLE public.people ALTER COLUMN cafeteria_id TYPE integer;
            END IF;

            IF EXISTS (
                SELECT 1 FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name = 'orders'
                  AND column_name = 'cafeteria_id' AND data_type = 'bigint'
            ) THEN
                ALTER TABLE public.orders ALTER COLUMN cafeteria_id TYPE integer;
            END IF;

            IF EXISTS (
                SELECT 1 FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name = 'stock'
                  AND column_name = 'cafeteria_id' AND data_type = 'bigint'
            ) THEN
                ALTER TABLE public.stock ALTER COLUMN cafeteria_id TYPE integer;
            END IF;

            -- إعادة إنشاء القيود إذا لم تكن موجودة
            IF NOT EXISTS (
                SELECT 1 FROM information_schema.table_constraints
                WHERE table_schema = 'public' AND table_name = 'people' AND constraint_name = 'fk_people_cafeteria'
            ) THEN
                ALTER TABLE public.people
                    ADD CONSTRAINT fk_people_cafeteria
                        FOREIGN KEY (cafeteria_id) REFERENCES public.cafeterias (cafeteria_id);
            END IF;

            IF NOT EXISTS (
                SELECT 1 FROM information_schema.table_constraints
                WHERE table_schema = 'public' AND table_name = 'orders' AND constraint_name = 'fk_orders_cafeteria'
            ) THEN
                ALTER TABLE public.orders
                    ADD CONSTRAINT fk_orders_cafeteria
                        FOREIGN KEY (cafeteria_id) REFERENCES public.cafeterias (cafeteria_id);
            END IF;

            IF NOT EXISTS (
                SELECT 1 FROM information_schema.table_constraints
                WHERE table_schema = 'public' AND table_name = 'stock' AND constraint_name = 'fk_stock_cafeteria'
            ) THEN
                ALTER TABLE public.stock
                    ADD CONSTRAINT fk_stock_cafeteria
                        FOREIGN KEY (cafeteria_id) REFERENCES public.cafeterias (cafeteria_id);
            END IF;
        END IF;
    END $$;