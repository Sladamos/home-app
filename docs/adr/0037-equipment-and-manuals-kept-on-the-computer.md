# 0037. Equipment and manuals kept on the computer

- Status: Accepted
- Date: 2026-12-19

## Context

The owner wants one card for every device at home: model, serial number, a photo, dated entries such as a replaced filter, its warranties and its manual. A manual must open inside HomeApp, with scrolling, zoom, search and a table of contents, also when the owner knows only its web address.

Manuals are big. The free storage in the cloud has 1 GB for everything, and the same file can usually be downloaded again.

## Considered options

Where a manual is kept:

1. In the file storage, next to photos and proofs of purchase.
2. Only on the computer, with the link in the database.

How a manual is shown:

1. The PDF viewer built into the browser.
2. PDF.js from Mozilla, served by the module.

How a warranty and a device know each other:

1. The equipment keeps a list of warranties.
2. The warranty points at one piece of equipment.

## Decision

Option 2 in all cases.

- The database keeps the link. The PDF lies in the data folder of the module. When it is missing, the server downloads it from the link the first time the manual is opened, because a browser may not read files of other sites.
- A downloaded file belongs to its link: after a change of the link it is downloaded again. A file added by hand wins over the link and exists only on the computer where it was added.
- The server downloads only `http` and `https` addresses outside the home network, follows at most five redirects, checks every one of them, and accepts a PDF up to 50 MB. A link to a page is reported as a page, and the reader offers to add the file.
- The photo is stored like proofs of purchase. A warranty may point at equipment; when the equipment is removed for good, the warranty stays.
- The backup of the module contains the manuals from this computer.
- PDF.js is loaded only when a manual is opened. Its worker, fonts and character maps are files of the module, so reading works without internet. Scripts inside documents do not run.

## Consequences

### Positive
- Manuals do not use the storage in the cloud.
- A manual looks and works the same in every browser.
- The previous version of the module works with the new database, because the migration only adds tables and an optional column.

### Negative / trade-offs
- A manual added by hand has to be added again on another computer, or brought there with a backup.
- Some sites refuse downloads made by a program. The file has to be added by hand then.
- The module is about 6 MB bigger.
