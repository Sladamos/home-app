ALTER TABLE home_app.phone ADD COLUMN connected_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now();

CREATE OR REPLACE FUNCTION home_app.is_connected_phone(used_phone_id UUID, used_phone_key TEXT)
RETURNS BOOLEAN
LANGUAGE plpgsql
SET search_path = home_app, pg_temp
AS $$
DECLARE
    last_use TIMESTAMP WITH TIME ZONE;
BEGIN
    SELECT p.last_seen_at INTO last_use
    FROM phone p
    WHERE p.id = used_phone_id
        AND p.key_hash = hash_of(used_phone_key)
        AND p.connected_at > now() - interval '30 days';
    IF NOT FOUND THEN
        RETURN FALSE;
    END IF;
    IF last_use < now() - interval '1 minute' THEN
        UPDATE phone p SET last_seen_at = now() WHERE p.id = used_phone_id;
    END IF;
    RETURN TRUE;
END;
$$;

REVOKE ALL ON FUNCTION home_app.is_connected_phone(UUID, TEXT) FROM PUBLIC;
