# 0047. Sport module with tracks kept as GPX files

- Status: Accepted
- Date: 2026-12-26

## Context

Sport is the fourth module. It replaces the old `home-app-activity` prototype and keeps what the owner does: swimming, health (weight and blood pressure), the gym with a training plan, hikes in the mountains, bike rides, sailing cruises with a yacht logbook, and chess games read from chess.com. The owner drew it as a clickable mockup.

Hikes and rides carry tracks with thousands of points. The database is the free plan of Supabase with 500 MB, and the owner wants no raw data in it. Blood pressure may be measured more than once a day; weight once.

## Decision drivers

- The database keeps rows and numbers; anything large lies in files, as book covers and proofs of purchase do.
- No file is left behind when its row changes or goes away.
- Nothing is stored that can be worked out from what is stored.
- A module never connects to another module.

## Considered options

For tracks:

1. Points as rows in the database.
2. Points in a file of our own format, with GPX only for import and export.
3. GPX files as they are, simplified on import.

## Decision

Option 3.

- `home-app-sport` depends only on `home-app-core`, has the schema `sport` and the migration history `flyway_sport_history`, and is released with `sport-pc-v*` tags, like the organizer in ADR-0032.
- A track is a GPX file in the storage of the module, local or S3 with the settings written for covers, in the bucket `sport`. Import keeps at most about 2000 points and fills missing heights. A track row keeps the file, the distance, the climb, the descent, the highest point and the bounds on the map, so lists and summaries never open a file. A stored file never changes: another track is another file.
- A file is stored before its row and removed after its row. A broken connection can leave a file without a row, never a row without its file. The daily maintenance removes files older than a day that no row points at. A route and a trip done along it point at the same track; the file goes when nothing points at it.
- Pace, records, the estimated one-repetition maximum, volume, weekly sums, the next weight from the plan, whether a cruise is done and the miles of a cruise are worked out when read.
- Lengths are whole metres, times whole seconds and weights whole grams.
- Deleted entries wait 30 days in the trash. A track file stays while its entry is in the trash.
- Exercises have a kind: with a weight, with the body weight, or timed.
- Cruises have no packing list: modules do not connect, not even through the core.
- Map tiles, routing along trails (Valhalla), heights (Open-Meteo) and chess.com are ports with adapters; their addresses come from the configuration.
- The chess.com login is a setting of the module. Games are not stored; chess.com keeps them.
- The backup of the module is a ZIP with `contents.json` and the track files in `tracks/`.
- There is no phone part for now.

Tables, built stage by stage:

| Stage | Tables |
|---|---|
| Health and swimming | `swim`, `weight`, `blood_pressure` |
| Gym | `exercise`, `training_plan`, `plan_day`, `plan_exercise`, `workout`, `workout_exercise`, `workout_set` |
| Mountains and bike | `track`, `route`, `trip` (a kind tells hikes from rides) |
| Sailing | `cruise`, `cruise_waypoint`, `logbook_entry` |
| Chess | `setting` |

## Consequences

### Positive

- A track opens in Strava, Garmin or mapy.cz without converting, and downloading it gives back the stored file.
- The database grows by well under 1 MB a year; 200 tracks take about 20 MB of the 1 GB for files.

### Negative / trade-offs

- GPX is about five times larger than a compact format of our own; at these numbers it does not matter.
- Times of single points of an imported track are not kept, only the date and the duration of the trip.
- Routing and heights need the internet; without it a track is drawn as straight lines without heights.

### Follow-ups

- `home-app-activity` goes away once Sport is released.
