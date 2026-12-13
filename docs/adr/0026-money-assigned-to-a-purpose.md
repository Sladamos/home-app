# 0026. Money assigned to a purpose

- Status: Accepted
- Date: 2026-12-12

## Context

The summary shows what is left for Must, Want and Don't know. Income usually has no purpose, so the owner has to be able to move money from Don't know to Must or Want, on a chosen account or in cash.

## Considered options

1. Change the purpose of the income, or split it into parts.
2. Keep every move as its own entry: an account, a purpose, an amount and a date.

## Decision

We will choose option 2.

- `finance.assignment` keeps the entries. They are not operations, because no money moves and account totals stay the same.
- An assignment counts in every period that contains its date. Nothing is carried over to the next period.
- Only everyday accounts and cash have pools. A transfer to savings, a loan and a return change Don't know.
- Pools are counted in the web client and never stored. A pool may go below zero and nothing is evened out on its own.
- The backup keeps its format version; a backup without assignments loads as before.

## Consequences

- An income keeps the purpose it was saved with.
- An account with an assignment can only be archived, like an account with operations.
- Removing an income can leave an assignment without cover, which is shown as Don't know below zero.
