-- V8: Enforce price ceiling (<= 999.99 / NUMERIC(5,2)) and stock quantity bounds

-- 1. توحيد دقة عمود السعر في جدول items ليتطابق مع سقف 999.99 (3 أرقام صحيحة + خانتان عشريتان)
ALTER TABLE items
    ALTER COLUMN price TYPE NUMERIC(5, 2);

-- 2. إضافة قيد تحقق للسعر ليكون موجباً ولا يتجاوز 999.99
ALTER TABLE items
    DROP CONSTRAINT IF EXISTS chk_items_price_range;

ALTER TABLE items
    ADD CONSTRAINT chk_items_price_range
        CHECK (price > 0 AND price <= 999.99);

-- 3. إضافة قيد تحقق للكمية في جدول stock لتكون غير سالبة ولا تتجاوز الحد الأقصى المعتمد (10000)
ALTER TABLE stock
    DROP CONSTRAINT IF EXISTS chk_stock_quantity_range;

ALTER TABLE stock
    ADD CONSTRAINT chk_stock_quantity_range
        CHECK (quantity >= 0 AND quantity <= 10000);