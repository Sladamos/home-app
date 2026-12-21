# 0042. Flats shared through the database of one person

- Status: Accepted
- Date: 2026-12-21

## Context

Two people look for a flat together. Each has an own HomeApp with an own cloud database (ADR-0032 describes how modules keep to their own schema). Both want to see and change the same flats, plans and ratings. Neither should see the books, money or notes of the other one.

A plan of a flat is a drawing with many small parts. Both people can open it at the same time.

## Considered options

Where shared flats live:

1. A third database only for shared things.
2. A copy in both databases, kept the same by HomeApp.
3. The database of one person, to which the other computer connects.

How a plan is kept:

1. A row for every room, opening and piece of furniture.
2. One JSON document with a revision.

How a flat is shown in 3D:

1. A 3D library.
2. A small WebGL renderer of our own.

## Decision

Option 3, option 2 and option 2.

- The person who shares creates a code. HomeApp makes a database login `flat_guest`, which may read and write only the tables of the `flat` schema. The code holds the address and the password of that login.
- The other person pastes the code. HomeApp checks the connection and moves every query about flats to the shared database while it runs. The code is kept in a file on that computer, not in a database.
- The new code replaces the old one. Taking the invitation back closes the login and the rights to the schema.
- Everything about flats is shared except stars, which are kept for the owner and the guest separately.
- Only the computer that owns the database runs its migrations. The guest reads `flat.database_version` and refuses to work with a schema that is too old.
- The flats of the guest's own database stay untouched and come back after disconnecting.
- A plan is saved as a whole with the revision it was read with. A save based on an older revision is refused, and the newer plan is loaded.
- The score, the credit and the geometry of the plan are counted in the browser, because they change with every move of the mouse.

## Consequences

### Positive
- No third database to create, pay for and back up.
- The guest login cannot read any other module.
- Changes made on one computer appear on the other within half a minute.

### Negative / trade-offs
- The guest needs the internet and the database of the other person to see shared flats.
- Sharing needs a PostgreSQL database that both computers can reach, so it is not offered with a local one.
- Migrations of the `flat` schema must keep the previous version of the module working, also on the other computer.
- A backup can be restored only by the owner of the database.
- When two people change one plan at the same moment, the later save is refused.
