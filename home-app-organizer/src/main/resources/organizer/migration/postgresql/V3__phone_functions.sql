CREATE FUNCTION organizer.interval_of(every_count INTEGER, every_unit TEXT)
RETURNS INTERVAL
LANGUAGE sql
IMMUTABLE
AS $$
    SELECT every_count * CASE every_unit
        WHEN 'DAY' THEN interval '1 day'
        WHEN 'WEEK' THEN interval '7 days'
        WHEN 'MONTH' THEN interval '1 month'
        WHEN 'YEAR' THEN interval '1 year'
    END;
$$;

CREATE FUNCTION organizer.next_scheduled_day(
    scheduled_day DATE, day_of_month INTEGER, every_count INTEGER, every_unit TEXT, after_day DATE)
RETURNS DATE
LANGUAGE plpgsql
IMMUTABLE
AS $$
DECLARE
    step INTERVAL := organizer.interval_of(every_count, every_unit);
    next_day DATE := scheduled_day;
    last_day_of_month DATE;
BEGIN
    LOOP
        next_day := (next_day + step)::date;
        IF every_unit IN ('MONTH', 'YEAR') THEN
            last_day_of_month := (date_trunc('month', next_day::timestamp) + interval '1 month' - interval '1 day')::date;
            next_day := least(date_trunc('month', next_day::timestamp)::date + day_of_month - 1, last_day_of_month);
        END IF;
        EXIT WHEN (next_day <= after_day) IS NOT TRUE;
    END LOOP;
    RETURN next_day;
END;
$$;

CREATE FUNCTION organizer.next_day_of(repeated organizer.task, done_on DATE)
RETURNS DATE
LANGUAGE sql
STABLE
AS $$
    SELECT CASE
        WHEN repeated.recurrence = 'NONE' THEN NULL
        WHEN repeated.recurrence = 'FIXED' AND repeated.scheduled_on IS NOT NULL THEN
            organizer.next_scheduled_day(
                repeated.scheduled_on,
                repeated.fixed_day,
                repeated.every_count,
                repeated.every_unit,
                coalesce(repeated.due_date, done_on))
        ELSE (done_on + organizer.interval_of(repeated.every_count, repeated.every_unit))::date
    END;
$$;

CREATE FUNCTION organizer.is_sensible_day(checked_day DATE)
RETURNS BOOLEAN
LANGUAGE sql
IMMUTABLE
AS $$
    SELECT coalesce(checked_day BETWEEN DATE '2000-01-01' AND DATE '2199-12-31', FALSE);
$$;

CREATE FUNCTION public.organizer_agenda(phone_id UUID, phone_key TEXT, phone_day DATE)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    today DATE := least(greatest(coalesce(organizer_agenda.phone_day, current_date), current_date - 1), current_date + 1);
BEGIN
    IF NOT coalesce(home_app.is_connected_phone(organizer_agenda.phone_id, organizer_agenda.phone_key), FALSE) THEN
        RETURN jsonb_build_object('status', 'disconnected');
    END IF;
    RETURN jsonb_build_object(
        'status', 'connected',
        'reminderHour', (SELECT to_char(s.reminder_hour, 'HH24:MI') FROM reminder_setting s WHERE s.id = 1),
        'tasks', coalesce(
            (SELECT jsonb_agg(
                        jsonb_build_object(
                            'id', t.id,
                            'title', t.title,
                            'description', t.description,
                            'date', t.due_date,
                            'time', to_char(t.due_time, 'HH24:MI'),
                            'recurrence', CASE WHEN t.recurrence = 'NONE' THEN NULL ELSE jsonb_build_object(
                                'kind', t.recurrence, 'count', t.every_count, 'unit', t.every_unit) END,
                            'scheduledOn', t.scheduled_on,
                            'scheduledDayOfMonth', t.fixed_day,
                            'reminder', CASE WHEN t.remind_before_count IS NULL THEN NULL ELSE jsonb_build_object(
                                'count', t.remind_before_count,
                                'unit', t.remind_before_unit,
                                'repeatEveryDays', t.remind_every_days) END,
                            'nextDate', next_day_of(t, today),
                            'lastDoneOn', (SELECT max(c.done_on) FROM task_completion c WHERE c.task_id = t.id))
                        ORDER BY t.due_date NULLS LAST, t.due_time NULLS LAST, t.entry_number)
                FROM task t
                WHERE NOT t.finished
                    AND t.trashed_on IS NULL
                    AND (t.due_date IS NULL
                        OR t.due_date <= today + 60
                        OR t.due_date - interval_of(t.remind_before_count, t.remind_before_unit) <= today + 7)),
            '[]'::jsonb),
        'doneToday', coalesce(
            (SELECT jsonb_agg(
                        jsonb_build_object(
                            'completionId', c.id,
                            'taskId', t.id,
                            'title', t.title,
                            'date', c.due_date,
                            'time', to_char(c.due_time, 'HH24:MI'))
                        ORDER BY c.recorded_at)
                FROM task_completion c
                JOIN task t ON t.id = c.task_id
                WHERE c.done_on = today AND t.trashed_on IS NULL),
            '[]'::jsonb),
        'waiting', coalesce(
            (SELECT jsonb_agg(jsonb_build_object('id', p.id, 'text', p.written_text) ORDER BY p.entry_number)
                FROM phone_task p),
            '[]'::jsonb));
