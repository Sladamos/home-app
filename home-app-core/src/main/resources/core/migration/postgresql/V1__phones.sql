CREATE SCHEMA IF NOT EXISTS home_app;

REVOKE ALL ON SCHEMA home_app FROM PUBLIC;

CREATE TABLE home_app.phone (
    id UUID NOT NULL,
    name VARCHAR(60) NOT NULL,
    key_hash VARCHAR(64) NOT NULL,
    last_seen_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_phone PRIMARY KEY (id)
);

CREATE TABLE home_app.phone_pairing (
    id UUID NOT NULL,
    secret_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    phone_id UUID,
    phone_name VARCHAR(60),
    phone_key_hash VARCHAR(64),
    number VARCHAR(4),
    CONSTRAINT pk_phone_pairing PRIMARY KEY (id)
);

CREATE FUNCTION home_app.hash_of(secret TEXT)
RETURNS TEXT
LANGUAGE sql
IMMUTABLE
AS $$
    SELECT encode(sha256(convert_to(secret, 'UTF8')), 'hex');
$$;

CREATE FUNCTION home_app.is_connected_phone(used_phone_id UUID, used_phone_key TEXT)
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
        AND p.last_seen_at > now() - interval '90 days';
    IF NOT FOUND THEN
        RETURN FALSE;
    END IF;
    IF last_use < now() - interval '1 minute' THEN
        UPDATE phone p SET last_seen_at = now() WHERE p.id = used_phone_id;
    END IF;
    RETURN TRUE;
END;
$$;

CREATE FUNCTION public.claim_phone_pairing(
    pairing_id UUID, pairing_secret TEXT, phone_id UUID, phone_name TEXT, phone_key_hash TEXT)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = home_app, pg_temp
AS $$
DECLARE
    found_pairing phone_pairing%ROWTYPE;
    short_name TEXT;
    new_number TEXT;
BEGIN
    short_name := left(btrim(regexp_replace(coalesce(claim_phone_pairing.phone_name, ''), '[[:cntrl:]]', '', 'g')), 60);
    IF claim_phone_pairing.phone_id IS NULL
        OR short_name = ''
        OR coalesce(claim_phone_pairing.phone_key_hash, '') !~ '^[0-9a-f]{64}$' THEN
        RETURN 'wrong_phone';
    END IF;
    SELECT * INTO found_pairing FROM phone_pairing p
    WHERE p.id = claim_phone_pairing.pairing_id
        AND p.secret_hash = hash_of(claim_phone_pairing.pairing_secret)
        AND p.expires_at > now()
    FOR UPDATE;
    IF NOT FOUND THEN
        RETURN 'pairing_ended';
    END IF;
    IF found_pairing.phone_id = claim_phone_pairing.phone_id
        AND found_pairing.phone_key_hash = claim_phone_pairing.phone_key_hash THEN
        RETURN found_pairing.number;
    END IF;
    IF found_pairing.phone_id IS NOT NULL
        OR EXISTS (SELECT 1 FROM phone p WHERE p.id = claim_phone_pairing.phone_id) THEN
        RETURN 'pairing_ended';
    END IF;
    new_number := (1000 + floor(random() * 9000))::INTEGER::TEXT;
    UPDATE phone_pairing p
    SET phone_id = claim_phone_pairing.phone_id,
        phone_name = short_name,
        phone_key_hash = claim_phone_pairing.phone_key_hash,
        number = new_number,
        expires_at = now() + interval '5 minutes'
    WHERE p.id = found_pairing.id;
    RETURN new_number;
END;
$$;

CREATE FUNCTION public.phone_status(phone_id UUID, phone_key TEXT)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = home_app, pg_temp
AS $$
BEGIN
    IF is_connected_phone(phone_status.phone_id, phone_status.phone_key) THEN
        RETURN 'connected';
    END IF;
    IF EXISTS (
        SELECT 1 FROM phone_pairing p
        WHERE p.phone_id = phone_status.phone_id
            AND p.phone_key_hash = hash_of(phone_status.phone_key)
            AND p.expires_at > now()
    ) THEN
        RETURN 'waiting';
    END IF;
    RETURN 'disconnected';
END;
$$;

CREATE FUNCTION public.disconnect_phone(phone_id UUID, phone_key TEXT)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = home_app, pg_temp
AS $$
BEGIN
    DELETE FROM phone p
    WHERE p.id = disconnect_phone.phone_id AND p.key_hash = hash_of(disconnect_phone.phone_key);
    DELETE FROM phone_pairing p
    WHERE p.phone_id = disconnect_phone.phone_id AND p.phone_key_hash = hash_of(disconnect_phone.phone_key);
    RETURN 'disconnected';
END;
$$;

REVOKE ALL ON FUNCTION home_app.hash_of(TEXT) FROM PUBLIC;
REVOKE ALL ON FUNCTION home_app.is_connected_phone(UUID, TEXT) FROM PUBLIC;
REVOKE ALL ON FUNCTION public.claim_phone_pairing(UUID, TEXT, UUID, TEXT, TEXT) FROM PUBLIC;
REVOKE ALL ON FUNCTION public.phone_status(UUID, TEXT) FROM PUBLIC;
REVOKE ALL ON FUNCTION public.disconnect_phone(UUID, TEXT) FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        REVOKE ALL ON FUNCTION public.claim_phone_pairing(UUID, TEXT, UUID, TEXT, TEXT) FROM authenticated;
        REVOKE ALL ON FUNCTION public.phone_status(UUID, TEXT) FROM authenticated;
        REVOKE ALL ON FUNCTION public.disconnect_phone(UUID, TEXT) FROM authenticated;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        GRANT EXECUTE ON FUNCTION public.claim_phone_pairing(UUID, TEXT, UUID, TEXT, TEXT) TO anon;
        GRANT EXECUTE ON FUNCTION public.phone_status(UUID, TEXT) TO anon;
        GRANT EXECUTE ON FUNCTION public.disconnect_phone(UUID, TEXT) TO anon;
    END IF;
END;
$$;
