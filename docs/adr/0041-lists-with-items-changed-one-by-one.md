# 0041. Lists with items changed one by one

- Status: Accepted
- Date: 2026-12-20

## Context

The owner wants lists to tick off: one-time ones, such as shopping for the flat, and ones used again and again, such as things to do before a trip. They are written on the computer and ticked mostly on the phone, often in a shop or a basement without internet. Both devices can change the same list at the same time.

## Considered options

What a change of a list carries:

1. The whole list with all its items.
2. Only the items that changed, by their identifiers.

What ticking does to the order:

1. A ticked item moves to the end and its position is saved.
2. Positions stay. The screen shows ticked items in a separate part.

What the phone can do:

1. Everything the computer can.
2. Tick, add an item, start a list again and archive it.

## Decision

Option 2 in all cases.

- `PATCH /api/organizer/checklists/{id}` is a merge patch with items as an object: `{"items": {"<id>": {"checked": true}, "<id>": null}}`. The phone function `change_phone_checklist` takes the same shape without removing.
- A tick changes one field of one item, so ticks made on two devices at once are both kept. The last change of the same item wins.
- Starting a list again clears the ticks, and the items are back in the order in which they were written.
- A one-time list that is finished goes to the archive, from which it can be restored. A reusable list is started again instead. A list of either kind can be copied into the other.
- The phone keeps a queue of changes and the last known lists, like sticky notes (ADR-0036). A change that the computer took is applied to the known lists before it leaves the queue, so a quick tick never flickers back.
- A refused item stops only its own later changes. Changes of a list removed on the computer are dropped.

## Consequences

### Positive
- Two devices can work on one list without conflicts to solve.
- Everything on the phone works without internet.

### Negative / trade-offs
- An item removed on the computer comes back when the phone still had to send it as a new one.
- Changing the name, order or text of items needs the computer.
- Lists on the phone need organizer 1.6.0 on the computer.
