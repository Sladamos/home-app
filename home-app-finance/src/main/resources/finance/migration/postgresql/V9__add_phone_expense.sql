CREATE FUNCTION public.add_phone_expense(
    phone_id UUID, phone_key TEXT, expense_id UUID, expense_text TEXT, written_on DATE)
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = finance, pg_temp
AS $$
DECLARE
    clean_text TEXT;
BEGIN
    IF NOT home_app.is_connected_phone(add_phone_expense.phone_id, add_phone_expense.phone_key) THEN
        RETURN 'disconnected';
    END IF;
    clean_text := btrim(regexp_replace(coalesce(add_phone_expense.expense_text, ''), '[[:cntrl:]]+', ' ', 'g'));
    IF add_phone_expense.expense_id IS NULL
        OR add_phone_expense.written_on IS NULL
        OR clean_text = ''
        OR length(clean_text) > 300 THEN
        RETURN 'wrong_expense';
    END IF;
    IF EXISTS (SELECT 1 FROM phone_expense e WHERE e.id = add_phone_expense.expense_id)
        OR EXISTS (SELECT 1 FROM operation o WHERE o.id = add_phone_expense.expense_id) THEN
        RETURN 'added';
    END IF;
    IF (SELECT count(*) FROM phone_expense) >= 300 THEN
        RETURN 'too_many';
    END IF;
    INSERT INTO phone_expense (id, written_text, written_on)
    VALUES (add_phone_expense.expense_id, clean_text, add_phone_expense.written_on)
    ON CONFLICT (id) DO NOTHING;
    RETURN 'added';
END;
$$;

REVOKE ALL ON FUNCTION public.add_phone_expense(UUID, TEXT, UUID, TEXT, DATE) FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        REVOKE ALL ON FUNCTION public.add_phone_expense(UUID, TEXT, UUID, TEXT, DATE) FROM authenticated;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        GRANT EXECUTE ON FUNCTION public.add_phone_expense(UUID, TEXT, UUID, TEXT, DATE) TO anon;
    END IF;
END;
$$;
