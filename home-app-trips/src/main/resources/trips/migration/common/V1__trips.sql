CREATE SCHEMA IF NOT EXISTS trips;

CREATE TABLE trips.database_version (
    version INTEGER NOT NULL
);

INSERT INTO trips.database_version (version) VALUES (1);

CREATE TABLE trips.person (
    id VARCHAR(63) NOT NULL,
    name VARCHAR(40) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_person PRIMARY KEY (id)
);

CREATE TABLE trips.trip (
    id UUID NOT NULL,
    place VARCHAR(120) NOT NULL,
    starts_on DATE,
    ends_on DATE,
    note VARCHAR(2000) NOT NULL DEFAULT '',
    version INTEGER NOT NULL,
    changed_by VARCHAR(63) NOT NULL,
    changed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    trashed_on DATE,
    CONSTRAINT pk_trip PRIMARY KEY (id),
    CONSTRAINT ck_trip_dates CHECK (ends_on IS NULL OR (starts_on IS NOT NULL AND ends_on >= starts_on))
);

CREATE TABLE trips.place (
    id UUID NOT NULL,
    trip_id UUID NOT NULL,
    name VARCHAR(120) NOT NULL,
    planned_on DATE,
    planned_at TIME,
    note VARCHAR(2000) NOT NULL DEFAULT '',
    link VARCHAR(1000) NOT NULL DEFAULT '',
    sort_key DOUBLE PRECISION NOT NULL,
    version INTEGER NOT NULL,
    changed_by VARCHAR(63) NOT NULL,
    changed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    trashed_on DATE,
    CONSTRAINT pk_place PRIMARY KEY (id),
    CONSTRAINT fk_place_trip FOREIGN KEY (trip_id) REFERENCES trips.trip (id) ON DELETE CASCADE
);

CREATE INDEX ix_place_trip ON trips.place (trip_id);

CREATE TABLE trips.wish (
    place_id UUID NOT NULL,
    person_id VARCHAR(63) NOT NULL,
    wants BOOLEAN NOT NULL,
    been BOOLEAN NOT NULL,
    CONSTRAINT pk_wish PRIMARY KEY (place_id, person_id),
    CONSTRAINT fk_wish_place FOREIGN KEY (place_id) REFERENCES trips.place (id) ON DELETE CASCADE
);

CREATE TABLE trips.stay (
    id UUID NOT NULL,
    trip_id UUID NOT NULL,
    name VARCHAR(120) NOT NULL,
    starts_on DATE,
    ends_on DATE,
    check_in TIME,
    price BIGINT,
    booked BOOLEAN NOT NULL DEFAULT FALSE,
    address VARCHAR(300) NOT NULL DEFAULT '',
    link VARCHAR(1000) NOT NULL DEFAULT '',
    note VARCHAR(2000) NOT NULL DEFAULT '',
    version INTEGER NOT NULL,
    changed_by VARCHAR(63) NOT NULL,
    changed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    trashed_on DATE,
    CONSTRAINT pk_stay PRIMARY KEY (id),
    CONSTRAINT fk_stay_trip FOREIGN KEY (trip_id) REFERENCES trips.trip (id) ON DELETE CASCADE
);

CREATE INDEX ix_stay_trip ON trips.stay (trip_id);

CREATE TABLE trips.cost (
    id UUID NOT NULL,
    trip_id UUID NOT NULL,
    name VARCHAR(120) NOT NULL,
    amount BIGINT NOT NULL,
    currency CHAR(3) NOT NULL,
    rate NUMERIC(14, 6) NOT NULL,
    rate_on DATE,
    paid_by VARCHAR(63),
    version INTEGER NOT NULL,
    changed_by VARCHAR(63) NOT NULL,
    changed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    trashed_on DATE,
    CONSTRAINT pk_cost PRIMARY KEY (id),
    CONSTRAINT fk_cost_trip FOREIGN KEY (trip_id) REFERENCES trips.trip (id) ON DELETE CASCADE,
    CONSTRAINT ck_cost_amount CHECK (amount > 0 AND rate > 0)
);

CREATE INDEX ix_cost_trip ON trips.cost (trip_id);
