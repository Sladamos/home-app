# 0025. Debts as operations with their settlements

- Status: Accepted
- Date: 2026-12-12

## Context

Finance has to keep money lent to people and borrowed from them (the follow-up of ADR-0024). A loan moves money on an account like any other operation, can be given back in parts, and can also end as an expense: the lender gives up the money, or the borrower pays by buying something.

## Decision drivers

- Account totals have to contain loans and returns, without counting the same money twice.
- A loan is not an expense or an income. It becomes an expense only when the owner says so.
- The sum of the settlements can never exceed the debt.

## Considered options

1. A separate table of debts with a table of settlements, next to the operations.
2. Loans and settlements as operations, where a settlement points to its loan with `debt_id`.

## Decision

We will choose option 2.

- There are four new types: `LENT`, `BORROWED`, `RETURNED` and `PAID_BACK`. A loan has a person and an optional due date.
- An expense with `debt_id` also settles a debt. For borrowed money it is a normal expense with its own account and date. For lent money it is a conversion: it keeps the date and the account of the loan.
- A conversion moves no money, because the loan already took it from the account. In account totals the loan is therefore reduced by its converted part.
- `Debt` holds the rules: the direction, the dates and the sum. They are checked when a settlement or a loan is saved and when a backup is loaded.
- Changing the date or the account of a loan moves its conversions too. Removing a loan removes its settlements, after a question in the web client.
- What is left of a debt and whether it is settled are counted, not stored.
- The backup keeps its format version; a backup from before the debts loads as before.

## Consequences

### Positive
- Accounts, periods, search and the backup work on one list of operations.
- A debt cannot disagree with its settlements.

### Negative / trade-offs
- The operation table has three columns that most operations leave empty.
- Every sum over an account has to remember that a converted loan is reduced.

### Follow-ups
- Money set aside, limits and recurring bills.
