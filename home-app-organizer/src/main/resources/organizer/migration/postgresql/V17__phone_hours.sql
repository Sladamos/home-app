CREATE OR REPLACE FUNCTION organizer.interval_of(every_count INTEGER, every_unit TEXT)
RETURNS INTERVAL
LANGUAGE sql
IMMUTABLE
AS $$
    SELECT every_count * CASE every_unit
        WHEN 'HOUR' THEN interval '1 hour'
        WHEN 'DAY' THEN interval '1 day'
        WHEN 'WEEK' THEN interval '7 days'
        WHEN 'MONTH' THEN interval '1 month'
        WHEN 'YEAR' THEN interval '1 year'
    END;
$$;

CREATE FUNCTION organizer.next_moment_of(repeated organizer.task, done_on DATE)
RETURNS TIMESTAMP
LANGUAGE sql
STABLE
AS $$
    SELECT CASE
        WHEN repeated.recurrence = 'FIXED' AND repeated.due_date IS NOT NULL AND repeated.due_time IS NOT NULL THEN
            repeated.due_date + repeated.due_time
        ELSE done_on + localtimestamp::time
    END + organizer.interval_of(repeated.every_count, repeated.every_unit);
$$;

REVOKE ALL ON FUNCTION organizer.next_moment_of(organizer.task, DATE) FROM PUBLIC;

CREATE OR REPLACE FUNCTION organizer.next_day_of(repeated organizer.task, done_on DATE)
RETURNS DATE
LANGUAGE sql
STABLE
AS $$
    SELECT CASE
        WHEN repeated.recurrence = 'NONE' THEN NULL
        WHEN repeated.every_unit = 'HOUR' THEN organizer.next_moment_of(repeated, done_on)::date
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

CREATE OR REPLACE FUNCTION public.complete_phone_task(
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
    next_moment TIMESTAMP;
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
    IF done_task.every_unit = 'HOUR' THEN
        next_moment := next_moment_of(done_task, complete_phone_task.done_on);
        UPDATE task t
        SET due_date = CASE WHEN complete_phone_task.next_choice = 'CHOSEN'
                THEN complete_phone_task.next_date ELSE next_moment::date END,
            due_time = CASE WHEN complete_phone_task.next_choice = 'CHOSEN'
                THEN coalesce(t.due_time, next_moment::time) ELSE next_moment::time END,
            scheduled_on = NULL,
            fixed_day = NULL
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

CREATE OR REPLACE FUNCTION public.organizer_agenda(phone_id UUID, phone_key TEXT, phone_day DATE)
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
        'quietHours', (
            SELECT jsonb_build_object('from', to_char(s.quiet_from, 'HH24:MI'), 'to', to_char(s.quiet_to, 'HH24:MI'))
            FROM reminder_setting s
            WHERE s.id = 1 AND s.quiet),
        'tasks', coalesce(
            (SELECT jsonb_agg(
                        jsonb_build_object(
                            'id', t.id,
                            'title', t.title,
                            'description', t.description,
                            'date', t.due_date,
                            'time', to_char(t.due_time, 'HH24:MI'),
                            'recurrence', CASE WHEN t.recurrence = 'NONE' OR t.every_unit = 'HOUR' THEN NULL
                                ELSE jsonb_build_object('kind', t.recurrence, 'count', t.every_count, 'unit', t.every_unit) END,
                            'scheduledOn', t.scheduled_on,
                            'scheduledDayOfMonth', t.fixed_day,
                            'reminder', CASE WHEN t.remind_before_count IS NULL THEN NULL ELSE jsonb_build_object(
                                'count', t.remind_before_count,
                                'unit', t.remind_before_unit,
                                'repeatEveryDays', t.remind_every_days,
                                'beforeMinutes', t.remind_before_minutes,
                                'repeatEveryMinutes', t.remind_every_minutes) END,
                            'hourlyRecurrence', CASE WHEN t.every_unit = 'HOUR' THEN jsonb_build_object(
                                'kind', t.recurrence, 'count', t.every_count, 'unit', t.every_unit) END,
                            'nextDate', next_day_of(t, today),
                            'nextTime', CASE WHEN t.every_unit = 'HOUR'
                                THEN to_char(next_moment_of(t, today), 'HH24:MI') END,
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
                WHERE c.done_on = today AND c.forgotten_on IS NULL AND t.trashed_on IS NULL),
            '[]'::jsonb),
        'waiting', coalesce(
            (SELECT jsonb_agg(jsonb_build_object('id', p.id, 'text', p.written_text) ORDER BY p.entry_number)
                FROM phone_task p),
            '[]'::jsonb));
END;
$$;
