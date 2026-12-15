# 0031. Recurring operations wait for a check

- Status: Accepted
- Date: 2026-12-16
- Changes: [0027](0027-returned-goods-recurring-expenses-and-goals.md), where due months were booked at once

## Context

The salary comes every month, but rarely to the grosz and not always on the same day. Bills change too. A month booked by itself shows money that did not move, and the owner has to find and fix it later. Typing the salary from scratch every month is just as tiresome.

## Considered options

1. Book due months by themselves, as before, and add incomes the same way.
2. Let a due month wait in "To check" with its planned amount and date, to approve, correct or skip.
3. Only a "repeat" button on the last operation.

## Decision

Option 2, for recurring expenses and for the new recurring incomes.

- A recurring income has a title, an amount, the account it comes to, a source and the same monthly rhythm as a recurring expense.
- The month of the next date waits from that day on. Approving it books one operation with the given date and amount; skipping it books nothing. Either way the next month comes next. A month already approved or skipped is answered as done, so repeating the request changes nothing.
- The id of a booked operation still comes from the recurring operation and the month, so the previous release, which books due months by itself, does not book them twice after stepping back.
- Recurring incomes have their own table and their own list in the backup, so the previous release and older backups work as before.

## Consequences

- Nothing is booked behind the owner's back; "To check" shows what waits, also after a few months away.
- One click a month per recurring operation.
