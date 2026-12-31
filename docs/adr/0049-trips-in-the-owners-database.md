# 0049. Trips in the owner's database

- Status: Accepted
- Date: 2026-12-31

## Context

The Trips module plans trips of the owner with other people: places by day, the stay, the costs and who paid them. Every person has an own HomeApp. The data must be one, so that a place added by one person is seen by the others, and nobody may reach the owner's other modules.

## Decision drivers

- One copy of the trips, edited by every person who goes.
- A guest sees and changes only the trips (ADR-0048), never empties the trash and never loads a backup.
- Every change says who made it, and a guest cannot sign a change as somebody else.
- Two people editing the same thing do not overwrite each other in silence.
- Without the connection the trips can still be read.

## Considered options

1. Every person keeps own trips and they are copied between the databases.
2. The trips live only in the owner's database; guests connect to it.

## Decision

Option 2.

- The schema `trips` lives in the owner's database. The role `trips_shared` may read every table and insert and update trips, places, stays, costs and wishes, never delete. Row level security lets a change through only when `changed_by` is the login that makes it, and a wish only for that login.
- The module chooses the database for every connection: with a guest code from ADR-0048 and the role granted, it works on the host's database as that guest; otherwise on its own. The answer is kept for 20 seconds.
- People are the owner and the guests given Trips, copied from the core into `trips.person` by the owner's HomeApp. Each person marks a place as wanted and as visited only for themself.
- Every edited row has a `version`. A change with an older version answers `409` and the page loads the newer state. The pages ask for the trips again every 20 seconds.
- Costs are kept in their currency with the rate in złoty and its day. The rate comes from the NBP tables A and B, or is typed in. The settlement sums what each person paid and says who paid more and by how much.
- When the database does not answer, the page shows the trips it loaded last, kept in the browser storage, and allows no change.
- Trips costs are never sent to Finance.

## Consequences

### Positive
- One copy, no merging of copies.
- The database itself refuses a forged signature and a delete by a guest.

### Negative / trade-offs
- A guest works only while the owner's database answers.
- The cache shows what was loaded last, which can be old.
- The rate of a foreign cost is roughly the day's average rate, not what the card charged.
