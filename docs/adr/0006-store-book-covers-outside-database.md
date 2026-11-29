# 0006. Store book covers outside the database

- Status: Proposed
- Date: 2026-11-29

## Context

Covers are stored as `@Lob byte[]` in the `BOOK` table and returned in full in
`GET /api/books`. Every list request transfers all images, and images are the
only data that can realistically exhaust the 500 MB database limit of Supabase
Free. Supabase Free offers separate file storage (1 GB).

## Decision drivers

- Small database and small list payloads.
- Thumbnail for lists, larger image for details.
- Same code for local and shared setups.

## Considered options

1. Keep images in the book table.
2. Separate table with image bytes.
3. File/object storage behind a port; the database keeps only a reference.

## Decision

We will introduce a `CoverStorage` port with two adapters selected by configuration:

- `local` – files in a configurable folder
  (default `%LOCALAPPDATA%/HomeApp/covers/{coverId}/{thumb|full}.jpg`),
- `s3` – any S3-compatible storage; used with Supabase Storage.

On upload the application generates a thumbnail and a full-size variant (JPEG).
The book stores only `coverId`. Covers are served by
`GET /api/covers/{coverId}/{thumb|full}` with HTTP caching (ETag).
Existing images are moved by a Java-based Flyway migration.

## Consequences

### Positive
- The database holds only structured data (kilobytes per book).
- The list endpoint becomes fast; images are loaded lazily and cached by the browser.

### Negative / trade-offs
- Database and file storage are not covered by one transaction; orphaned files are possible
  and must be cleaned up (delete after commit, periodic cleanup).
- Backups must include the storage, not only the database.
