CREATE TABLE organizer.note_page (
    id UUID NOT NULL,
    parent_id UUID,
    tree_position BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    pinned BOOLEAN NOT NULL,
    trashed_on DATE,
    CONSTRAINT pk_note_page PRIMARY KEY (id),
    CONSTRAINT fk_note_page_parent FOREIGN KEY (parent_id) REFERENCES organizer.note_page (id) ON DELETE CASCADE
);

CREATE INDEX ix_note_page_parent ON organizer.note_page (parent_id);

CREATE TABLE organizer.note_page_content (
    page_id UUID NOT NULL,
    document VARCHAR(1000000) NOT NULL,
    plain_text VARCHAR(1000000) NOT NULL,
    revision BIGINT NOT NULL,
    CONSTRAINT pk_note_page_content PRIMARY KEY (page_id),
    CONSTRAINT fk_note_page_content_page FOREIGN KEY (page_id) REFERENCES organizer.note_page (id) ON DELETE CASCADE
);

CREATE TABLE organizer.note_picture (
    id UUID NOT NULL,
    added_on DATE NOT NULL,
    CONSTRAINT pk_note_picture PRIMARY KEY (id)
);
