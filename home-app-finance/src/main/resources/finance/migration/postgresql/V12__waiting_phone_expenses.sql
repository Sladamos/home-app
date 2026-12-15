CREATE FUNCTION public.waiting_phone_expenses(phone_id UUID, phone_key TEXT)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = finance, pg_temp
AS $$
BEGIN
    IF NOT home_app.is_connected_phone(waiting_phone_expenses.phone_id, waiting_phone_expenses.phone_key) THEN
        RETURN '[]'::jsonb;
    END IF;
    RETURN coalesce(
        (SELECT jsonb_agg(
                    jsonb_build_object('id', e.id, 'text', e.written_text, 'writtenOn', e.written_on)
                    ORDER BY e.entry_number)
            FROM phone_expense e),
        '[]'::jsonb);
END;
$$;

REVOKE ALL ON FUNCTION public.waiting_phone_expenses(UUID, TEXT) FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        REVOKE ALL ON FUNCTION public.waiting_phone_expenses(UUID, TEXT) FROM authenticated;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        GRANT EXECUTE ON FUNCTION public.waiting_phone_expenses(UUID, TEXT) TO anon;
    END IF;
END;
$$;
