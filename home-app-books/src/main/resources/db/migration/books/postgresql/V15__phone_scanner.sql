CREATE TABLE scan_session (
    id UUID NOT NULL,
    secret_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_scan_session PRIMARY KEY (id)
);

CREATE TABLE scanned_isbn (
    session_id UUID NOT NULL,
    isbn VARCHAR(13) NOT NULL,
    scanned_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT pk_scanned_isbn PRIMARY KEY (session_id, isbn),
    CONSTRAINT fk_scanned_isbn_session FOREIGN KEY (session_id) REFERENCES scan_session (id) ON DELETE CASCADE
);

CREATE FUNCTION add_scanned_isbn(session_id UUID, session_secret TEXT, scanned_isbn TEXT)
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

REVOKE ALL ON FUNCTION add_scanned_isbn(UUID, TEXT, TEXT) FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        REVOKE ALL ON FUNCTION add_scanned_isbn(UUID, TEXT, TEXT) FROM authenticated;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        GRANT EXECUTE ON FUNCTION add_scanned_isbn(UUID, TEXT, TEXT) TO anon;
    END IF;
END;
$$;
