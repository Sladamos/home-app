ALTER TABLE finance.recurring_expense ADD COLUMN day_of_month INTEGER;
ALTER TABLE finance.recurring_expense ADD COLUMN next_date DATE;

UPDATE finance.recurring_expense
SET day_of_month = EXTRACT(DAY FROM first_date),
    next_date = CAST(first_date + booked_months * INTERVAL '1' MONTH AS DATE);

ALTER TABLE finance.recurring_expense ALTER COLUMN day_of_month SET NOT NULL;
ALTER TABLE finance.recurring_expense ALTER COLUMN next_date SET NOT NULL;
ALTER TABLE finance.recurring_expense
    ADD CONSTRAINT ck_recurring_expense_day CHECK (day_of_month BETWEEN 1 AND 31);
ALTER TABLE finance.recurring_expense DROP CONSTRAINT ck_recurring_expense_booked;
ALTER TABLE finance.recurring_expense DROP COLUMN booked_months;
