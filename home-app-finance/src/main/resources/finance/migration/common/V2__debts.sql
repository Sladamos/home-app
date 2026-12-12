ALTER TABLE finance.operation ADD COLUMN person VARCHAR(60);
ALTER TABLE finance.operation ADD COLUMN due_date DATE;
ALTER TABLE finance.operation ADD COLUMN debt_id UUID;
ALTER TABLE finance.operation
    ADD CONSTRAINT fk_operation_debt FOREIGN KEY (debt_id) REFERENCES finance.operation (id);

CREATE INDEX ix_operation_debt ON finance.operation (debt_id);
