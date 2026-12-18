# 0034. Warranties with proofs of purchase

- Status: Accepted
- Date: 2026-12-18

## Context

The owner keeps warranties in the Organizer: what is under warranty, until when, where it was bought, and photos or PDFs of receipts. A reminder comes before the end. Warranties have no connection with Finance and do not appear on the phone. The database has a limit of 500 MB, so files do not belong there.

## Considered options

Where files are kept:

1. In the database.
2. In the private storage the user already connected for book covers, in a bucket of their own, or in a folder on the computer when there is none.

How a form with new files is saved:

1. One request with everything.
2. The warranty first, then every file in its own request with an id made by the browser.

## Decision

Option 2 in both cases.

- The settings of the storage default to those written for covers, so nothing new has to be configured. The module creates its private bucket `organizer` with the first file.
- A file is a JPEG or a PDF up to 20 MB, recognised by its first bytes and not by its name. The browser makes photos smaller, at most 2000 pixels on the longer side, and turns them into JPEG.
- A stored file never changes, so the browser may keep it for a year. Another photo is another file.
- Files are stored before their rows and removed before their rows. A broken connection can leave a file without a row, never a row that looks complete without its file. Sending the form again finishes the work.
- Warranties have a trash of their own in the API; the screen shows one trash for tasks and warranties. Files are removed when the warranty leaves the trash for good, after 30 days or by hand.
- A warranty reminds once, at the usual hour on its reminder day or at the first start after it, until the warranty ends. Making the warranty longer plans the reminder again.
- The downloaded backup is a ZIP with `contents.json` and the files in `proofs/`. Loading it stores the files again before the rows. A JSON backup made before is still read; it has no files. The copies HomeApp keeps by itself before loading a backup and every day are JSON without files, because the files stay in the storage.

## Consequences

### Positive
- The database stays small and nothing new has to be set up.
- Saving can be repeated safely.

### Negative / trade-offs
- Every downloaded backup reads all photos and PDFs from the storage, which counts towards its transfer limit.
- Loading a backup does not remove files of warranties that it replaced.
- The key of the storage has to be allowed to create buckets. Otherwise the bucket `organizer` has to be created by hand.
