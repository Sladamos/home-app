CREATE SCHEMA IF NOT EXISTS home_app;

REVOKE ALL ON SCHEMA home_app FROM PUBLIC;

CREATE TABLE home_app.guest (
    id UUID NOT NULL,
    name VARCHAR(40) NOT NULL,
    login VARCHAR(63) NOT NULL,
    blocked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_guest PRIMARY KEY (id),
    CONSTRAINT uq_guest_login UNIQUE (login)
);

CREATE TABLE home_app.guest_module (
    guest_id UUID NOT NULL,
    module_id VARCHAR(40) NOT NULL,
    CONSTRAINT pk_guest_module PRIMARY KEY (guest_id, module_id),
    CONSTRAINT fk_guest_module_guest FOREIGN KEY (guest_id) REFERENCES home_app.guest (id) ON DELETE CASCADE
);

CREATE TABLE home_app.guest_host (
    id INTEGER NOT NULL,
    name VARCHAR(40) NOT NULL,
    CONSTRAINT pk_guest_host PRIMARY KEY (id),
    CONSTRAINT ck_guest_host_single CHECK (id = 1)
);
