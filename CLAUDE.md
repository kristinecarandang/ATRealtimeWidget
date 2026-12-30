# CLAUDE.md

Android app (Kotlin + Jetpack Compose) that shows the next 3 departures for a single
Auckland Transport (AT) stop, with live delay/cancellation status. Works for train
stations (shows the platform) and bus stops (shows the route number). No database.

## Commands

These are the checks CI runs on every PR to `main` (`.github/workflows/pr-checks.yml`):

```sh
./gradlew testDebugUnitTest   # unit tests
./gradlew lintDebug           # Android lint
./gradlew detekt              # code quality (config/detekt/detekt.yml)
```

`scripts/check.sh` runs checks in order and stops at the first failure:

```sh
./scripts/check.sh            # the three CI checks above
./scripts/check.sh --device   # CI checks, then (emulator running or phone connected):
                              #   ./gradlew connectedDebugAndroidTest  (screen tests)
                              #   ./gradlew installDebug
                              #   maestro test .maestro/smoke.yaml     (smoke test, live AT data)
                              #   maestro test .maestro/offline.yaml   (loses and regains internet)
                              #   maestro test .maestro/search.yaml    (search bar, live AT stop list)
```

The `--device` steps are not run in CI.

## Setup

- `AT_API_KEY` must be set in `local.properties` (not committed). It is exposed as
  `BuildConfig.AT_API_KEY` via `app/build.gradle.kts`.

## Project map

- **Modules:** a single `:app` module, package `com.example.atrealtimewidget`.
- **Stack:** Compose + Material 3, AndroidX ViewModel, Retrofit 2.11 + Gson, coroutines. minSdk 24, targetSdk 37.
- **Entry points:** no custom `Application` class. `MainActivity` is the only Activity
  and the launcher. No app widget exists yet, despite the project name.
- **Architecture:** a simplified layered design with one thin ViewModel
  (`DepartureViewModel`) that holds the screen state so it survives rotation. Most logic
  is in pure top-level functions, which makes it easy to unit test.

| Layer | Files |
|---|---|
| UI (Compose) | `MainActivity.kt`, `DepartureScreen.kt` (station header, refresh, list), `DepartureCard.kt` (one departure), `StopSearchBox.kt` (search bar and suggestions, drawn over the departures), `StopSearchActions.kt` (its callbacks), `ui/theme/*` |
| ViewModel | `DepartureViewModel.kt`: holds `state` (`StateFlow<DepartureUiState>`), loads on creation, `refresh()`. Also holds `DEFAULT_STOP_ID`. The loader and dispatcher are constructor arguments so tests can pass fakes. `StopSearchViewModel.kt`: holds the search `text`, `state` and `selectedStop` as Compose state (so fast typing never loses a letter), and the stop list. |
| UI state | `DepartureUiState.kt`: sealed `Loading` / `NoDepartures` / `Loaded` / `Failed`, plus `toUiState()`, `canRefresh()`, `refreshingState()`, `updatedText()`. `StopSearchUiState.kt`: sealed `Hidden` / `Loading` / `NoMatches` / `Suggestions` / `Failed`, plus `toSearchUiState()` |
| Repository | `DepartureRepository.kt`: `loadDepartureBoard()` returns a `Result<DepartureBoard>`. `StopList.kt`: `loadStops()` returns a `Result<List<Stop>>` |
| Domain logic (pure) | `ServiceQuery.kt` (4am service-day rollover), `DepartureFilter.kt` (next N pickups, skips departures that have already left), `LiveStatus.kt` (delay/cancelled text, and `statusLevel()` for its colour), `DepartureRow.kt` (row mapping, `destinationText()`, `platformLabel()`, `departureText()` for the log, wraps times past 24:00 back to the normal clock), `PlatformLookup.kt` (`platformsByStop()`), `RouteLookup.kt` (`routeLabel()`, `routeLabelsByRoute()`), `LoadError.kt` (`loadErrorFor()`: failure → message), `StopList.kt` (`Stop`, `toStops()`: tells train stations, platforms and stand-alone stops apart; `stopLabel()`: "2419 · Mangere College"), `StopSearch.kt` (`searchStops()`: search by name, stop number or both) |
| Network | `AtApiClient.kt` (singleton Retrofit, `https://api.at.govt.nz/`), `AtApiService.kt` (endpoints: all stops, stop, stoptrips, tripupdates, route; plus Gson data classes) |
| Persistence | None |

## Data flow

1. `MainActivity` gets `DepartureViewModel` via `by viewModels()` and shows its `state`
   (`collectAsState()`). The ViewModel starts in `Loading` and, when created, calls
   `loadDepartureBoard(DEFAULT_STOP_ID)` on `Dispatchers.IO` in `viewModelScope`.
   Rotation keeps the same ViewModel, so the board isn't reloaded.