END;
$$;

CREATE FUNCTION public.put_phone_task(
    phone_id UUID, phone_key TEXT, task_id UUID, task_text TEXT, written_at TIMESTAMP)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    clean_text TEXT;
BEGIN
    IF NOT coalesce(home_app.is_connected_phone(put_phone_task.phone_id, put_phone_task.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    clean_text := btrim(regexp_replace(coalesce(put_phone_task.task_text, ''), '[[:cntrl:]]+', ' ', 'g'));
    IF put_phone_task.task_id IS NULL
        OR NOT is_sensible_day(put_phone_task.written_at::date)
        OR clean_text = ''
        OR length(clean_text) > 300 THEN
        RETURN 'wrong_task';
    END IF;
    IF EXISTS (SELECT 1 FROM phone_task p WHERE p.id = put_phone_task.task_id)
        OR EXISTS (SELECT 1 FROM task t WHERE t.id = put_phone_task.task_id) THEN
        RETURN 'added';
    END IF;
    IF (SELECT count(*) FROM phone_task) >= 300 THEN
        RETURN 'too_many';
    END IF;
    INSERT INTO phone_task (id, written_text, written_at)
    VALUES (put_phone_task.task_id, clean_text, put_phone_task.written_at)
    ON CONFLICT (id) DO NOTHING;
    RETURN 'added';
END;
$$;

CREATE FUNCTION public.complete_phone_task(
    phone_id UUID,
    phone_key TEXT,
    completion_id UUID,
    task_id UUID,
    seen_date DATE,
    done_on DATE,
    next_choice TEXT,
    next_date DATE)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    done_task task%ROWTYPE;
    counted_day DATE;
    due_day DATE;
BEGIN
    IF NOT coalesce(home_app.is_connected_phone(complete_phone_task.phone_id, complete_phone_task.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    IF complete_phone_task.completion_id IS NULL
        OR NOT is_sensible_day(complete_phone_task.done_on)
        OR complete_phone_task.done_on > current_date + 1
        OR coalesce(complete_phone_task.next_choice, '') NOT IN ('SCHEDULE', 'CHOSEN', 'UNDATED')
        OR (complete_phone_task.next_choice = 'CHOSEN' AND NOT is_sensible_day(complete_phone_task.next_date)) THEN
        RETURN 'wrong_task';
    END IF;
    SELECT * INTO done_task FROM task t
    WHERE t.id = complete_phone_task.task_id AND t.trashed_on IS NULL
    FOR UPDATE;
    IF NOT FOUND THEN
        RETURN 'changed';
    END IF;
    IF EXISTS (SELECT 1 FROM task_completion c WHERE c.id = complete_phone_task.completion_id) THEN
        RETURN 'done';
    END IF;
    IF done_task.finished OR done_task.due_date IS DISTINCT FROM complete_phone_task.seen_date THEN
        RETURN 'changed';
    END IF;
    INSERT INTO task_completion (id, task_id, done_on, recorded_at, due_date, due_time, scheduled_on, fixed_day)
    VALUES (
        complete_phone_task.completion_id,
        done_task.id,
        complete_phone_task.done_on,
        clock_timestamp(),
        done_task.due_date,
        done_task.due_time,
        done_task.scheduled_on,
        done_task.fixed_day);
    IF done_task.recurrence = 'NONE' THEN
        UPDATE task t SET finished = TRUE WHERE t.id = done_task.id;
        RETURN 'done';
    END IF;
    IF complete_phone_task.next_choice = 'UNDATED' THEN
        UPDATE task t SET due_date = NULL, due_time = NULL, scheduled_on = NULL, fixed_day = NULL
        WHERE t.id = done_task.id;
        RETURN 'done';
    END IF;
    counted_day := next_day_of(done_task, complete_phone_task.done_on);
    due_day := CASE WHEN complete_phone_task.next_choice = 'CHOSEN' THEN complete_phone_task.next_date ELSE counted_day END;
    UPDATE task t
    SET due_date = due_day,
        scheduled_on = CASE WHEN t.recurrence = 'FIXED' THEN counted_day END,
        fixed_day = CASE WHEN t.recurrence = 'FIXED' THEN coalesce(t.fixed_day, extract(day FROM counted_day)::integer) END
    WHERE t.id = done_task.id;
    RETURN 'done';
END;
$$;

CREATE FUNCTION public.undo_phone_completion(phone_id UUID, phone_key TEXT, completion_id UUID)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    undone task_completion%ROWTYPE;
BEGIN
    IF NOT coalesce(
        home_app.is_connected_phone(undo_phone_completion.phone_id, undo_phone_completion.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    PERFORM 1 FROM task t
    WHERE t.id = (SELECT c.task_id FROM task_completion c WHERE c.id = undo_phone_completion.completion_id)
    FOR UPDATE;
    SELECT * INTO undone FROM task_completion c WHERE c.id = undo_phone_completion.completion_id;
    IF NOT FOUND THEN
        RETURN 'undone';
    END IF;
    IF EXISTS (
            SELECT 1 FROM task_completion c
            WHERE c.task_id = undone.task_id AND c.recorded_at > undone.recorded_at)
        OR EXISTS (SELECT 1 FROM task t WHERE t.id = undone.task_id AND t.trashed_on IS NOT NULL) THEN
        RETURN 'changed';
    END IF;
    UPDATE task t
    SET due_date = undone.due_date,
        due_time = undone.due_time,
        scheduled_on = undone.scheduled_on,
        fixed_day = undone.fixed_day,
        finished = FALSE
    WHERE t.id = undone.task_id;
    DELETE FROM task_completion c WHERE c.id = undone.id;
    RETURN 'undone';
END;
$$;

CREATE FUNCTION public.move_phone_task(
    phone_id UUID, phone_key TEXT, task_id UUID, seen_date DATE, new_date DATE, whole_schedule BOOLEAN)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    moved_task task%ROWTYPE;
    starts_schedule BOOLEAN;
BEGIN
    IF NOT coalesce(home_app.is_connected_phone(move_phone_task.phone_id, move_phone_task.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    IF NOT is_sensible_day(move_phone_task.new_date) THEN
        RETURN 'wrong_task';
    END IF;
    SELECT * INTO moved_task FROM task t
    WHERE t.id = move_phone_task.task_id AND t.trashed_on IS NULL AND NOT t.finished
    FOR UPDATE;
    IF NOT FOUND THEN
        RETURN 'changed';
    END IF;
    IF moved_task.due_date IS DISTINCT FROM move_phone_task.seen_date THEN
        RETURN CASE WHEN moved_task.due_date = move_phone_task.new_date THEN 'moved' ELSE 'changed' END;
    END IF;
    starts_schedule := moved_task.recurrence = 'FIXED'
        AND (coalesce(move_phone_task.whole_schedule, FALSE) OR moved_task.scheduled_on IS NULL);
    UPDATE task t
    SET due_date = move_phone_task.new_date,
        scheduled_on = CASE WHEN starts_schedule THEN move_phone_task.new_date ELSE t.scheduled_on END,
        fixed_day = CASE WHEN starts_schedule
            THEN extract(day FROM move_phone_task.new_date)::integer ELSE t.fixed_day END
    WHERE t.id = moved_task.id;
    RETURN 'moved';
END;
$$;

CREATE FUNCTION public.undo_phone_move(
    phone_id UUID,
    phone_key TEXT,
    task_id UUID,
    seen_date DATE,
    old_date DATE,
    old_scheduled_on DATE,
    old_day_of_month INTEGER)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    moved_task task%ROWTYPE;
    had_schedule BOOLEAN := undo_phone_move.old_scheduled_on IS NOT NULL;
BEGIN
    IF NOT coalesce(home_app.is_connected_phone(undo_phone_move.phone_id, undo_phone_move.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    IF (undo_phone_move.old_date IS NOT NULL AND NOT is_sensible_day(undo_phone_move.old_date))
        OR (had_schedule AND NOT is_sensible_day(undo_phone_move.old_scheduled_on))
        OR (had_schedule AND undo_phone_move.old_date IS NULL)
        OR (had_schedule AND NOT coalesce(undo_phone_move.old_day_of_month BETWEEN 1 AND 31, FALSE)) THEN
        RETURN 'wrong_task';
    END IF;
    SELECT * INTO moved_task FROM task t
    WHERE t.id = undo_phone_move.task_id AND t.trashed_on IS NULL AND NOT t.finished
    FOR UPDATE;
    IF NOT FOUND THEN
        RETURN 'changed';
    END IF;
    IF moved_task.due_date IS DISTINCT FROM undo_phone_move.seen_date THEN
        RETURN CASE
            WHEN moved_task.due_date IS NOT DISTINCT FROM undo_phone_move.old_date THEN 'moved' ELSE 'changed' END;
    END IF;
    IF had_schedule <> (moved_task.recurrence = 'FIXED' AND undo_phone_move.old_date IS NOT NULL) THEN
        RETURN 'changed';
    END IF;
    UPDATE task t
    SET due_date = undo_phone_move.old_date,
        due_time = CASE WHEN undo_phone_move.old_date IS NULL THEN NULL ELSE t.due_time END,
        scheduled_on = undo_phone_move.old_scheduled_on,
        fixed_day = CASE WHEN had_schedule THEN undo_phone_move.old_day_of_month END
    WHERE t.id = moved_task.id;
    RETURN 'moved';
END;
$$;

DO $$
DECLARE
    internal_function TEXT;
    phone_function TEXT;
BEGIN
    FOREACH internal_function IN ARRAY ARRAY[
        'organizer.interval_of(INTEGER, TEXT)',
        'organizer.next_scheduled_day(DATE, INTEGER, INTEGER, TEXT, DATE)',
        'organizer.next_day_of(organizer.task, DATE)',
        'organizer.is_sensible_day(DATE)']
    LOOP
        EXECUTE 'REVOKE ALL ON FUNCTION ' || internal_function || ' FROM PUBLIC';
    END LOOP;
    FOREACH phone_function IN ARRAY ARRAY[
        'public.organizer_agenda(UUID, TEXT, DATE)',
        'public.put_phone_task(UUID, TEXT, UUID, TEXT, TIMESTAMP)',
        'public.complete_phone_task(UUID, TEXT, UUID, UUID, DATE, DATE, TEXT, DATE)',
        'public.undo_phone_completion(UUID, TEXT, UUID)',
        'public.move_phone_task(UUID, TEXT, UUID, DATE, DATE, BOOLEAN)',
        'public.undo_phone_move(UUID, TEXT, UUID, DATE, DATE, DATE, INTEGER)']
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
