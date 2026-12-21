DO $$
DECLARE
    unprotected RECORD;
BEGIN
    FOR unprotected IN
        SELECT schemaname, tablename FROM pg_tables
        WHERE (schemaname = 'flat' OR (schemaname = current_schema() AND tablename = 'flyway_flat_history'))
            AND tableowner = current_user
            AND NOT rowsecurity
    LOOP
        EXECUTE format('ALTER TABLE %I.%I ENABLE ROW LEVEL SECURITY', unprotected.schemaname, unprotected.tablename);
    END LOOP;
END;
$$;

DO $$
DECLARE
    shared RECORD;
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'flat_guest' AND rolcanlogin) THEN
        RETURN;
    END IF;
    GRANT USAGE ON SCHEMA flat TO flat_guest;
    FOR shared IN SELECT tablename FROM pg_tables WHERE schemaname = 'flat' LOOP
        EXECUTE format('DROP POLICY IF EXISTS invited_person ON flat.%I', shared.tablename);
        EXECUTE format(
            'CREATE POLICY invited_person ON flat.%I FOR ALL TO flat_guest USING (TRUE) WITH CHECK (TRUE)',
            shared.tablename);
        EXECUTE format('GRANT SELECT, INSERT, UPDATE, DELETE ON flat.%I TO flat_guest', shared.tablename);
    END LOOP;
    REVOKE INSERT, UPDATE, DELETE ON flat.database_version FROM flat_guest;
END;
$$;
