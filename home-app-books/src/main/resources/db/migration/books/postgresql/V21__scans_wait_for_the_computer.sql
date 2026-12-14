DROP FUNCTION add_scanned_isbn(UUID, TEXT, TEXT);
DROP FUNCTION add_scanned_cover(UUID, TEXT, TEXT, TEXT);

ALTER TABLE scan_session DROP COLUMN secret_hash;
ALTER TABLE scan_session ADD COLUMN permanent BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX uq_scan_session_permanent ON scan_session (permanent) WHERE permanent;

INSERT INTO scan_session (id, expires_at, opened_at, permanent)
VALUES (gen_random_uuid(), '9999-12-31T00:00:00Z', '2000-01-01T00:00:00Z', TRUE);

CREATE OR REPLACE FUNCTION open_scan_session(phone_id UUID, phone_key TEXT)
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
    WHERE s.permanent OR (s.expires_at > now() AND s.watched_at > now() - interval '2 minutes')
    ORDER BY s.opened_at DESC
    LIMIT 1;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('status', 'closed');
    END IF;
    RETURN jsonb_build_object('status', 'open', 'session', found_session.id, 'coverFor', found_session.cover_for);
END;
$$;

CREATE OR REPLACE FUNCTION add_phone_cover(phone_id UUID, phone_key TEXT, session_id UUID, scanned_isbn TEXT, photo_base64 TEXT)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    cover_photo BYTEA;
    other_covers_count BIGINT;
    other_covers_bytes BIGINT;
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
    IF add_phone_cover.scanned_isbn IS NULL AND EXISTS (
        SELECT 1 FROM scan_session s WHERE s.id = add_phone_cover.session_id AND s.permanent
    ) THEN
        RETURN 'not_isbn';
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
    SELECT count(*), coalesce(sum(octet_length(c.photo)), 0) INTO other_covers_count, other_covers_bytes
    FROM scanned_cover c
    WHERE NOT (c.session_id = add_phone_cover.session_id AND c.isbn IS NOT DISTINCT FROM add_phone_cover.scanned_isbn);
    IF other_covers_count >= 300 OR other_covers_bytes + octet_length(cover_photo) > 60000000 THEN
        RETURN 'session_full';
    END IF;
    INSERT INTO scanned_cover (session_id, isbn, photo)
    VALUES (add_phone_cover.session_id, add_phone_cover.scanned_isbn, cover_photo)
    ON CONFLICT ON CONSTRAINT uq_scanned_cover DO UPDATE SET photo = excluded.photo, sent_at = now();
    RETURN 'added';
END;
$$;
