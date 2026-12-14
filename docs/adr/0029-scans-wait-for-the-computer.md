# 0029. Scans wait for the computer

- Status: Accepted
- Date: 2026-12-14
- Supersedes the rule from [0028](0028-phones-connected-for-good.md) that a session is open only while the computer asks about it

## Context

A phone is connected for good, yet scanning still needed the scanner page open on the computer. Books were lost when that page was left. The photos sent by the phone were limited by number only: 300 photos of 2 MB would fill the 500 MB of the free database.

## Considered options

1. Keep opening a session on the computer.
2. New tables and functions for scans without a session, and a new phone app.
3. One permanent scan session that every connected phone gets when the computer asks for nothing else.

## Decision

- The migration adds one permanent session. `open_scan_session` returns it unless the computer is waiting for the cover of one book. The phone app 2.0.0 works with it unchanged.
- The library lists the books of that session under "To check" and shows their number. A book leaves the list when it is added or skipped.
- All photos waiting in the database may take 60 MB together, and the list holds 300 books. Over the limit the phone gets `session_full`. Nothing waiting is removed on its own.
- A photo without an ISBN is refused by the permanent session, because nobody would ever collect it.
- The functions and the column of the phone app 1.8.4 are removed: `add_scanned_isbn`, `add_scanned_cover` and `secret_hash`.

## Consequences

- The previous library 2.1.1 still works with the new database: it opens its own session, which the phone gets first.
- A page of 2.1.1 left open in a browser would keep taking the scans. The library therefore moves scans of every session without a book to the permanent one and closes it.
- Sessions asking for the cover of one book still last an hour and are removed at the start of the library, every day and when another one opens.
