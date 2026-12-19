# 0036. Sticky notes and task details from the phone

- Status: Accepted
- Date: 2026-12-19

## Context

Loose thoughts without a date do not fit the agenda. The owner wants sticky notes on the computer and on the phone, also without internet. The phone could move a task only to another day: its hour and description could be changed only on the computer.

Reminder settings were a separate item in the menu of the organizer, although HomeApp already has a settings page.

## Considered options

How a note written on the phone reaches the list:

1. It waits for a check on the computer, like a task (ADR-0033).
2. It is saved at once.

What happens when the same note was changed on both devices:

1. The later change wins.
2. The text seen on the phone is sent with the change, and a conflict keeps both notes.

How the phone changes the hour of a task:

1. Change the arguments of `move_phone_task`.
2. Add functions next to the existing ones.

## Decision

Option 2 in all cases.

- A sticky note has nothing to read from a sentence, so there is nothing to check.
- The phone keeps a queue of changes and the last known notes. It sends changes in order and never joins them. A refused note stops only its own later changes.
- `reschedule_phone_task` and `undo_phone_reschedule` compare the date and the hour the phone saw, `describe_phone_task` the description. When the computer changed them first, nothing is overwritten and the phone says so. A description that could not be saved stays in its window.
- A new task takes its hour from the sentence, where the phone writes the chosen one. The description travels next to the sentence (`write_phone_task`).
- The settings page shows boxes given by a module through `MODULE_SETTINGS`. Reminders are the first one.
- Completions recorded at the same moment are ordered by an entry number, so the newest one is always known.

## Consequences

### Positive
- No text is lost between the two devices.
- A phone with the previous version works with the new database, because its functions did not change.

### Negative / trade-offs
- A conflict leaves two similar notes to tidy up by hand.
- Changing the hour, the description and the notes on the phone needs organizer 1.3.0 on the computer. Moving to another day works with an older one.
- Tasks can be changed on the phone only with internet.
