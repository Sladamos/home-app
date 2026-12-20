# 0039. Reminders by the clock with quiet hours

- Status: Accepted
- Date: 2026-12-20

## Context

Reminders came days before a task and were repeated every few days. The owner wants to be reminded, for example, three hours before a visit and then every hour until it is done. Such reminders must not wake anybody at night, and they have to work on the computer and on the phone.

The phone reads the database directly, and the previous release of the module must keep working after the update and after going back.

## Considered options

How minutes are kept:

1. New units next to days, weeks and months in the existing columns.
2. Separate columns with minutes, and values in the old columns that the previous release understands.

What quiet hours silence:

1. Every reminder.
2. Only the ones repeated every few minutes or hours.

## Decision

Option 2 in both.

- A reminder starts either a number of days, weeks or months before the day, or a number of minutes before the hour of the task. It is repeated every few days or every few minutes, at most every 5 minutes.
- The previous release reads a reminder by minutes as one on the day, repeated daily. The same applies to a phone with an older app.
- The first reminder always comes. Repeats that fall in quiet hours are skipped, and the morning does not catch up with them.
- Quiet hours are one setting for the computer and the phone. They start as 22:00–8:00.
- The phone sets alarms ahead for three days, at most 75 for one task, because Android allows 500 for the whole app. Every reading of the tasks sets them anew.
- A new reminder of the same task replaces the previous one on the phone, so they do not pile up.

## Consequences

### Positive
- An older module or phone still reminds about the task, only less often.
- Frequent reminders of one task do not take the place of other tasks.

### Negative / trade-offs
- A phone without a connection for a long time stops repeating a reminder set every 5 minutes after about six hours.
- A task without an hour cannot have a reminder by minutes.
