ALTER TABLE book ADD COLUMN copy_status VARCHAR(20) DEFAULT 'ON_SHELF' NOT NULL;
ALTER TABLE book ADD COLUMN copy_person VARCHAR(255);
ALTER TABLE book ADD COLUMN returned_on DATE;
ALTER TABLE book ADD COLUMN reading_status VARCHAR(20) DEFAULT 'NOT_READ' NOT NULL;
ALTER TABLE book ADD COLUMN trashed_at TIMESTAMP(6) WITH TIME ZONE;
ALTER TABLE book ADD COLUMN cover_id UUID;

UPDATE book SET borrowed_by = NULL WHERE TRIM(borrowed_by) = '';
UPDATE book SET description = NULL WHERE TRIM(description) = '';
UPDATE book SET publisher = NULL WHERE TRIM(publisher) = '';
UPDATE book SET isbn = NULL WHERE TRIM(isbn) = '';
UPDATE book SET rating = NULL WHERE rating = 0;

UPDATE book SET copy_status = 'WISHLIST' WHERE status = 'WANT_TO_READ';
UPDATE book SET copy_status = 'LENT_TO', copy_person = TRIM(borrowed_by) WHERE status = 'BORROWED' AND borrowed_by IS NOT NULL;
UPDATE book SET reading_status = 'READING' WHERE status = 'CURRENTLY_READING';
UPDATE book SET reading_status = 'FINISHED' WHERE status = 'FINISHED_READING';

ALTER TABLE book ADD CONSTRAINT ck_book_copy_status
    CHECK (copy_status IN ('ON_SHELF', 'LENT_TO', 'BORROWED_FROM', 'RETURNED_TO_OWNER', 'WISHLIST'));
ALTER TABLE book ADD CONSTRAINT ck_book_reading_status
    CHECK (reading_status IN ('NOT_READ', 'READING', 'FINISHED'));
