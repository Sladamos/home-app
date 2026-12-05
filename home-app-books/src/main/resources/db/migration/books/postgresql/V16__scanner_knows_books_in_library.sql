CREATE FUNCTION scanner_isbn13(written_isbn TEXT)
RETURNS TEXT
LANGUAGE plpgsql
IMMUTABLE
SET search_path = public, pg_temp
AS $$
DECLARE
    isbn_digits TEXT;
    isbn13_body TEXT;
    weighted_sum INTEGER := 0;
    position INTEGER;
BEGIN
    isbn_digits := upper(regexp_replace(coalesce(written_isbn, ''), '[^0-9Xx]', '', 'g'));
    IF isbn_digits ~ '^[0-9]{13}$' THEN
        RETURN isbn_digits;
    END IF;
    IF isbn_digits !~ '^[0-9]{9}[0-9X]$' THEN
        RETURN NULL;
    END IF;
    isbn13_body := '978' || substr(isbn_digits, 1, 9);
    FOR position IN 1..12 LOOP
        weighted_sum := weighted_sum
            + substr(isbn13_body, position, 1)::INTEGER * CASE WHEN position % 2 = 1 THEN 1 ELSE 3 END;
    END LOOP;
    RETURN isbn13_body || ((10 - weighted_sum % 10) % 10)::TEXT;
END;
$$;

REVOKE ALL ON FUNCTION scanner_isbn13(TEXT) FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        REVOKE ALL ON FUNCTION scanner_isbn13(TEXT) FROM authenticated;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        REVOKE ALL ON FUNCTION scanner_isbn13(TEXT) FROM anon;
    END IF;
END;
$$;

CREATE OR REPLACE FUNCTION add_scanned_isbn(session_id UUID, session_secret TEXT, scanned_isbn TEXT)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    found_session scan_session%ROWTYPE;
    scanned_count INTEGER;
BEGIN
    SELECT * INTO found_session FROM scan_session s WHERE s.id = add_scanned_isbn.session_id;
    IF NOT FOUND
        OR found_session.expires_at <= now()
        OR found_session.secret_hash <> encode(sha256(convert_to(add_scanned_isbn.session_secret, 'UTF8')), 'hex') THEN
        RETURN 'session_ended';
    END IF;
    IF add_scanned_isbn.scanned_isbn IS NULL OR add_scanned_isbn.scanned_isbn !~ '^97[89][0-9]{10}$' THEN
        RETURN 'not_isbn';
    END IF;
    IF EXISTS (
        SELECT 1 FROM book b
        WHERE b.trashed_at IS NULL
            AND b.copy_status <> 'WISHLIST'
            AND scanner_isbn13(b.isbn) = add_scanned_isbn.scanned_isbn
    ) THEN
        RETURN 'in_library';
    END IF;
    SELECT count(*) INTO scanned_count FROM scanned_isbn i WHERE i.session_id = found_session.id;
    IF scanned_count >= 300 THEN
        RETURN 'session_full';
    END IF;
    INSERT INTO scanned_isbn (session_id, isbn)
    VALUES (found_session.id, add_scanned_isbn.scanned_isbn)
    ON CONFLICT DO NOTHING;
    IF NOT FOUND THEN
        RETURN 'already_scanned';
    END IF;
    RETURN 'added';
END;
$$;
