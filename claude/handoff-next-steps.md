# Handoff: what's done and what's next

Last updated: 2026-12-30 (after PR #27, search bar)

## Done

| PR | Feature |
|---|---|
| #1 | Initial project setup |
| #2 | Connect to the AT API (stop lookup) |
| #3 | Real-time departures for a stop |
| #4 | Live trip updates (delay / cancelled status) |
| #5 | CI: unit tests and lint run on every PR |
| #6 | CI: detekt code quality check |
| #7 | Departure screen (Compose) with loading / no departures / loaded states |
| #8, #9 | `CLAUDE.md` project guide |
| #10 | Hide departures that have already left |
| #11 | Platform info: train rows show "Pl. 1" in a right-hand column |
| #12 | Bus stops: bus rows show the route number after the time (e.g. `08:14   38   ONEHUNGA   on time`). Train rows are unchanged. |
| #13 | Handoff notes (this file) and `CLAUDE.md` updated for platforms and bus stops |
| #14 | Lint tidy-up: removed unused template colours and the repeated activity label, moved the Retrofit version into `libs.versions.toml` (no upgrades). Lint went from 16 warnings to 6. |
| #16 | Error handling: failures now show "No internet connection", "Couldn't reach Auckland Transport" or "Something went wrong" instead of "No departures to show". |
| #17 | Refresh button: reloads the departures (shows "Loading..." meanwhile) and doubles as retry after an error. Greyed out while loading, so repeated taps don't start several loads. |
| #18 | Fix: when AT has no trips for the stop (it replies 404 instead of an empty list), the screen shows "No departures to show" instead of "Couldn't reach Auckland Transport". |
| #19 | UI tests: 10 Compose screen tests, a Maestro smoke test, and `scripts/check.sh` to run all checks in order (`./scripts/check.sh --device` includes the screen and smoke tests). |
| #20 | Rotation: the board stays on screen when the phone rotates (state moved into `DepartureViewModel`, with 4 unit tests and a rotation check in the Maestro smoke test). Default stop changed to Maungawhau (`136-2d5b76e2`), which has both train lines. |
| #22 | Stop list (1a): the app can download every AT stop with its name, ID and stop number, and tell train stations, platforms and stand-alone stops apart. Nothing on screen uses it yet. |
| #23 | Docs updated for the stop list. |
| #24 | Stop search (1b): `searchStops()` finds stops by partial name, train stations first, platforms and placeholders hidden, 20 at most. Nothing on screen uses it yet. |
| #25 | New departure layout: a card per departure with the status in colour and the platform in a pill. The big Refresh button is replaced by pull-to-refresh and a small icon. Departures stay on screen while refreshing and if a refresh fails. Added a Maestro offline test. |
| #26 | Docs updated for the search and the new layout. |
| #27 | Search bar (1c): fixed at the top, with suggestions as you type, by name or stop number, shown as `2419 · Mangere College`. Tapping one remembers the stop, but the departures don't change yet. Added a Maestro search test. |

## Next steps (suggested order)

One branch each. Give the plan for a step before starting it.

**Feature 1: search for a station by name**

- ~~1a. `features/stop-list`: get all stops from AT.~~ Done in #22.
- ~~1b. `features/stop-search`: filter the list as the user types.~~ Done in #24.
- ~~1c. `features/stop-search-screen`: search bar with suggestions.~~ Done in #27.

**Feature 2: confirm and save the station**

- 2a. `features/confirm-stop`: confirm button that loads the chosen stop, disabled until one
  is selected. It replaces the hard-coded `DEFAULT_STOP_ID` (`DepartureViewModel` already
  takes `stopId` as a constructor argument). The chosen stop is `StopSearchViewModel.selectedStop`.
  Suggested: show the stop number in the departures heading too. Screen tests.
- 2b. `features/save-stop`: remember the choice after the app closes, with a "Change station"
  option. Check whether AT stop IDs change between timetable versions; if they do, a saved
  stop must still work after an update. Unit tests, and update the Maestro smoke test.
- 2c. `features/arrival-times`: show arrival and departure on each row. The app currently
  skips trains that end at the stop, so ask how those arrivals should appear. Unit tests,
  including after-midnight times.

Out of scope for now: destination picker and home screen widget (Glance).

Optional, any time:

- **Show more departures.** The board shows only the next 3 (the limit is in
  `DepartureFilter.kt`). At a busy station like Maungawhau those are mostly East–West
  trains, so a higher limit would show more lines.
- **`app/build.gradle.kts` tidy-up.** `buildFeatures { }` appears twice, and there's an
  `android { }` block inside the main `android { }` block (around the `AT_API_KEY`
  setup). Both work as they are and lint doesn't flag them. Take care not to break the
  API key setup, and run the app afterwards to check it still loads departures.
- **Version upgrades** (Gradle, Compose, Kotlin, Retrofit 3) are flagged by lint but are
  optional. Each one would need its own branch. Keep AGP at 9.4.1.
- **Compose upgrade to 1.11+** would allow the v2 `createComposeRule`. Only the import in
  `DepartureScreenTest.kt` changes.

## Things to remember

- The committed stop is Maungawhau (`136-2d5b76e2`). To test a bus stop, temporarily change
  `DEFAULT_STOP_ID` (in `DepartureViewModel.kt`) to Mangere College (`2419-9c55e172`) and
  **don't commit it**. The smoke test looks for "Maungawhau", so it fails while a different
  stop is set. Onehunga is `605-b9605c8e`.
- Live updates for buses haven't been checked against real bus data yet. They're assumed
  to match by `trip_id` like trains do.
- A failed live-updates call fails the whole board. Only platform and route lookups
  are allowed to fail quietly (the row just has no label).
- AT's stoptrips returns 404, not an empty list, when nothing runs (e.g. late at night or
  during rail maintenance; seen at Onehunga, and the same can happen at Maungawhau). Only
  that call treats 404 as "no trips".
- AT's stop list (`gtfs/v3/stops`, checked 2026-12-30) has 7,026 entries and is about 0.2 MB
  to download. AT's name filter only matches the exact full name, including capitals, so
  searching has to happen on the phone.
  - Train station: `location_type` 1 and `vehicle_type` 2. Platform or bay: has a
    `parent_station`. Everything else is a stand-alone stop or a bus/ferry station.
  - `vehicle_type` is missing on 543 stops.
  - Many stops share a name (e.g. two "Mangere College"), so show the stop number too.
  - 23 stops are placeholders called "Reserved for future project".
- "Mt Eden" and "Mount Eden" give different search results, because AT uses both spellings.
- Maestro is installed with its own installer in `~/.maestro` (Homebrew refused because the
  Mac's Command Line Tools were out of date).
- If the emulator won't rotate after `check.sh --device`, auto-rotate is off (probably left
  that way by the smoke test). Turn it on again in the emulator's quick settings.
- If a "Try out your stylus" window covers the app on the emulator, run
  `adb shell settings put secure stylus_handwriting_enabled 0`. The search test tries to close
  that window itself, but this hasn't been seen working yet.
- Keep `agp = "9.4.1"` in `gradle/libs.versions.toml`.
- Never print or commit `AT_API_KEY`.
- Before every push, with the emulator running, run:
  `./scripts/check.sh --device`
  It runs detekt, unit tests, lint, the screen tests, reinstall and the Maestro tests
  in order, and must end with "All checks passed". (`./scripts/check.sh` without
  `--device` runs only the three CI checks.)
- Lint currently shows 0 errors and 6 warnings, all "a newer version is available"
  (Gradle, AGP, Compose, Kotlin, Retrofit, Retrofit Gson converter). Any other new
  warning is worth a look.
