DO $$
DECLARE
    unprotected_table TEXT;
BEGIN
    FOR unprotected_table IN
        SELECT tablename FROM pg_tables WHERE schemaname = current_schema() AND tableowner = current_user AND NOT rowsecurity
    LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', unprotected_table);
    END LOOP;
END;
$$;
