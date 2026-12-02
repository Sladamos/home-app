ALTER TABLE book ADD COLUMN authorship VARCHAR(16) DEFAULT 'NAMED' NOT NULL;
UPDATE book
SET cover_color = CASE cover_color
    WHEN '#7e2a5a' THEN '#b51f72'
    WHEN '#8b1e2d' THEN '#b3262d'
    WHEN '#b4532a' THEN '#dd6f1f'
    WHEN '#1f5f4a' THEN '#1c4d2e'
    WHEN '#1d5e78' THEN '#1f9894'
    WHEN '#253a7a' THEN '#1d2f6b'
    WHEN '#2f3240' THEN '#1f1f23'
    WHEN '#8a7556' THEN '#7a5134'
    ELSE cover_color
END;
ALTER TABLE book ADD COLUMN publication_year INTEGER;
ALTER TABLE book ADD COLUMN publication_date DATE;
ALTER TABLE book ADD COLUMN binding VARCHAR(16);
ALTER TABLE book ADD COLUMN language_code VARCHAR(8);
ALTER TABLE book ADD COLUMN film_cover BOOLEAN DEFAULT FALSE NOT NULL;
