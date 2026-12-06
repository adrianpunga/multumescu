UPDATE multumescu.listing
SET category = CASE lower(btrim(category))
    WHEN 'mobilier' THEN 'Furniture'
    WHEN 'toy' THEN 'Toys & Games'
END,
    version = version + 1,
    updated_at = CURRENT_TIMESTAMP
WHERE lower(btrim(category)) IN ('mobilier', 'toy');
