CREATE FUNCTION public.finance_long_waiting(phone_id UUID, phone_key TEXT)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = finance, pg_temp
AS $$
DECLARE
    oldest_waiting_day DATE := current_date - 3;
BEGIN
    IF NOT home_app.is_connected_phone(finance_long_waiting.phone_id, finance_long_waiting.phone_key) THEN
        RETURN jsonb_build_object('phoneExpenses', 0, 'recurringMonths', 0);
    END IF;
    RETURN jsonb_build_object(
        'phoneExpenses', (SELECT count(*) FROM phone_expense e WHERE e.written_on <= oldest_waiting_day),
        'recurringMonths',
            (SELECT count(*) FROM recurring_expense r WHERE r.next_date <= oldest_waiting_day)
            + (SELECT count(*) FROM recurring_income r WHERE r.next_date <= oldest_waiting_day));
END;
$$;

REVOKE ALL ON FUNCTION public.finance_long_waiting(UUID, TEXT) FROM PUBLIC;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        REVOKE ALL ON FUNCTION public.finance_long_waiting(UUID, TEXT) FROM authenticated;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN
        GRANT EXECUTE ON FUNCTION public.finance_long_waiting(UUID, TEXT) TO anon;
    END IF;
END;
$$;
