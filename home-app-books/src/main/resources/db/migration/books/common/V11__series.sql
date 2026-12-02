CREATE TABLE series (
    id UUID NOT NULL,
    name VARCHAR(120) NOT NULL,
    name_key VARCHAR(120) NOT NULL,
    CONSTRAINT pk_series PRIMARY KEY (id),
    CONSTRAINT uk_series_name_key UNIQUE (name_key)
);

CREATE TABLE series_genre (
    series_id UUID NOT NULL,
    genre_id UUID NOT NULL,
    CONSTRAINT pk_series_genre PRIMARY KEY (series_id, genre_id),
    CONSTRAINT fk_series_genre_series FOREIGN KEY (series_id) REFERENCES series (id),
    CONSTRAINT fk_series_genre_genre FOREIGN KEY (genre_id) REFERENCES genre (id)
);

ALTER TABLE book ADD COLUMN series_id UUID;
ALTER TABLE book ADD COLUMN series_slot VARCHAR(24);
ALTER TABLE book ADD COLUMN series_part INTEGER;
ALTER TABLE book ADD COLUMN volume_number INTEGER;
ALTER TABLE book ADD COLUMN volume_count INTEGER;
ALTER TABLE book ADD CONSTRAINT fk_book_series FOREIGN KEY (series_id) REFERENCES series (id);
