ALTER TABLE book ALTER COLUMN returned_on RENAME TO copy_since;

UPDATE book SET copy_since = CURRENT_DATE WHERE copy_status IN ('LENT_TO', 'BORROWED_FROM') AND copy_since IS NULL;

ALTER TABLE book ADD CONSTRAINT ck_book_copy_since CHECK (copy_status IN ('ON_SHELF', 'WISHLIST') OR copy_since IS NOT NULL);