2. `loadDepartureBoard` makes these calls in sequence:
   - `getStop` gets the stop name.
   - `getStopTrips` uses the date and start hour from `serviceQueryFor(now)`.
     `nextDepartures()` then keeps the next 3 pickups that haven't left yet.
     AT replies 404 when the stop has no trips in the window; `isNoTripsResponse()`
     turns that into an empty list (→ No departures).
   - `getTripUpdates` fetches live updates for those trip IDs, and `liveStatusByTrip()`
     turns them into a map by trip.
   - `platformsByStop()` calls `getStop` once per distinct departure `stop_id` to get
     its `platform_code` (null for bus stops).
   - `routeLabelsByRoute()` calls `getRoute` once per distinct `route_id`. The label is
     `route_short_name` only when `route_type` is 3 (bus), otherwise null.
   - A failed platform or route lookup just means no label; the board still loads.
3. Each trip goes through `toDepartureRow(trip, live, platform, route)` to build the
   `DepartureBoard`. Each row is a `DepartureCard`: time on the left, `destinationText()`
   (route if any, then destination, on one line) with the coloured status below it, and
   `platformLabel()` in a pill on the right. Green: on time. Amber: 1 to 4 min late, or
   early. Red: 5+ min late or cancelled. Grey: no live data.
4. Any other failure is logged and returned as `Result.failure` (cancellation is rethrown,
   not treated as an error).
5. `toUiState(result, nowMillis, previous)` produces `Loaded`, `NoDepartures`, or `Failed(loadErrorFor(e))`:
   `IOException` (no internet, timeout) → "No internet connection", `HttpException` (AT
   error code) → "Couldn't reach Auckland Transport", anything else → "Something went
   wrong". The ViewModel updates `state` and `DepartureScreen` recomposes.
6. Pulling down, or the icon beside the station name, calls `viewModel.refresh()`. A board
   already on screen stays there while refreshing (`Loaded.isRefreshing`), and if the refresh
   fails it still stays, with the error above it (`Loaded.refreshError`). With no board, the
   screen shows `Loading`. Nothing happens unless `canRefresh(state)`, so repeated taps never
   start parallel loads.

### Stop search

1. The first letter typed downloads AT's whole stop list (`loadStops()`). It's kept in
   `StopSearchViewModel` while the app is open, so later searches need no download. A failed
   download shows the error with "Try again".
2. Each change to the text runs `searchStops()` and shows up to 20 suggestions, as
   `stopLabel()` text. Many stops share a name, so the number always comes first.
3. Tapping a suggestion sets `selectedStop`, puts its label in the box and hides the list.
   Editing the text forgets the choice. The ✕ and the Back button clear the box.
4. The departures don't use `selectedStop` yet. They stay on `DEFAULT_STOP_ID`.

## Known limitations / planned work

- The stop ID is hard-coded (`DEFAULT_STOP_ID` in `DepartureViewModel.kt`). The committed
  default is Maungawhau train station (`136-2d5b76e2`), served by both train lines
  (East–West and Onehunga–West). To test a bus stop, temporarily change it to Mangere
  College (`2419-9c55e172`) and don't commit that change.
- Live updates for buses are assumed to match by `trip_id` like trains (not yet confirmed
  with real bus data). If they don't match, the row shows no live status.
- A failed live-updates call fails the whole board (only platform and route lookups are
  optional).

## Tests

- Unit tests in `app/src/test/` cover each pure function: `ServiceQueryTest`,
  `DepartureFilterTest`, `LiveStatusTest`, `DepartureRowTest`, `DepartureUiStateTest`, `LoadErrorTest`,
  `AtApiServiceTest`, `PlatformLookupTest`, `RouteLookupTest`, `StopListTest`, `StopSearchTest`.
- `DepartureViewModelTest` and `StopSearchViewModelTest` use a fake loader and `kotlinx-coroutines-test`
  (`StandardTestDispatcher` set as Main) to check loading, errors, refresh and search.
- Tests use fixed sample JSON copied from real AT responses, never live network calls.
- Screen tests (`DepartureScreenTest.kt` and `StopSearchBoxTest.kt` in `app/src/androidTest/`)
  draw `DepartureScreen` and `StopSearchBox` with fixed states via `createComposeRule`. No network. (The v2 rule needs Compose 1.11+; the
  current BOM gives 1.10.4.)
- Smoke test (`.maestro/smoke.yaml`, Maestro) opens the real app against live AT data and passes
  on the station name ("Maungawhau") or "No departures to show". It also taps Refresh and
  rotates to landscape and back, checking the board stays on screen.
- Offline test (`.maestro/offline.yaml`, Maestro) turns on airplane mode, pulls to refresh and
  checks the board stays with the error message, then recovers. Skipped when nothing is running.
- Search test (`.maestro/search.yaml`, Maestro) searches by name and number, taps a suggestion
  and clears the box. It types through `.maestro/helpers/type-in-search.yaml`, which closes the
  emulator keyboard's stylus tutorial if it pops up.
- Run all of them with `./scripts/check.sh --device`.
- When adding logic, keep it in pure top-level functions with a matching unit test.

## Handoff notes

`claude/handoff-next-steps.md` lists what's done and what's next. Update it after each
feature is merged.

## How to work with me
- I'm not an app developer. Explain things simply, in plain English.
- Always show me the code and wait for my "yes" before committing anything.
- One new branch per feature. A feature's unit tests go on the same branch
  as a separate commit.
- Read a file before suggesting changes to it. Only open the files needed.
- Don't run the Gradle commands. I run them myself and paste in only the
  error if one fails.
