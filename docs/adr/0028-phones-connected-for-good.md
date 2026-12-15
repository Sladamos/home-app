# 0028. Phones connected for good

- Status: Accepted
- Date: 2026-12-14
- Supersedes the pairing and the functions called by the phone in [0018](0018-phone-scanner-through-supabase.md)

## Context

Every scan session needed a new QR code from the computer. Expenses will be added on the phone in a shop, where no computer is at hand, so the phone needs a connection that lasts. Such a connection is worth more to a thief than an hour-long session.

## Considered options

1. A new QR code for every use, as before.
2. A Supabase account for the phone, with row level security policies.
3. A key made by the phone, accepted once on the computer.

## Decision

- The computer shows a QR code with the Supabase address, its publishable key, the id of the pairing and a random secret. The code works for 5 minutes and for one phone.
- The phone makes its own id and key and sends only the SHA-256 of the key. It gets a 4-digit number and shows it. The computer shows the name of the phone and the same number and asks for a confirmation. Without it the phone can do nothing.
- The phone keeps the key encrypted with a key from the Android keystore. The database keeps only the hash.
- Phones belong to the core: the tables are in the schema `home_app`, which the Supabase REST API does not expose, and the core has its own migration history `flyway_core_history`.
- The phone can only execute database functions: `claim_phone_pairing`, `phone_status`, `disconnect_phone` and, in the library, `open_scan_session`, `add_phone_isbn` and `add_phone_cover`. They check the phone first and cannot list books. As before, the phone learns whether a scanned ISBN is in the library.
- The phone asks which scan session is open instead of reading it from a QR code. A session is open while the computer keeps asking about it, with two minutes of grace.
- A phone can be disconnected on the computer or on the phone. A month after it was connected it has to be connected again, even when it is used every day (changed on 2026-12-15; at first a phone stopped working after 90 days without use).
- Everything can go back one version. The library keeps the old functions and `secret_hash` for one more version; a session of connected phones has an empty hash, which no secret matches. Android refuses an older version code, so every phone release also carries the previous app built with the version code of the new one (`HomeApp-Android-<previous>-previous.bin`), and the phone app offers it.
- `home-app.phones.*` configures the connection and by default takes the values of `books.scanner.*`, so no configuration changes.

## Consequences

- The library needs the core 2.1.0. The older phone app does not read the new QR code and has to be updated; the new one says when HomeApp on the computer is too old.
- Anyone who unlocks the phone can add barcodes and covers until it is disconnected.
- Like the scanner, phones work only with the cloud database.
