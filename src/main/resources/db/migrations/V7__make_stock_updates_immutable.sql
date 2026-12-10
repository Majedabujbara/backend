
-- Prevent modification of stock history records
CREATE OR REPLACE FUNCTION prevent_stock_update_modification()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION
        'Stock history records cannot be updated or deleted';
END;
$$ LANGUAGE plpgsql;

-- Block UPDATE and DELETE operations
CREATE TRIGGER trg_prevent_stock_update_modification
    BEFORE UPDATE OR DELETE
ON stock_updates
FOR EACH ROW
EXECUTE FUNCTION prevent_stock_update_modification();
