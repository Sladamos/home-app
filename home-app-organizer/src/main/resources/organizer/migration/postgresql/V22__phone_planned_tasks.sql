CREATE FUNCTION organizer.planned_task_of(task_plan TEXT)
RETURNS organizer.task
LANGUAGE plpgsql
STABLE
SET search_path = organizer, pg_temp
AS $$
DECLARE
    plan JSONB;
    reminder JSONB;
    planned task%ROWTYPE;
BEGIN
    BEGIN
        plan := task_plan::jsonb;
        IF jsonb_typeof(plan) <> 'object' THEN
            RETURN NULL;
        END IF;
        reminder := CASE WHEN jsonb_typeof(plan -> 'reminder') = 'object' THEN plan -> 'reminder' END;
        planned.title := btrim(regexp_replace(coalesce(plan ->> 'title', ''), '[[:cntrl:]]+', ' ', 'g'));
        planned.description := clean_description(plan ->> 'description');
        planned.due_date := (plan ->> 'dueDate')::date;
        planned.due_time := (plan ->> 'dueTime')::time;
        planned.recurrence := coalesce(plan ->> 'recurrence', 'NONE');
        planned.every_count := (plan ->> 'everyCount')::integer;
        planned.every_unit := plan ->> 'everyUnit';
        planned.quiet_at_night := coalesce((plan ->> 'quietAtNight')::boolean, FALSE);
        planned.remind_before_count := (reminder ->> 'beforeCount')::integer;
        planned.remind_before_unit := reminder ->> 'beforeUnit';
        planned.remind_before_minutes := (reminder ->> 'beforeMinutes')::integer;
        planned.remind_every_minutes := (reminder ->> 'repeatEveryMinutes')::integer;
        planned.remind_every_days := CASE
            WHEN planned.remind_every_minutes IS NOT NULL THEN 1
            ELSE (reminder ->> 'repeatEveryDays')::integer END;
    EXCEPTION WHEN others THEN
        RETURN NULL;
    END;
    IF planned.title = ''
        OR length(planned.title) > 200
        OR length(planned.description) > 4000
        OR (planned.due_time IS NOT NULL AND planned.due_date IS NULL)
        OR (planned.due_date IS NOT NULL AND NOT is_sensible_day(planned.due_date)) THEN
        RETURN NULL;
    END IF;
    IF planned.recurrence = 'NONE' THEN
        IF planned.every_count IS NOT NULL OR planned.every_unit IS NOT NULL OR planned.quiet_at_night THEN
            RETURN NULL;
        END IF;
    ELSIF planned.recurrence NOT IN ('FIXED', 'AFTER_DONE')
        OR planned.every_count IS NULL OR planned.every_count < 1 OR planned.every_count > 999
        OR planned.every_unit IS NULL OR planned.every_unit NOT IN ('HOUR', 'DAY', 'WEEK', 'MONTH', 'YEAR')
        OR planned.due_date IS NULL
        OR (planned.every_unit = 'HOUR' AND planned.due_time IS NULL)
        OR (planned.quiet_at_night AND planned.every_unit <> 'HOUR') THEN
        RETURN NULL;
    END IF;
    IF reminder IS NOT NULL THEN
        IF planned.due_date IS NULL
            OR planned.remind_before_count IS NULL OR planned.remind_before_count < 0
            OR planned.remind_before_count > 999
            OR planned.remind_before_unit IS NULL OR planned.remind_before_unit NOT IN ('DAY', 'WEEK', 'MONTH', 'YEAR')
            OR (planned.remind_before_minutes IS NOT NULL AND (planned.remind_before_count <> 0
                OR planned.remind_before_minutes < 1 OR planned.remind_before_minutes > 999 * 60))
            OR (planned.remind_every_minutes IS NOT NULL AND (planned.remind_every_minutes < 5
                OR planned.remind_every_minutes > 999 * 60))
            OR (planned.remind_every_minutes IS NULL AND planned.remind_every_days IS NOT NULL
                AND (planned.remind_every_days < 1 OR planned.remind_every_days > 365))
            OR ((planned.remind_before_minutes IS NOT NULL OR planned.remind_every_minutes IS NOT NULL)
                AND planned.due_time IS NULL) THEN
            RETURN NULL;
        END IF;
    END IF;
    IF planned.recurrence = 'FIXED' AND planned.every_unit <> 'HOUR' THEN
        planned.scheduled_on := planned.due_date;
        planned.fixed_day := extract(day FROM planned.due_date)::integer;
    END IF;
    planned.finished := FALSE;
    RETURN planned;
END;
$$;

CREATE FUNCTION public.plan_phone_task(
    phone_id UUID,
    phone_key TEXT,
    task_id UUID,
    task_text TEXT,
    task_description TEXT,
    written_at TIMESTAMP,
    task_plan TEXT)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = organizer, pg_temp
AS $$
DECLARE
    planned task%ROWTYPE;
BEGIN
    IF NOT coalesce(home_app.is_connected_phone(plan_phone_task.phone_id, plan_phone_task.phone_key), FALSE) THEN
        RETURN 'disconnected';
    END IF;
    IF plan_phone_task.task_id IS NULL OR NOT is_sensible_day(plan_phone_task.written_at::date) THEN
        RETURN 'wrong_task';
    END IF;
    IF EXISTS (SELECT 1 FROM task t WHERE t.id = plan_phone_task.task_id)
        OR EXISTS (SELECT 1 FROM phone_task p WHERE p.id = plan_phone_task.task_id) THEN
        RETURN 'added';
    END IF;
    planned := planned_task_of(plan_phone_task.task_plan);
    IF planned.title IS NULL THEN
        RETURN public.write_phone_task(
            plan_phone_task.phone_id,
            plan_phone_task.phone_key,
            plan_phone_task.task_id,
            plan_phone_task.task_text,
            plan_phone_task.task_description,
            plan_phone_task.written_at);
    END IF;
    INSERT INTO task (
        id, title, description, due_date, due_time, recurrence, every_count, every_unit, scheduled_on, fixed_day,
        remind_before_count, remind_before_unit, remind_every_days, remind_before_minutes, remind_every_minutes,
        quiet_at_night, finished)
    VALUES (
        plan_phone_task.task_id, planned.title, planned.description, planned.due_date, planned.due_time,
        planned.recurrence, planned.every_count, planned.every_unit, planned.scheduled_on, planned.fixed_day,
        planned.remind_before_count, planned.remind_before_unit, planned.remind_every_days,
        planned.remind_before_minutes, planned.remind_every_minutes, planned.quiet_at_night, FALSE)
    ON CONFLICT (id) DO NOTHING;
    RETURN 'added';
END;
$$;

DO $$
DECLARE
    phone_function TEXT := 'public.plan_phone_task(UUID, TEXT, UUID, TEXT, TEXT, TIMESTAMP, TEXT)';
BEGIN
    REVOKE ALL ON FUNCTION organizer.planned_task_of(TEXT) FROM PUBLIC;
    EXECUTE 'REVOKE ALL ON FUNCTION ' || phone_function || ' FROM PUBLIC';
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        EXECUTE 'REVOKE ALL ON FUNCTION ' || phone_function || ' FROM authenticated';
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        EXECUTE 'GRANT EXECUTE ON FUNCTION ' || phone_function || ' TO anon';
    END IF;
END;
$$;
