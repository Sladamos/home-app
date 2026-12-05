CREATE TABLE scanned_cover (
    session_id UUID NOT NULL,
    isbn VARCHAR(13),
    photo BYTEA NOT NULL,
    sent_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT uq_scanned_cover UNIQUE NULLS NOT DISTINCT (session_id, isbn),
    CONSTRAINT fk_scanned_cover_session FOREIGN KEY (session_id) REFERENCES scan_session (id) ON DELETE CASCADE
);

CREATE FUNCTION add_scanned_cover(session_id UUID, session_secret TEXT, scanned_isbn TEXT, photo_base64 TEXT)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    found_session scan_session%ROWTYPE;
    cover_photo BYTEA;
    cover_count INTEGER;
BEGIN
    SELECT * INTO found_session FROM scan_session s WHERE s.id = add_scanned_cover.session_id;
    IF NOT FOUND
        OR found_session.expires_at <= now()
        OR found_session.secret_hash <> encode(sha256(convert_to(add_scanned_cover.session_secret, 'UTF8')), 'hex') THEN
        RETURN 'session_ended';
    END IF;
    UPDATE scan_session s
    SET expires_at = greatest(s.expires_at, now() + interval '1 hour')
    WHERE s.id = found_session.id;
    IF add_scanned_cover.scanned_isbn IS NOT NULL AND add_scanned_cover.scanned_isbn !~ '^97[89][0-9]{10}$' THEN
        RETURN 'not_isbn';
    END IF;
    IF add_scanned_cover.photo_base64 IS NULL THEN
        RETURN 'not_photo';
    END IF;
    IF length(add_scanned_cover.photo_base64) > 2800000 THEN
        RETURN 'too_big';
    END IF;
    BEGIN
        cover_photo := decode(add_scanned_cover.photo_base64, 'base64');
    EXCEPTION WHEN OTHERS THEN
        RETURN 'not_photo';
    END;
    IF octet_length(cover_photo) < 3 OR substring(cover_photo FROM 1 FOR 3) <> '\xffd8ff'::BYTEA THEN
        RETURN 'not_photo';
    END IF;
    SELECT count(*) INTO cover_count FROM scanned_cover c WHERE c.session_id = found_session.id;
    IF cover_count >= 300 AND NOT EXISTS (
        SELECT 1 FROM scanned_cover c
        WHERE c.session_id = found_session.id AND c.isbn IS NOT DISTINCT FROM add_scanned_cover.scanned_isbn
    ) THEN
        RETURN 'session_full';
    END IF;
    INSERT INTO scanned_cover (session_id, isbn, photo)
    VALUES (found_session.id, add_scanned_cover.scanned_isbn, cover_photo)
    ON CONFLICT ON CONSTRAINT uq_scanned_cover DO UPDATE SET photo = excluded.photo, sent_at = now();
    RETURN 'added';
END;
$$;

REVOKE ALL ON FUNCTION add_scanned_cover(UUID, TEXT, TEXT, TEXT) FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        REVOKE ALL ON FUNCTION add_scanned_cover(UUID, TEXT, TEXT, TEXT) FROM authenticated;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        GRANT EXECUTE ON FUNCTION add_scanned_cover(UUID, TEXT, TEXT, TEXT) TO anon;
    END IF;
END;
$$;
