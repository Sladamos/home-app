# 0011. Shelf paging, search and sorting in the application layer

- Status: Accepted
- Date: 2026-12-01

## Context

The web client shows the shelf in pages of 12 books, with a shelf filter
(on shelf, lent, wishlist, reading, favourites…), a search box and four sort
orders: title, first author, rating and recently added. Titles and authors are
Polish, so "Łódź" must come after "Lalka", not after "Zemsta". The client must
not download the whole library at once.

The library is a home collection: hundreds of books, a few thousand at most.
It runs on H2 locally and on Postgres in the cloud.

## Decision drivers

- Correct Polish alphabetical order on both databases.
- Sorting by the first author, who lives in a many-to-many table.
- One implementation, easy to unit test without a database.
- Small data set.

## Considered options

1. Paging, filtering and sorting in SQL (Spring Data `Pageable`,
   specifications, database collation).
2. Loading the shelf read model and paging it in the application layer.

## Decision

We use option 2.

- `BookShelfService` takes the shelf read model from `BookQueries`, filters it
  by shelf and search text (part of the title or of an author, case-insensitive),
  sorts it with a Polish `Collator`, then cuts the requested page.
- `GET /api/books?shelf=&search=&sort=&page=&size=` answers with the page and
  the total number of matching books and pages. The page size is 12 by default
  and at most 100.
- `GET /api/books/shelves` gives the counts of every shelf, the books being
  read and the number of books in the trash, for the hero and the side menu.

## Consequences

### Positive
- Polish order is the same on H2 and Postgres, without database collations.
- The rules are plain Java and are covered by fast unit tests.
- The browser receives one page at a time.

### Negative / trade-offs
- The server reads the whole shelf on every request. This is fine for a home
  library but does not scale to large catalogues.

### Follow-ups
- If the library grows past a few thousand books, or the cloud database gets
  slow, move filtering and paging to SQL (option 1) behind the same endpoint.
