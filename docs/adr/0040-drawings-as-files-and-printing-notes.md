# 0040. Drawings as files and printing notes to PDF

- Status: Accepted
- Date: 2026-12-20

## Context

The owner wants to draw in notes with a mouse: freehand, straight lines and circles. A drawing has to stay editable. Notes should also be exported to PDF, one page or a page with its subpages or all of them.

The text of a note is saved all the time while it is written (ADR-0038), and the space of the shared database is limited.

## Considered options

Where drawings are kept:

1. Inside the document of the note.
2. One file for each drawing, changed in place.
3. One file for each version of a drawing, never changed.

How a PDF is made:

1. On the server, with a library that draws PDF.
2. In the browser, with a library that draws PDF.
3. By printing from the browser.

## Decision

Option 3 in both.

- A drawing is a list of strokes with a tool, a colour, a width and points. Colours are names, so a drawing fits the light and the dark theme.
- A changed drawing gets a new identifier. Its file is stored just before the text that uses it, so a saved text never points to a missing drawing.
- A file that no page uses is removed after a day, like pictures, because undo can bring it back earlier.
- Freehand strokes are smoothed with perfect-freehand (MIT). Lines and circles are drawn exactly.
- For printing, the chosen pages are shown with the same editor in the light theme, and the window of the browser saves them as PDF. Every note starts on a new sheet, except after a note with only a title.

## Consequences

### Positive
- Writing a note does not send its drawings again.
- Two versions of a note keep their own drawings.
- A PDF has real text, formulas and sharp drawings, and looks like the note. No new library is needed.

### Negative / trade-offs
- Every change of a drawing leaves the previous file for a day.
- The name of the file and the size of the paper are chosen in the window of the browser.
