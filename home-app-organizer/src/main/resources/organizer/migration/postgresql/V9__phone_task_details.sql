CREATE FUNCTION organizer.clean_description(written TEXT)
RETURNS TEXT
LANGUAGE sql
IMMUTABLE
AS $$
    SELECT regexp_replace(regexp_replace(coalesce(written, ''), '\r\n?', E'\n', 'g'), '^\s+|\s+$', '', 'g');
$$;

CREATE FUNCTION public.write_phone_task(
    phone_id UUID, phone_key TEXT, task_id UUID, task_text TEXT, task_description TEXT, written_at TIMESTAMP)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    clean_text TEXT := clean_description(write_phone_task.task_description);
    answer TEXT;
BEGIN
    IF length(clean_text) > 3000 THEN
        RETURN 'wrong_task';
    END IF;
    answer := public.put_phone_task(
        write_phone_task.phone_id,
        write_phone_task.phone_key,
        write_phone_task.task_id,
        write_phone_task.task_text,
        write_phone_task.written_at);
    IF answer = 'added' THEN
        UPDATE phone_task p SET description = clean_text WHERE p.id = write_phone_task.task_id;
    END IF;
    RETURN answer;
END;
$$;

CREATE FUNCTION public.describe_phone_task(
    phone_id UUID, phone_key TEXT, task_id UUID, seen_description TEXT, new_description TEXT)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    clean_text TEXT := clean_description(describe_phone_task.new_description);
    kept_text TEXT;
BEGIN
    IF NOT coalesce(home_app.is_connected_phone(describe_phone_task.phone_id, describe_phone_task.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    IF length(clean_text) > 4000 THEN
        RETURN 'wrong_task';
    END IF;
    SELECT t.description INTO kept_text FROM task t
    WHERE t.id = describe_phone_task.task_id AND t.trashed_on IS NULL AND NOT t.finished
    FOR UPDATE;
    IF NOT FOUND THEN
        RETURN 'changed';
    END IF;
    IF kept_text = clean_text THEN
        RETURN 'saved';
    END IF;
    IF kept_text IS DISTINCT FROM describe_phone_task.seen_description THEN
        RETURN 'changed';
    END IF;
    UPDATE task t SET description = clean_text WHERE t.id = describe_phone_task.task_id;
    RETURN 'saved';
END;
$$;

CREATE FUNCTION public.reschedule_phone_task(
    phone_id UUID,
    phone_key TEXT,
    task_id UUID,
    seen_date DATE,
    seen_time TIME,
    new_date DATE,
    new_time TIME,
    whole_schedule BOOLEAN)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    moved_task task%ROWTYPE;
    answer TEXT := 'moved';
BEGIN
    IF NOT coalesce(
        home_app.is_connected_phone(reschedule_phone_task.phone_id, reschedule_phone_task.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    IF NOT is_sensible_day(reschedule_phone_task.new_date)
        OR extract(second FROM reschedule_phone_task.new_time) <> 0 THEN
        RETURN 'wrong_task';
    END IF;
    SELECT * INTO moved_task FROM task t
    WHERE t.id = reschedule_phone_task.task_id AND t.trashed_on IS NULL AND NOT t.finished
    FOR UPDATE;
    IF NOT FOUND THEN
        RETURN 'changed';
    END IF;
    IF moved_task.due_date IS DISTINCT FROM reschedule_phone_task.seen_date
        OR moved_task.due_time IS DISTINCT FROM reschedule_phone_task.seen_time THEN
        RETURN CASE
            WHEN moved_task.due_date = reschedule_phone_task.new_date
                AND moved_task.due_time IS NOT DISTINCT FROM reschedule_phone_task.new_time
            THEN 'moved' ELSE 'changed' END;
    END IF;
    IF moved_task.due_date IS DISTINCT FROM reschedule_phone_task.new_date THEN
        answer := public.move_phone_task(
            reschedule_phone_task.phone_id,
            reschedule_phone_task.phone_key,
            reschedule_phone_task.task_id,
            reschedule_phone_task.seen_date,
            reschedule_phone_task.new_date,
            reschedule_phone_task.whole_schedule);
    END IF;
    IF answer = 'moved' THEN
        UPDATE task t SET due_time = reschedule_phone_task.new_time WHERE t.id = moved_task.id;
    END IF;
    RETURN answer;
END;
$$;

CREATE FUNCTION public.undo_phone_reschedule(
    phone_id UUID,
    phone_key TEXT,
    task_id UUID,
    seen_date DATE,
    seen_time TIME,
    old_date DATE,
    old_time TIME,
    old_scheduled_on DATE,
    old_day_of_month INTEGER)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    moved_task task%ROWTYPE;
    answer TEXT := 'moved';
BEGIN
    IF NOT coalesce(
        home_app.is_connected_phone(undo_phone_reschedule.phone_id, undo_phone_reschedule.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    IF (undo_phone_reschedule.old_date IS NULL AND undo_phone_reschedule.old_time IS NOT NULL)
        OR extract(second FROM undo_phone_reschedule.old_time) <> 0 THEN
        RETURN 'wrong_task';
    END IF;
    SELECT * INTO moved_task FROM task t
    WHERE t.id = undo_phone_reschedule.task_id AND t.trashed_on IS NULL AND NOT t.finished
    FOR UPDATE;
    IF NOT FOUND THEN
        RETURN 'changed';
    END IF;
    IF moved_task.due_date IS DISTINCT FROM undo_phone_reschedule.seen_date
        OR moved_task.due_time IS DISTINCT FROM undo_phone_reschedule.seen_time THEN
        RETURN CASE
            WHEN moved_task.due_date IS NOT DISTINCT FROM undo_phone_reschedule.old_date
                AND moved_task.due_time IS NOT DISTINCT FROM undo_phone_reschedule.old_time
            THEN 'moved' ELSE 'changed' END;
    END IF;
    IF moved_task.due_date IS DISTINCT FROM undo_phone_reschedule.old_date THEN
        answer := public.undo_phone_move(
            undo_phone_reschedule.phone_id,
            undo_phone_reschedule.phone_key,
            undo_phone_reschedule.task_id,
            undo_phone_reschedule.seen_date,
            undo_phone_reschedule.old_date,
            undo_phone_reschedule.old_scheduled_on,
            undo_phone_reschedule.old_day_of_month);
    END IF;
    IF answer = 'moved' THEN
        UPDATE task t SET due_time = undo_phone_reschedule.old_time WHERE t.id = moved_task.id;
    END IF;
    RETURN answer;
END;
$$;

DO $$
DECLARE
    phone_function TEXT;
BEGIN
    REVOKE ALL ON FUNCTION organizer.clean_description(TEXT) FROM PUBLIC;
    FOREACH phone_function IN ARRAY ARRAY[
        'public.write_phone_task(UUID, TEXT, UUID, TEXT, TEXT, TIMESTAMP)',
        'public.describe_phone_task(UUID, TEXT, UUID, TEXT, TEXT)',
        'public.reschedule_phone_task(UUID, TEXT, UUID, DATE, TIME, DATE, TIME, BOOLEAN)',
        'public.undo_phone_reschedule(UUID, TEXT, UUID, DATE, TIME, DATE, TIME, DATE, INTEGER)']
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
