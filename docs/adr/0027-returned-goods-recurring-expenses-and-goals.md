# 0027. Returned goods, recurring expenses and goals

- Status: Accepted, changed by [0031](0031-recurring-operations-wait-for-a-check.md)
- Date: 2026-12-13

## Context

Money for returned goods lowers expenses, rent or a subscription repeats every month, and the owner writes down by hand how much is put aside for a goal.

## Considered options

1. Change the original expense when goods come back, or keep the return as its own operation.
2. Count recurring expenses only when they are shown, or save them as ordinary expenses.
3. Link a goal with an account, or keep its entries separately.

## Decision

- A return is an operation of the type `REFUND`, linked with its expense by `refunded_id`. It has its own date and account and repeats the returned items. It lowers the expenses of the month in which the money came back.
- Returns of an item never exceed what was paid for it. Removing an expense removes its returns. An expense that settles a debt cannot be returned.
- A recurring expense keeps its start date, the day of the month and the next date. The first one falls on the chosen day, not before the start date; in a shorter month it is the last day. A changed day counts from the next month not booked yet. Due months are saved as ordinary expenses at once, at start and every hour, with their own dates.
- The id of a booked expense comes from the recurring expense and the month, so nothing is booked twice. A removed booked expense does not come back.
- A goal keeps its own entries with an amount and a date. They do not change accounts or the summary.
- The backup keeps its format version; a backup without recurring expenses and goals loads as before.

## Consequences

- A month can have expenses below zero when only a return falls into it.
- Changing a recurring expense does not change the expenses booked earlier.
- An account or a kind used by a recurring expense cannot be removed. An account can be archived only when no recurring expense uses it, so nothing is booked on an archived account; a kind can be archived at any time.
- A recurring expense can start at most 12 months back.
