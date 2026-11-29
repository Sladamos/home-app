CREATE TABLE base_entity (
    id UUID NOT NULL,
    creation_date TIMESTAMP(6),
    modification_date TIMESTAMP(6),
    PRIMARY KEY (id)
);

CREATE TABLE author (
    id UUID NOT NULL,
    name CHARACTER VARYING(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ukor6k6jmywerxbme223c988bmg UNIQUE (name)
);

CREATE TABLE genre (
    id UUID NOT NULL,
    name CHARACTER VARYING(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ukctffrbu4484ft8dlsa5vmqdka UNIQUE (name)
);

CREATE TABLE book (
    id UUID NOT NULL,
    borrowed_by CHARACTER VARYING(255),
    cover_image BINARY LARGE OBJECT,
    creation_date TIMESTAMP(6),
    description CHARACTER VARYING(300),
    favorite BOOLEAN NOT NULL,
    isbn CHARACTER VARYING(255),
    modification_date TIMESTAMP(6),
    pages INTEGER,
    publisher CHARACTER VARYING(255),
    rating INTEGER,
    read_date DATE,
    status ENUM('BORROWED', 'CURRENTLY_READING', 'FINISHED_READING', 'ON_SHELF', 'WANT_TO_READ'),
    title CHARACTER VARYING(255) NOT NULL,
    PRIMARY KEY (id),
    CHECK (rating <= 5 AND rating >= 0)
);

CREATE TABLE book_author (
    book_id UUID NOT NULL,
    author_id UUID NOT NULL,
    CONSTRAINT fkhwgu59n9o80xv75plf9ggj7xn FOREIGN KEY (book_id) REFERENCES book (id),
    CONSTRAINT fkbjqhp85wjv8vpr0beygh6jsgo FOREIGN KEY (author_id) REFERENCES author (id)
);

CREATE TABLE book_genre (
    book_id UUID NOT NULL,
    genre_id UUID NOT NULL,
    CONSTRAINT fk52evq6pdc5ypanf41bij5u218 FOREIGN KEY (book_id) REFERENCES book (id),
    CONSTRAINT fk8l6ops8exmjrlr89hmfow4mmo FOREIGN KEY (genre_id) REFERENCES genre (id)
);
