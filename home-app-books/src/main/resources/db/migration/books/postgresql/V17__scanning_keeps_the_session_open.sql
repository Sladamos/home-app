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
    UPDATE scan_session s
    SET expires_at = greatest(s.expires_at, now() + interval '1 hour')
    WHERE s.id = found_session.id;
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
