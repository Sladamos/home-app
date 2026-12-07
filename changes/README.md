# What's new

Every pull request that changes something a user can see adds one file to `changes/<module>/` (`changes/core/` for the HomeApp core and launcher), for example `changes/books/genre-filter.md`:

```
pl: Półkę można przefiltrować po gatunku.
en: The shelf can be filtered by genre.
```

When a module is released, the notes added since its previous release go into the module package as `changes.json` and are shown in the update window and after the update.
