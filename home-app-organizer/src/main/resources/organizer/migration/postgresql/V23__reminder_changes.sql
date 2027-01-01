CREATE TABLE organizer.change (
    id INTEGER NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT pk_change PRIMARY KEY (id),
    CONSTRAINT ck_change_single CHECK (id = 1)
);

INSERT INTO organizer.change (id, version) VALUES (1, 0);

CREATE FUNCTION organizer.note_change()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = organizer, pg_temp
AS $$
BEGIN
    UPDATE organizer.change SET version = version + 1 WHERE id = 1;
    RETURN NULL;
END;
$$;

DO $$
DECLARE
    read_table TEXT;
BEGIN
    FOREACH read_table IN ARRAY ARRAY['task', 'shown_reminder', 'warranty', 'shown_warranty_reminder']
    LOOP
        EXECUTE format(
            'CREATE TRIGGER %I AFTER INSERT OR UPDATE OR DELETE OR TRUNCATE ON organizer.%I'
                || ' FOR EACH STATEMENT EXECUTE FUNCTION organizer.note_change()',
            read_table || '_noted',
            read_table);
    END LOOP;
END;
$$;
