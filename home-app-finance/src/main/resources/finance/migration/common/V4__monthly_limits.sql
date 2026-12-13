CREATE TABLE finance.limit_setting (
    id INTEGER NOT NULL,
    want_amount BIGINT,
    CONSTRAINT pk_limit_setting PRIMARY KEY (id),
    CONSTRAINT ck_limit_setting_want CHECK (want_amount > 0)
);

CREATE TABLE finance.kind_limit (
    setting_id INTEGER NOT NULL,
    kind_id UUID NOT NULL,
    amount BIGINT NOT NULL,
    CONSTRAINT pk_kind_limit PRIMARY KEY (setting_id, kind_id),
    CONSTRAINT fk_kind_limit_setting FOREIGN KEY (setting_id) REFERENCES finance.limit_setting (id),
    CONSTRAINT fk_kind_limit_kind FOREIGN KEY (kind_id) REFERENCES finance.expense_kind (id),
    CONSTRAINT ck_kind_limit_amount CHECK (amount > 0)
);

INSERT INTO finance.limit_setting (id) VALUES (1);
