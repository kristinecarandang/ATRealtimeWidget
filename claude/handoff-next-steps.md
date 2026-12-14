# Handoff: what's done and what's next

Last updated: 2026-12-14 (after PR #18, no-trips 404 fix)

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

## Next steps (suggested order)

1. **Keep the screen when the phone rotates.** UI state currently lives in
   `remember { mutableStateOf(...) }` in `MainActivity.kt`, so a rotation reloads it.
   Moving it into a ViewModel would fix this; the refresh counter (`refreshCount`) would
   move there too.
2. **Stop picker.** Let the user choose the stop instead of the hard-coded
   `DEFAULT_STOP_ID`.
3. **Home screen widget (Glance).** The widget the project is named after.

Optional, any time:

- **`app/build.gradle.kts` tidy-up.** `buildFeatures { }` appears twice, and there's an
  `android { }` block inside the main `android { }` block (around the `AT_API_KEY`
  setup). Both work as they are and lint doesn't flag them. Take care not to break the
  API key setup, and run the app afterwards to check it still loads departures.
- **Version upgrades** (Gradle, Compose, Kotlin, Retrofit 3) are flagged by lint but are
  optional. Each one would need its own branch. Keep AGP at 9.4.1.

## Things to remember

- The committed stop is Onehunga (`605-b9605c8e`). To test a bus stop, temporarily change
  `DEFAULT_STOP_ID` to Mangere College (`2419-9c55e172`) and **don't commit it**.
- Live updates for buses haven't been checked against real bus data yet. They're assumed
  to match by `trip_id` like trains do.
- A failed live-updates call fails the whole board. Only platform and route lookups
  are allowed to fail quietly (the row just has no label).
- AT's stoptrips returns 404, not an empty list, when nothing runs (e.g. Onehunga late at
  night or during rail maintenance). Only that call treats 404 as "no trips".
- `features/ui-tests` (screen tests + Maestro smoke test) is in progress. Its files are
  in a git stash ("ui-tests: screen tests + smoke test (unfinished)"); restore them with
  `git stash pop` on that branch.
- Keep `agp = "9.4.1"` in `gradle/libs.versions.toml`.
- Never print or commit `AT_API_KEY`.
- Before every push, run these one at a time; all must say BUILD SUCCESSFUL:
  `./gradlew detekt`, `./gradlew testDebugUnitTest`, `./gradlew lintDebug`.
- Lint currently shows 0 errors and 6 warnings, all "a newer version is available"
  (Gradle, AGP, Compose, Kotlin, Retrofit, Retrofit Gson converter). Any other new
  warning is worth a look.
