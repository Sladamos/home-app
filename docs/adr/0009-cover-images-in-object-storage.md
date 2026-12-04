# 0009. Cover images in object storage

- Status: Accepted
- Date: 2026-12-01

## Context

Book covers were stored inside the database as PostgreSQL large objects
(`cover_image oid`) and as BLOBs on H2. The application runs in two ways:

- locally, on an H2 file database on one computer;
- in the cloud profile, on a shared Supabase PostgreSQL database (Free plan)
  used from more than one computer.

Images in the database make every query, dump and backup carry megabytes of
binary data, count against the 500 MB database limit of the Free plan, and
cannot be served to a browser without going through the database. The new
web client needs two sizes of every cover: a thumbnail for the shelf and a
full image for the details page.

An **object storage** keeps files ("objects") under a name (key) in a
**bucket**: a named container with its own access rules (private or public),
size limits and allowed file types. There are no real folders; a slash in the
name (`covers/123.jpg`) is only shown as a folder by the dashboard. Objects are
read and written over HTTP, not SQL.

## Decision drivers

- Keep the database small and its backups fast.
- Covers must be shared between computers in the cloud profile.
- Zero cost on the free tiers; no extra account if possible.
- Local mode must work offline and without any cloud.
- Changing the storage provider later must not touch the domain.

## Considered options

1. Keep images in the database (large objects / `bytea`).
2. Files on the local disk only.
3. Supabase Storage (the object storage built into the Supabase project).
4. A separate object storage: Cloudflare R2, Backblaze B2 or AWS S3.
5. Store only a link to an image hosted elsewhere (e.g. a bookshop).

## Decision

Covers are files, stored through a small infrastructure port `CoverFiles`
(write, read, delete by name). `ScaledCoverStorage` implements the domain
port `CoverStorage`: it scales every cover to a 200×300 thumbnail and an
800×1200 full image and writes them as `thumbnails/{id}.jpg` and
`covers/{id}.jpg`.

- Local profile: `LocalCoverFiles` writes to `%LOCALAPPDATA%/HomeApp/images` (until 1.3.0: `%LOCALAPPDATA%/HomeAppBooks/images`, moved on the first start).
- Cloud profile: `S3CoverFiles` speaks the **S3 protocol**, the de facto
  standard API of object storage, with the AWS SDK. The current provider is
  the private Supabase Storage bucket `books`, reached through its
  S3-compatible endpoint with S3 access keys. `books.covers.storage=s3`
  selects it; `books.covers.s3.*` holds the endpoint, region, bucket and keys.

We chose the S3 protocol over Supabase's own REST API, because:

- Supabase, Cloudflare R2, Backblaze B2, AWS S3 and self-hosted servers all
  speak it, so changing the provider (option 4) is a configuration change,
  not new code;
- S3 access keys reach only Storage, while the Supabase secret key needed by
  the REST API opens the whole project, database included;
- the adapter is tested against a real S3 server (S3Mock in Testcontainers)
  instead of mocked HTTP answers.

The cost is the AWS SDK dependency (a few MB, with the JDK HTTP client instead
of Netty and Apache).

Supabase Storage is today's provider because it lives in the project we
already have (one account, one dashboard, one key) and its Free plan
(1 GB of files) holds tens of thousands of covers at 15–30 KB each.
Option 1 is what we leave behind; the `V6` migration moves existing images out.
Option 5 depends on third-party URLs that break or change.

## Consequences

### Positive
- The database holds only text and numbers; dumps and backups stay small.
- Thumbnails make the shelf light: the browser downloads ~15 KB per book.
- The domain does not know where covers live; providers are swappable.

### Negative / trade-offs
- Two systems must stay consistent: a cover file can outlive its book if a
  transaction fails after the upload (orphaned files).
- The S3 keys can read and write every file in Storage; they must never be
  committed or packaged into the distributed application (see stage 9.0 of the plan).
- In the cloud profile covers need network access; the app must survive the
  storage being unavailable (maintenance logs the failure instead of stopping).
- Backups now have to copy files as well as rows (the backup archive already
  includes covers).

### Follow-ups
- A periodic clean-up of cover files no book refers to.
- Serving covers to the web client through the API with HTTP caching (ETag),
  or with short-lived signed URLs from Supabase.
