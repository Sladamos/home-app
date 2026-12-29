CREATE OR REPLACE FUNCTION organizer.next_moment_of(repeated organizer.task, done_on DATE)
RETURNS TIMESTAMP
LANGUAGE sql
STABLE
AS $$
    WITH counted AS (
        SELECT CASE
            WHEN repeated.recurrence = 'FIXED' AND repeated.due_date IS NOT NULL AND repeated.due_time IS NOT NULL THEN
                repeated.due_date + repeated.due_time
            ELSE done_on + localtimestamp::time
        END + organizer.interval_of(repeated.every_count, repeated.every_unit) AS moment
    ),
    night AS (
        SELECT s.quiet_from, s.quiet_to
        FROM organizer.reminder_setting s
        WHERE s.id = 1 AND s.quiet AND repeated.quiet_at_night
    )
    SELECT CASE
        WHEN n.quiet_from IS NULL THEN c.moment
        WHEN n.quiet_from > n.quiet_to AND c.moment::time >= n.quiet_from THEN c.moment::date + 1 + n.quiet_to
        WHEN n.quiet_from > n.quiet_to AND c.moment::time < n.quiet_to THEN c.moment::date + n.quiet_to
        WHEN n.quiet_from < n.quiet_to AND c.moment::time >= n.quiet_from AND c.moment::time < n.quiet_to
            THEN c.moment::date + n.quiet_to
        ELSE c.moment
    END
    FROM counted c
    LEFT JOIN night n ON TRUE;
$$;

REVOKE ALL ON FUNCTION organizer.next_moment_of(organizer.task, DATE) FROM PUBLIC;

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
                            'quietAtNight', t.quiet_at_night,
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
