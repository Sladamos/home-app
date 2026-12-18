# 0032. Organizer module: tasks and reminders

- Status: Accepted
- Date: 2026-12-18

## Context

Organizer is the third module. Its first part is a planner: things to do with a date, without one, or repeated. Some repeat on fixed days (a bill on the 16th), others count from when they were last done (changing bed linen). A module runs inside HomeApp, which lives in the system tray, so reminders have to reach the owner while no page is open.

## Considered options

1. Store every future occurrence of a repeated task as a row.
2. Store one task with its next date and write down each completion.

For reminders:

1. Browser notifications from the module page.
2. A notice board in the core that the tray shows as Windows notifications.

## Decision

Option 2 in both cases.

- `home-app-organizer` depends only on `home-app-core`. It has its own schema `organizer` and migration history `flyway_organizer_history`, run by its own bean as in ADR-0023. It is released with `organizer-pc-v*` tags and is not bundled into the MSI, so it is off until the owner chooses it.
- A task keeps one next date. Finishing it writes a completion with the date it had and sets the next one; undoing the completion brings the previous date back.
- A task on fixed days remembers its schedule apart from its date. Moving it once changes only the date; moving the schedule changes both. The fixed day of the month is kept, so a task on the 31st returns to the 31st after a shorter month.
- Deleted tasks wait 30 days in the trash.
- The core has a `DesktopNoticeBoard`. A module posts a `DesktopNotice` with a title, a text and the path to open; the launcher attaches the tray to the board. Notices posted before the tray is ready wait for it.
- The organizer remembers when it last reminded of a task, so a restart does not repeat a reminder. After the usual hour, a start also reminds of overdue tasks once a day.

## Consequences

### Positive
- Changing a repeated task changes one row, and the calendar shows only its nearest date.
- Any module can notify the owner without knowing about the tray.

### Negative / trade-offs
- Nothing reminds while HomeApp is not running; what was missed comes at the next start.
- The organizer needs a HomeApp core with the notice board, so `requires-core` is 2.4.0 and that core is released first.
