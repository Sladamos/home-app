# 0048. Guests of chosen modules

- Status: Accepted
- Date: 2026-12-31

## Context

Some modules are used by several people, each with an own HomeApp and an own cloud database. The first is Trips: the owner plans trips with his girlfriend, and later maybe with friends. ADR-0042 shared flats through a login made by the flat module itself. Every next shared module would repeat it, and a person invited to two modules would get two codes.

## Decision drivers

- One guest, one login and one code, whatever is shared with them.
- A guest reaches only the modules chosen for them, never Finance or anything else.
- The owner can block a guest at once and let them in again without a new code.
- The password of the visited database is never kept in plain text on the guest's computer.

## Considered options

1. Every shared module makes its own login (as in ADR-0042).
2. The core keeps the guests, and every shared module brings a role with the rights to its schema.

## Decision

Option 2.

- A module that can be shared provides a `ShareableModule` bean with its id and a role without login, such as `trips_shared`. Its own migrations create the role and give it the rights to its tables. No role gets `DELETE`, so only the owner empties a trash.
- Settings → Goście lists the guests. A guest is a PostgreSQL login `homeapp_guest_<12 hex digits>` with at most 4 connections. Ticking a module grants its role to the login, unticking takes it back.
- "Nowy kod" gives the login a new random password and shows a code with the address, the login, the password and the name of the owner. The code is shown once.
- "Zablokuj" sets `NOLOGIN` and ends the open sessions where the database allows it; "Odblokuj" sets `LOGIN` again, so the same code works. Removing a guest drops the login.
- Guests live in `home_app.guest`, `home_app.guest_module` and `home_app.guest_host` with their own migration history, and only with PostgreSQL.
- On the guest's computer, Settings → "Dołącz kodem" checks the code and keeps it in `HomeApp/guest/host.sealed`, sealed with Windows DPAPI for that Windows user. The core offers the connection to modules as `HostDatabase`, at most 2 connections.
- A module asks `GuestDirectory` who it is shared with, to show their names.

## Consequences

### Positive
- A new shared module only declares its role and checks its rights in a PostgreSQL test.
- Blocking does not need a new code.
- The guest login cannot reach any schema that was not given to its roles.

### Negative / trade-offs
- Guests need the cloud database of the owner; a local database cannot have guests.
- The pooler of the cloud must accept the guest login; it is written as `login.project` like the owner's.
- A guest visits one database at a time.
- Flats (ADR-0042) still use their own login until they move to guests.
