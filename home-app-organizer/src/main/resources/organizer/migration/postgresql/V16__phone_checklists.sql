CREATE FUNCTION public.organizer_checklists(phone_id UUID, phone_key TEXT)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
BEGIN
    IF NOT coalesce(
        home_app.is_connected_phone(organizer_checklists.phone_id, organizer_checklists.phone_key), FALSE) THEN
        RETURN jsonb_build_object('status', 'disconnected');
    END IF;
    RETURN jsonb_build_object(
        'status', 'connected',
        'lists', coalesce(
            (SELECT jsonb_agg(
                        jsonb_build_object(
                            'id', c.id,
                            'name', c.name,
                            'kind', c.kind,
                            'items', coalesce(
                                (SELECT jsonb_agg(
                                            jsonb_build_object('id', i.id, 'text', i.item_text, 'checked', i.checked)
                                            ORDER BY i.position, i.entry_number)
                                    FROM checklist_item i
                                    WHERE i.checklist_id = c.id),
                                '[]'::jsonb))
                        ORDER BY c.entry_number DESC)
                FROM checklist c
                WHERE c.archived_on IS NULL AND c.trashed_on IS NULL),
            '[]'::jsonb));
END;
$$;

CREATE FUNCTION organizer.trimmed_item_text(change JSONB)
RETURNS TEXT
LANGUAGE sql
IMMUTABLE
AS $$
    SELECT regexp_replace(regexp_replace(change ->> 'text', '\s+', ' ', 'g'), '^ | $', '', 'g');
$$;

CREATE FUNCTION organizer.is_item_change(item_id TEXT, change JSONB)
RETURNS BOOLEAN
LANGUAGE sql
IMMUTABLE
AS $$
    SELECT coalesce(
        item_id ~* '^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$'
            AND jsonb_typeof(change) = 'object'
            AND (NOT change ? 'checked' OR jsonb_typeof(change -> 'checked') = 'boolean')
            AND (NOT change ? 'text'
                OR (jsonb_typeof(change -> 'text') = 'string'
                    AND length(organizer.trimmed_item_text(change)) BETWEEN 1 AND 200)),
        FALSE);
$$;

CREATE FUNCTION public.change_phone_checklist(phone_id UUID, phone_key TEXT, list_id UUID, items JSONB)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    changed RECORD;
BEGIN
    IF NOT coalesce(
        home_app.is_connected_phone(change_phone_checklist.phone_id, change_phone_checklist.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    IF coalesce(jsonb_typeof(change_phone_checklist.items), '') <> 'object' THEN
        RETURN 'wrong_item';
    END IF;
    IF EXISTS (
        SELECT 1 FROM jsonb_each(change_phone_checklist.items) e WHERE NOT is_item_change(e.key, e.value)) THEN
        RETURN 'wrong_item';
    END IF;
    PERFORM 1 FROM checklist c
    WHERE c.id = change_phone_checklist.list_id AND c.archived_on IS NULL AND c.trashed_on IS NULL
    FOR UPDATE;
    IF NOT FOUND THEN
        RETURN 'missing';
    END IF;
    IF EXISTS (
            SELECT 1 FROM jsonb_each(change_phone_checklist.items) e
            WHERE e.value ? 'text' AND NOT EXISTS (SELECT 1 FROM checklist_item i WHERE i.id = e.key::uuid))
        AND (SELECT count(*) FROM checklist_item i WHERE i.checklist_id = change_phone_checklist.list_id)
            + (SELECT count(*) FROM jsonb_each(change_phone_checklist.items) e
                WHERE e.value ? 'text'
                    AND NOT EXISTS (SELECT 1 FROM checklist_item i WHERE i.id = e.key::uuid)) > 200 THEN
        RETURN 'too_many';
    END IF;
    FOR changed IN SELECT e.key::uuid AS id, e.value AS change FROM jsonb_each(change_phone_checklist.items) e
    LOOP
        UPDATE checklist_item i
        SET item_text = coalesce(trimmed_item_text(changed.change), i.item_text),
            checked = coalesce((changed.change ->> 'checked')::boolean, i.checked)
        WHERE i.id = changed.id AND i.checklist_id = change_phone_checklist.list_id;
        IF NOT FOUND AND changed.change ? 'text' THEN
            INSERT INTO checklist_item (id, checklist_id, item_text, position, checked)
            VALUES (
                changed.id,
                change_phone_checklist.list_id,
                trimmed_item_text(changed.change),
                coalesce(
                    (SELECT max(i.position) + 1 FROM checklist_item i
                        WHERE i.checklist_id = change_phone_checklist.list_id),
                    0),
                coalesce((changed.change ->> 'checked')::boolean, FALSE))
            ON CONFLICT (id) DO NOTHING;
        END IF;
    END LOOP;
    RETURN 'saved';
END;
$$;

CREATE FUNCTION public.archive_phone_checklist(
    phone_id UUID,
    phone_key TEXT,
    list_id UUID,
    archived BOOLEAN,
    changed_on DATE)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
BEGIN
    IF NOT coalesce(
        home_app.is_connected_phone(archive_phone_checklist.phone_id, archive_phone_checklist.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    IF archive_phone_checklist.archived IS NULL OR NOT is_sensible_day(archive_phone_checklist.changed_on) THEN
        RETURN 'wrong_list';
    END IF;
    UPDATE checklist c
    SET archived_on = CASE
        WHEN archive_phone_checklist.archived THEN coalesce(c.archived_on, archive_phone_checklist.changed_on) END
    WHERE c.id = archive_phone_checklist.list_id AND c.trashed_on IS NULL;
    IF NOT FOUND THEN
        RETURN 'missing';
    END IF;
    RETURN 'saved';
END;
$$;

DO $$
DECLARE
    phone_function TEXT;
BEGIN
    FOREACH phone_function IN ARRAY ARRAY[
        'public.organizer_checklists(UUID, TEXT)',
        'public.change_phone_checklist(UUID, TEXT, UUID, JSONB)',
        'public.archive_phone_checklist(UUID, TEXT, UUID, BOOLEAN, DATE)']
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
