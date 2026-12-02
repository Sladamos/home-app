# 0014. Acceptance tests check behaviour, not looks

- Status: Accepted
- Date: 2026-12-02

## Context

The first acceptance suite (ADR-0013) also asserted layout: dialog height,
dialog position, "fits without scrolling" at given screen sizes and colour
contrast. These tests broke on every visual tweak and, worse, pushed a bad fix:
a hidden row was reserved in the new book window only to keep its height
constant, which made the window needlessly long while the test stayed green.

## Decision

Acceptance (E2E) tests describe what a person can do and what they get, never
how it looks.

- Allowed: flows, texts the user reads, which controls are available, what is
  saved, keyboard use (Tab, Enter, Escape), accessible names and roles.
- Not allowed: sizes, positions, pixel offsets, colours, contrast, screenshots
  used as assertions.
- Accessibility checks with axe stay, with the visual `color-contrast` rule
  turned off; contrast is checked by eye when the design changes.
- Looks are verified by the owner on screenshots or in the running app; a
  layout problem is fixed at its cause, not hidden to satisfy a number.

## Consequences

### Positive
- Tests change only when behaviour changes; restyling does not break them.
- No incentive to bend the layout to pass a measurement.

### Negative / trade-offs
- A layout regression (jumping window, overflow) is not caught automatically.
  It is caught by looking at the app before a release.
