CREATE FUNCTION public.organizer_sticky_notes(phone_id UUID, phone_key TEXT)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
BEGIN
    IF NOT coalesce(
        home_app.is_connected_phone(organizer_sticky_notes.phone_id, organizer_sticky_notes.phone_key), FALSE) THEN
        RETURN jsonb_build_object('status', 'disconnected');
    END IF;
    RETURN jsonb_build_object(
        'status', 'connected',
        'notes', coalesce(
            (SELECT jsonb_agg(
                        jsonb_build_object('id', n.id, 'text', n.note_text, 'colour', n.colour)
                        ORDER BY n.position, n.entry_number DESC)
                FROM sticky_note n
                WHERE n.trashed_on IS NULL),
            '[]'::jsonb));
END;
$$;

CREATE FUNCTION public.put_phone_sticky_note(
    phone_id UUID,
    phone_key TEXT,
    note_id UUID,
    note_text TEXT,
    note_colour TEXT,
    seen_text TEXT,
    written_on DATE)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    clean_text TEXT;
    new_id UUID := put_phone_sticky_note.note_id;
BEGIN
    IF NOT coalesce(
        home_app.is_connected_phone(put_phone_sticky_note.phone_id, put_phone_sticky_note.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    clean_text := regexp_replace(coalesce(put_phone_sticky_note.note_text, ''), '\r\n?', E'\n', 'g');
    clean_text := regexp_replace(clean_text, '^\s+|\s+$', '', 'g');
    IF put_phone_sticky_note.note_id IS NULL
        OR clean_text = ''
        OR length(clean_text) > 1000
        OR coalesce(put_phone_sticky_note.note_colour, '')
            NOT IN ('YELLOW', 'ORANGE', 'PINK', 'VIOLET', 'BLUE', 'GREEN')
        OR NOT is_sensible_day(put_phone_sticky_note.written_on) THEN
        RETURN 'wrong_note';
    END IF;
    IF put_phone_sticky_note.seen_text IS NULL THEN
        IF EXISTS (SELECT 1 FROM sticky_note n WHERE n.id = put_phone_sticky_note.note_id) THEN
            RETURN 'saved';
        END IF;
    ELSE
        UPDATE sticky_note n
        SET note_text = clean_text, colour = put_phone_sticky_note.note_colour
        WHERE n.id = put_phone_sticky_note.note_id
            AND n.trashed_on IS NULL
            AND n.note_text IN (put_phone_sticky_note.seen_text, clean_text);
        IF FOUND THEN
            RETURN 'saved';
        END IF;
        IF EXISTS (SELECT 1 FROM sticky_note n WHERE n.id = put_phone_sticky_note.note_id) THEN
            new_id := md5(put_phone_sticky_note.note_id::text || clean_text)::uuid;
        END IF;
    END IF;
    IF (SELECT count(*) FROM sticky_note n WHERE n.trashed_on IS NULL) >= 300 THEN
        RETURN 'too_many';
    END IF;
    INSERT INTO sticky_note (id, note_text, colour, position, added_on)
    VALUES (
        new_id,
        clean_text,
        put_phone_sticky_note.note_colour,
        coalesce((SELECT min(n.position) - 1 FROM sticky_note n), 0),
        put_phone_sticky_note.written_on)
    ON CONFLICT (id) DO NOTHING;
    RETURN 'saved';
END;
$$;

CREATE FUNCTION public.settle_phone_sticky_note(phone_id UUID, phone_key TEXT, note_id UUID, settled_on DATE)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
BEGIN
    IF NOT coalesce(
        home_app.is_connected_phone(settle_phone_sticky_note.phone_id, settle_phone_sticky_note.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    IF NOT is_sensible_day(settle_phone_sticky_note.settled_on) THEN
        RETURN 'wrong_note';
    END IF;
    UPDATE sticky_note n SET trashed_on = settle_phone_sticky_note.settled_on
    WHERE n.id = settle_phone_sticky_note.note_id AND n.trashed_on IS NULL;
    RETURN 'settled';
END;
$$;

CREATE FUNCTION public.restore_phone_sticky_note(phone_id UUID, phone_key TEXT, note_id UUID)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
BEGIN
    IF NOT coalesce(
        home_app.is_connected_phone(restore_phone_sticky_note.phone_id, restore_phone_sticky_note.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    UPDATE sticky_note n SET trashed_on = NULL WHERE n.id = restore_phone_sticky_note.note_id;
    RETURN 'restored';
END;
$$;

DO $$
DECLARE
    phone_function TEXT;
BEGIN
    FOREACH phone_function IN ARRAY ARRAY[
        'public.organizer_sticky_notes(UUID, TEXT)',
        'public.put_phone_sticky_note(UUID, TEXT, UUID, TEXT, TEXT, TEXT, DATE)',
        'public.settle_phone_sticky_note(UUID, TEXT, UUID, DATE)',
        'public.restore_phone_sticky_note(UUID, TEXT, UUID)']
    LOOP
        EXECUTE 'REVOKE ALL ON FUNCTION ' || phone_function || ' FROM PUBLIC';
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
            EXECUTE 'REVOKE ALL ON FUNCTION ' || phone_function || ' FROM authenticated';
        END IF;
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
            EXECUTE 'GRANT EXECUTE ON FUNCTION ' || phone_function || ' TO anon';
        END IF;
    END LOOP;
END;
$$;
