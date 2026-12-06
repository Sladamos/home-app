CREATE TABLE reading_challenge (
    challenge_year INTEGER NOT NULL,
    book_goal INTEGER NOT NULL,
    page_goal INTEGER,
    CONSTRAINT pk_reading_challenge PRIMARY KEY (challenge_year)
);

CREATE TABLE book_award (
    period VARCHAR(7) NOT NULL,
    book_id UUID NOT NULL,
    title VARCHAR(255) NOT NULL,
    authors VARCHAR(1000) NOT NULL,
    cover_color VARCHAR(7) NOT NULL,
    choice VARCHAR(12) NOT NULL,
    CONSTRAINT pk_book_award PRIMARY KEY (period)
);

CREATE TABLE reading_time_setting (
    id INTEGER NOT NULL,
    pace VARCHAR(12) NOT NULL,
    CONSTRAINT pk_reading_time_setting PRIMARY KEY (id)
);

INSERT INTO reading_time_setting (id, pace) VALUES (1, 'AVERAGE');

ALTER TABLE genre ADD COLUMN reading_factor DECIMAL(2, 1);
