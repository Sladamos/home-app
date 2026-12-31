DO $$
DECLARE
    unprotected RECORD;
BEGIN
    FOR unprotected IN
        SELECT schemaname, tablename FROM pg_tables
        WHERE (schemaname = 'trips' OR (schemaname = current_schema() AND tablename = 'flyway_trips_history'))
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
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'trips_shared') THEN
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = current_user AND (rolcreaterole OR rolsuper)) THEN
            RETURN;
        END IF;
        CREATE ROLE trips_shared NOLOGIN;
    END IF;
    GRANT USAGE ON SCHEMA trips TO trips_shared;
    GRANT SELECT ON trips.database_version, trips.person TO trips_shared;
    GRANT SELECT, INSERT, UPDATE ON trips.trip, trips.place, trips.stay, trips.cost, trips.wish TO trips_shared;
    REVOKE DELETE, TRUNCATE ON ALL TABLES IN SCHEMA trips FROM trips_shared;
    FOR shared IN SELECT tablename FROM pg_tables WHERE schemaname = 'trips' LOOP
        EXECUTE format('DROP POLICY IF EXISTS shared_read ON trips.%I', shared.tablename);
        EXECUTE format('DROP POLICY IF EXISTS shared_write ON trips.%I', shared.tablename);
        EXECUTE format('DROP POLICY IF EXISTS shared_change ON trips.%I', shared.tablename);
        EXECUTE format('CREATE POLICY shared_read ON trips.%I FOR SELECT TO trips_shared USING (TRUE)', shared.tablename);
    END LOOP;
    FOR shared IN SELECT unnest(ARRAY['trip', 'place', 'stay', 'cost']) AS tablename LOOP
        EXECUTE format(
            'CREATE POLICY shared_write ON trips.%I FOR INSERT TO trips_shared WITH CHECK (changed_by = current_user)',
            shared.tablename);
        EXECUTE format(
            'CREATE POLICY shared_change ON trips.%I FOR UPDATE TO trips_shared USING (TRUE) WITH CHECK (changed_by = current_user)',
            shared.tablename);
    END LOOP;
    CREATE POLICY shared_write ON trips.wish FOR INSERT TO trips_shared WITH CHECK (person_id = current_user);
    CREATE POLICY shared_change ON trips.wish FOR UPDATE TO trips_shared
        USING (person_id = current_user) WITH CHECK (person_id = current_user);
END;
$$;
