# 0033. Organizer on the phone

- Status: Accepted
- Date: 2026-12-18

## Context

The owner wants to see tasks, finish and move them, write new ones down and be reminded on the phone, also when the computer is off and when the phone has no internet. The phone already talks to the Supabase database of the module with functions that only a connected phone may use (ADR-0028).

## Considered options

1. The phone reads the tables and repeats the rules of the planner.
2. Database functions return a ready agenda and change tasks; the phone only shows and asks.

For reminders:

1. A push service sends them.
2. The phone sets its own alarms from the last agenda it read.

## Decision

Option 2 in both cases.

- `organizer_agenda` returns what is overdue, due within 60 days, without a date, or about to remind, with the next date already calculated. The next date is calculated in SQL the same way as in `TaskSchedule`; a test against real PostgreSQL compares both.
- Every change names the date the phone saw. When the task has another date by then, the function changes nothing and answers `changed`. Completions carry an id made by the phone, so repeating a request is safe.
- A sentence written on the phone is not a task yet. It waits in `phone_task` and the owner checks it on the computer, like expenses in Finance.
- Sentences and answers given in notifications wait on the phone until it has internet and are sent by WorkManager.
- Reminders are off until the owner turns them on. The phone reads the agenda in the background at the chosen interval and sets alarms for two days ahead. Alarms are exact when the owner allows it.
- "Done" in a notification of a repeated task sets the calculated next date at once.
- The functions exist only in the PostgreSQL migration. With the local H2 database the phone part is not available.

## Consequences

### Positive
- The rules stay in one place per side and the phone app can be older than the module.
- Reminders work without internet and need no push service.

### Negative / trade-offs
- The next date is calculated in Java and in SQL; a change has to be made in both.
- A task changed on the computer reaches the phone's alarms only at the next background reading, 15 minutes to 6 hours later.
