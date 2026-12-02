UPDATE book
SET cover_color = CASE MOD(
        ASCII(SUBSTRING(CAST(id AS VARCHAR(36)), 35, 1)) * 7
            + ASCII(SUBSTRING(CAST(id AS VARCHAR(36)), 36, 1)),
        10)
    WHEN 0 THEN '#6d28d9'
    WHEN 1 THEN '#7e2a5a'
    WHEN 2 THEN '#8b1e2d'
    WHEN 3 THEN '#b4532a'
    WHEN 4 THEN '#b8891a'
    WHEN 5 THEN '#1f5f4a'
    WHEN 6 THEN '#1d5e78'
    WHEN 7 THEN '#253a7a'
    WHEN 8 THEN '#2f3240'
    ELSE '#8a7556'
END
WHERE cover_color = '#6d28d9';
