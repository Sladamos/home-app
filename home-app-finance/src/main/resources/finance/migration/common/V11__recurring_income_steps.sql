CREATE TABLE finance.recurring_income_step (
    recurring_income_id UUID NOT NULL,
    place INTEGER NOT NULL,
    step_type VARCHAR(10) NOT NULL,
    amount BIGINT NOT NULL,
    account_id UUID,
    purpose VARCHAR(10),
    CONSTRAINT pk_recurring_income_step PRIMARY KEY (recurring_income_id, place),
    CONSTRAINT fk_recurring_income_step_income FOREIGN KEY (recurring_income_id)
        REFERENCES finance.recurring_income (id) ON DELETE CASCADE,
    CONSTRAINT fk_recurring_income_step_account FOREIGN KEY (account_id) REFERENCES finance.account (id),
    CONSTRAINT ck_recurring_income_step_amount CHECK (amount > 0)
);

CREATE INDEX ix_recurring_income_step_account ON finance.recurring_income_step (account_id);
