# 0038. Notes as block documents that save themselves

- Status: Accepted
- Date: 2026-12-19

## Context

The owner wants notes like in Notion: pages with subpages, headings, lists, checklists, tables, pictures, code with colours and formulas. A note should save itself while it is written, without a button. The database can be shared by more than one computer, so the same note can be open in two places.

## Considered options

How the text of a note is kept:

1. HTML.
2. Markdown.
3. The JSON document of the editor.

What happens when two computers change the same note:

1. The last one wins.
2. A revision number; the server refuses a text based on an old one.
3. Merging of both texts.

Where pictures are kept:

1. Inside the document.
2. In the file storage, with their identifiers in the document.

## Decision

Option 3 for the text, option 2 for changes from two places and for pictures.

- The editor is TipTap (MIT), with KaTeX for formulas and highlight.js for code. All of it, with fonts, is served by the module and loaded only when Notes are opened.
- The server treats the document as data. It only checks that it is JSON of at most a million characters, and reads from it the words for searching and the identifiers of pictures.
- The list of pages does not contain texts. A text is read when its page is opened.
- A page saves itself a moment after writing stops and before it is left. When saving fails, it is repeated, and leaving the page asks first.
- Every saved text has a revision. When the server refuses an old one, the writer chooses which version stays. An open page without changes takes the newer version when the window is used again.
- The editor opens only documents it fully understands. A block from a newer version of the module shows a message instead of the note, so saving cannot remove that block.
- A removed page takes its subpages to the trash and brings them back.
- Pictures are made smaller before they are stored. A picture that no page uses is removed after a day, because undo can bring it back earlier.

## Consequences

### Positive
- New kinds of blocks, such as drawings, do not need a change of the database.
- Nothing is lost quietly: not when the network fails, not with two computers, not after going back to an older module.
- The previous version of the module works with the new database, because the migration only adds tables.

### Negative / trade-offs
- The text depends on the format of one editor. Moving to another one needs a conversion.
- Two texts are not merged; the writer has to choose one.
- Searching reads all texts. That is enough for thousands of notes, not for millions.
