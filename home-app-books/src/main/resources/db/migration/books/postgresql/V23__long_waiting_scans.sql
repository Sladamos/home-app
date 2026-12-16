CREATE FUNCTION books_long_waiting(phone_id UUID, phone_key TEXT)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    waiting_since TIMESTAMP WITH TIME ZONE := now() - interval '3 days';
BEGIN
    IF NOT home_app.is_connected_phone(books_long_waiting.phone_id, books_long_waiting.phone_key) THEN
        RETURN jsonb_build_object('books', 0);
    END IF;
    RETURN jsonb_build_object('books', (
        SELECT count(*) FROM (
            SELECT i.isbn FROM scanned_isbn i JOIN scan_session s ON s.id = i.session_id
            WHERE s.permanent AND i.scanned_at <= waiting_since
            UNION
            SELECT c.isbn FROM scanned_cover c JOIN scan_session s ON s.id = c.session_id
            WHERE s.permanent AND c.sent_at <= waiting_since
        ) AS long_waiting));
END;
$$;

REVOKE ALL ON FUNCTION books_long_waiting(UUID, TEXT) FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        REVOKE ALL ON FUNCTION books_long_waiting(UUID, TEXT) FROM authenticated;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        GRANT EXECUTE ON FUNCTION books_long_waiting(UUID, TEXT) TO anon;
    END IF;
END;
$$;
