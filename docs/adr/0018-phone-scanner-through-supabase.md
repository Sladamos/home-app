# 0018. Phone scanner that passes barcodes through Supabase

- Status: Accepted, pairing superseded by [0028](0028-phones-connected-for-good.md)
- Date: 2026-12-05

## Context

Adding a shelf of books by typing ISBNs is slow. Both people who use HomeApp have Android phones,
and the phone camera reads book barcodes well. The phone and the computer are not always on the
same network, the computer has no Bluetooth, and the Windows firewall blocks incoming connections.
A web page cannot use the camera unless it is served over HTTPS, and the owner does not want to
host anything on GitHub Pages. The library is in Supabase for almost all use.

## Decision drivers

- Works when the phone and the computer are on different networks.
- Nothing listens on the computer; no firewall rules.
- The phone must not be able to read or change the library.
- No paid services.

## Considered options

1. Phone and HomeApp on the same Wi-Fi, HomeApp serving the scanner page.
2. A scanner web page on a static host, passing barcodes through Supabase.
3. An Android app passing barcodes through Supabase.
4. A public message relay with end-to-end encryption.

## Decision

We build a small Android app (`home-app-scanner`) and pass barcodes through the Supabase database
that already holds the library:

- HomeApp starts a scan session (`PUT /api/books/scanner/sessions/{id}`) and shows a QR code with
  the Supabase project URL, its publishable key, the session id and a random 32-byte secret. Only the
  SHA-256 of the secret is stored, in `scan_session`, with an expiry one hour ahead.
- The app reads the QR code, then EAN-13 barcodes starting with 978 or 979, and calls the database
  function `add_scanned_isbn(session_id, session_secret, scanned_isbn)` through the Supabase REST API.
  The function runs with the owner's rights, checks the secret and the expiry, accepts only ISBN-13
  digits, at most 300 per session, and adds a row to `scanned_isbn`.
- Every table owned by the application has row level security without policies; a Flyway
  `afterMigrate` callback turns it on for new tables too. The publishable (`anon`) key can therefore
  only execute `add_scanned_isbn`; signed-in Supabase users cannot even do that.
- HomeApp reads the session every two seconds, looks each ISBN up and opens the new book window with
  the lookup panel. Added or skipped books are deleted from `scanned_isbn`; leaving the page deletes
  the session; expired sessions are deleted when a session starts and during nightly maintenance.
- The scanner is off (`books.scanner.relay=none`) unless `books.scanner.relay=supabase` and the project
  URL and publishable key are configured, so it is not available for a library kept on H2.
- Releases sign the APK with a key kept in the repository secrets `SCANNER_KEYSTORE` and
  `SCANNER_KEYSTORE_PASSWORD`; the workflow checks the certificate's SHA-256.

## Consequences

### Positive
- Works from any network, also on mobile data; nothing is exposed on the computer.
- The phone holds only a key that can add barcodes to a session it knows the secret of.
- Turning on row level security also closes the Supabase REST API over the book tables, which
  Supabase exposes to the publishable key by default.

### Negative / trade-offs
- The scanner works only with the cloud library.
- The APK is installed from GitHub, so Android asks to allow installs from an unknown source once.
  Updates of the app are installed by hand.
- Losing the signing key means the app has to be uninstalled before a newly signed version installs.
- The Android build uses Gradle, separate from the Maven build of the rest.

### Follow-ups
- A read-only view of the library on the phone could reuse the same app.
