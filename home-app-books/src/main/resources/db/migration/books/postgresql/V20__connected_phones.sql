ALTER TABLE scan_session ALTER COLUMN secret_hash SET DEFAULT '';
ALTER TABLE scan_session ADD COLUMN cover_for VARCHAR(120);
ALTER TABLE scan_session ADD COLUMN opened_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now();
ALTER TABLE scan_session ADD COLUMN watched_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now();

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
        OR found_session.secret_hash IS DISTINCT FROM encode(sha256(convert_to(add_scanned_isbn.session_secret, 'UTF8')), 'hex') THEN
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

CREATE OR REPLACE FUNCTION add_scanned_cover(session_id UUID, session_secret TEXT, scanned_isbn TEXT, photo_base64 TEXT)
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
        OR found_session.secret_hash IS DISTINCT FROM encode(sha256(convert_to(add_scanned_cover.session_secret, 'UTF8')), 'hex') THEN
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

CREATE FUNCTION open_scan_session(phone_id UUID, phone_key TEXT)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    found_session scan_session%ROWTYPE;
BEGIN
    IF NOT home_app.is_connected_phone(open_scan_session.phone_id, open_scan_session.phone_key) THEN
        RETURN jsonb_build_object('status', 'disconnected');
    END IF;
    SELECT * INTO found_session FROM scan_session s
    WHERE s.expires_at > now() AND s.watched_at > now() - interval '2 minutes'
    ORDER BY s.opened_at DESC
    LIMIT 1;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('status', 'closed');
    END IF;
    RETURN jsonb_build_object('status', 'open', 'session', found_session.id, 'coverFor', found_session.cover_for);
END;
$$;

CREATE FUNCTION add_phone_isbn(phone_id UUID, phone_key TEXT, session_id UUID, scanned_isbn TEXT)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    scanned_count INTEGER;
BEGIN
    IF NOT home_app.is_connected_phone(add_phone_isbn.phone_id, add_phone_isbn.phone_key) THEN
        RETURN 'disconnected';
    END IF;
    UPDATE scan_session s
    SET expires_at = greatest(s.expires_at, now() + interval '1 hour')
    WHERE s.id = add_phone_isbn.session_id AND s.expires_at > now();
    IF NOT FOUND THEN
        RETURN 'session_ended';
    END IF;
    IF add_phone_isbn.scanned_isbn IS NULL OR add_phone_isbn.scanned_isbn !~ '^97[89][0-9]{10}$' THEN
        RETURN 'not_isbn';
    END IF;
    IF EXISTS (
        SELECT 1 FROM book b
        WHERE b.trashed_at IS NULL
            AND b.copy_status <> 'WISHLIST'
            AND scanner_isbn13(b.isbn) = add_phone_isbn.scanned_isbn
    ) THEN
        RETURN 'in_library';
    END IF;
    SELECT count(*) INTO scanned_count FROM scanned_isbn i WHERE i.session_id = add_phone_isbn.session_id;
    IF scanned_count >= 300 THEN
        RETURN 'session_full';
    END IF;
    INSERT INTO scanned_isbn (session_id, isbn)
    VALUES (add_phone_isbn.session_id, add_phone_isbn.scanned_isbn)
    ON CONFLICT DO NOTHING;
    IF NOT FOUND THEN
        RETURN 'already_scanned';
    END IF;
    RETURN 'added';
END;
$$;

CREATE FUNCTION add_phone_cover(phone_id UUID, phone_key TEXT, session_id UUID, scanned_isbn TEXT, photo_base64 TEXT)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    cover_photo BYTEA;
    cover_count INTEGER;
BEGIN
    IF NOT home_app.is_connected_phone(add_phone_cover.phone_id, add_phone_cover.phone_key) THEN
        RETURN 'disconnected';
    END IF;
    UPDATE scan_session s
    SET expires_at = greatest(s.expires_at, now() + interval '1 hour')
    WHERE s.id = add_phone_cover.session_id AND s.expires_at > now();
    IF NOT FOUND THEN
        RETURN 'session_ended';
    END IF;
    IF add_phone_cover.scanned_isbn IS NOT NULL AND add_phone_cover.scanned_isbn !~ '^97[89][0-9]{10}$' THEN
        RETURN 'not_isbn';
    END IF;
    IF add_phone_cover.photo_base64 IS NULL THEN
        RETURN 'not_photo';
    END IF;
    IF length(add_phone_cover.photo_base64) > 2800000 THEN
        RETURN 'too_big';
    END IF;
    BEGIN
        cover_photo := decode(add_phone_cover.photo_base64, 'base64');
    EXCEPTION WHEN OTHERS THEN
        RETURN 'not_photo';
    END;
    IF octet_length(cover_photo) < 3 OR substring(cover_photo FROM 1 FOR 3) <> '\xffd8ff'::BYTEA THEN
        RETURN 'not_photo';
    END IF;
    SELECT count(*) INTO cover_count FROM scanned_cover c WHERE c.session_id = add_phone_cover.session_id;
    IF cover_count >= 300 AND NOT EXISTS (
        SELECT 1 FROM scanned_cover c
        WHERE c.session_id = add_phone_cover.session_id AND c.isbn IS NOT DISTINCT FROM add_phone_cover.scanned_isbn
    ) THEN
        RETURN 'session_full';
    END IF;
    INSERT INTO scanned_cover (session_id, isbn, photo)
    VALUES (add_phone_cover.session_id, add_phone_cover.scanned_isbn, cover_photo)
    ON CONFLICT ON CONSTRAINT uq_scanned_cover DO UPDATE SET photo = excluded.photo, sent_at = now();
    RETURN 'added';
END;
$$;

REVOKE ALL ON FUNCTION open_scan_session(UUID, TEXT) FROM PUBLIC;
REVOKE ALL ON FUNCTION add_phone_isbn(UUID, TEXT, UUID, TEXT) FROM PUBLIC;
REVOKE ALL ON FUNCTION add_phone_cover(UUID, TEXT, UUID, TEXT, TEXT) FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        REVOKE ALL ON FUNCTION open_scan_session(UUID, TEXT) FROM authenticated;
        REVOKE ALL ON FUNCTION add_phone_isbn(UUID, TEXT, UUID, TEXT) FROM authenticated;
        REVOKE ALL ON FUNCTION add_phone_cover(UUID, TEXT, UUID, TEXT, TEXT) FROM authenticated;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        GRANT EXECUTE ON FUNCTION open_scan_session(UUID, TEXT) TO anon;
        GRANT EXECUTE ON FUNCTION add_phone_isbn(UUID, TEXT, UUID, TEXT) TO anon;
        GRANT EXECUTE ON FUNCTION add_phone_cover(UUID, TEXT, UUID, TEXT, TEXT) TO anon;
    END IF;
END;
$$;
