CREATE TABLE library_change (
    id INTEGER NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT pk_library_change PRIMARY KEY (id),
    CONSTRAINT ck_library_change_single CHECK (id = 1)
);

INSERT INTO library_change (id, version) VALUES (1, 0);

CREATE FUNCTION note_library_change()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE library_change SET version = version + 1 WHERE id = 1;
    RETURN NULL;
END;
$$;

DO $$
DECLARE
    shown_table TEXT;
BEGIN
    FOREACH shown_table IN ARRAY ARRAY['book', 'author', 'genre', 'series', 'book_author', 'book_genre', 'series_genre']
    LOOP
        EXECUTE format(
            'CREATE TRIGGER %I AFTER INSERT OR UPDATE OR DELETE OR TRUNCATE ON %I'
                || ' FOR EACH STATEMENT EXECUTE FUNCTION note_library_change()',
            shown_table || '_noted',
            shown_table);
    END LOOP;
END;
$$;
