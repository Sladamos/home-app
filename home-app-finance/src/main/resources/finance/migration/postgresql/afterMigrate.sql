DO $$
DECLARE
    unprotected RECORD;
BEGIN
    FOR unprotected IN
        SELECT schemaname, tablename FROM pg_tables
        WHERE (schemaname = 'finance' OR (schemaname = current_schema() AND tablename = 'flyway_finance_history'))
            AND tableowner = current_user
            AND NOT rowsecurity
    LOOP
        EXECUTE format('ALTER TABLE %I.%I ENABLE ROW LEVEL SECURITY', unprotected.schemaname, unprotected.tablename);
    END LOOP;
END;
$$;
