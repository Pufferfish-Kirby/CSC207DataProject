# CSC207 Data Project — Spotify Charts Explorer

A Java 22 / Swing desktop app (Maven) where a music fan explores Spotify chart history: song chart
history, comparing two songs, artist stats, and AI-written summaries of chart runs. School project
for CSC207 (team: Eva, James, Oliver, Miyuki). `README.md` holds the user stories and use cases;
keep it in sync when a use case changes.

Course reference material is copied into **`docs/course-notes/`**. That folder is git-ignored, so
it only exists on machines where someone copied it. If it's missing, clone
https://github.com/Pufferfish-Kirby/207-course-notes and read the same filenames there. The
summary below is the working rulebook;
**before designing a new use case or answering an architecture question, read the relevant chapter**:

| Need | Read |
|---|---|
| SOLID (SRP/OCP/LSP/ISP/DIP) with examples | `docs/course-notes/09-design-principles.md` |
| Why layers, MVC vs MVP vs CA | `docs/course-notes/10-introduction-to-layered-architectures.md` |
| Clean Architecture engine, 7-step flow, main component | `docs/course-notes/11-clean-architecture.md` (+ `images/Clean_Architecture_Typical_Scenario_Diagram*.png`) |
| Observer (View↔ViewModel), Strategy, Factory, Builder, Facade, Adapter | `docs/course-notes/12-design-patterns.md` |
| Extract Method, Builder/Factory refactors | `docs/course-notes/13-refactoring-techniques.md` |
| Swing layout and listeners | `docs/course-notes/04-GUIs-with-swing.md` |
| User stories / use case format | `docs/course-notes/08-program-specification.md` |
| Checkstyle, Javadoc | `docs/course-notes/code-style-and-documentation.md` |
| Web APIs, JSON, files | `docs/course-notes/apis-json-and-files.md` |

## Commands

```bash
mvn verify                # checkstyle (validate phase) + compile + tests; must pass before pushing
mvn spotless:apply        # auto-format to Google Java Style (run this, don't hand-format)
mvn spotless:check        # verify formatting without changing files
mvn test                  # tests only
mvn exec:java             # run app.Main
```

Checkstyle runs in the `validate` phase and **fails the build** on any violation (Google style,
Checkstyle 10.26.1, config in `checkstyle/google_checks.xml`). Spotless does not add Javadoc or
braces — fix those by hand after formatting. After editing a file on Windows, re-run
`mvn spotless:apply` (line endings).

## Architecture: Clean Architecture + SOLID (required)

The one rule is the **Dependency Rule**: source-code dependencies point inward only. Inner layers
never import outer ones. Information flows outward through interfaces (Dependency Inversion).

```
Frameworks & Drivers   view/ (Swing, JFreeChart), data_access/ (CSV, Claude API client)
Interface Adapters     interface_adapter/<feature>/  Controller, Presenter, ViewModel
Use Cases              use_case/<feature>/           Interactor, InputData, OutputData,
                                                     InputBoundary, OutputBoundary,
                                                     DataAccessInterface
Entities               entity/                       Song, Artist, ChartEntry, ...
Main component         app/                          builds and wires everything
```

Packages (under `src/main/java`): `entity`, `use_case.<feature>`, `interface_adapter.<feature>`,
`data_access`, `view`, `app`, with snake_case feature names such as `use_case.explain_song`
(the course's convention; the team switched to it in PR #1 and loosened Checkstyle's
`PackageName` rule to allow underscores). Method names need a lowercase second character
(`getX`, not `aX`). Test method names may use underscores.

**Entities are shared by every feature** (`Song`, `ChartEntry`, `ChartHistory`). Don't change an
existing method's meaning or a record's components, since other teammates' branches build on
them; add a new method instead. `ChartHistory` has two kinds of numbers: all-time
(`bestRank()`, `daysCharted()`, from Spotify's cumulative columns) and recorded
(`bestRecordedRank()`, `recordedDays()`, trend, moves, only our 60 days). One
`data_access.CsvChartDataAccessObject` implements every feature's chart interface.

Flow of one interaction (never return values to the controller):
View → Controller → InputBoundary (Interactor) → DataAccessInterface → Entities →
OutputBoundary (Presenter) → ViewModel → View.

Rules:
- **Entities** know nothing about Swing, CSV, HTTP, or any other layer. They enforce business rules.
- **Interactors** depend only on entities and interfaces defined in `use_case`. They never touch
  Swing, `java.io` files, or the Claude SDK directly.
- **Interfaces belong to the layer that uses them.** `DataAccessInterface` lives in `use_case`,
  implemented in `data_access`. `OutputBoundary` lives in `use_case`, implemented by the Presenter.
- **Controllers** convert raw UI input to InputData and call the InputBoundary. **Presenters** turn
  OutputData into strings/numbers in the ViewModel. **Views** only read ViewModels.
- **InputBoundary methods return `void`.** Results never return to the controller; the interactor
  hands an OutputData to the OutputBoundary (presenter), including failures
  (`prepareSuccessView(...)` / `prepareFailView(String error)`).
- **Data Access creates Entities** from raw rows; interactors receive entities, never CSV records.
- **View ↔ ViewModel uses the Observer pattern** (course ch. 12): a ViewModel holds a `State`
  object and a `java.beans.PropertyChangeSupport`; the Presenter updates the state and calls
  `firePropertyChanged()`; the View implements `PropertyChangeListener` and redraws in
  `propertyChange(evt)`. Views implement `ActionListener` and call only their Controller.
- Only `app.Main` (and per-use-case builders it calls) may use `new` on concrete classes across
  layers. Tests wire in in-memory fakes of `DataAccessInterface` instead of reading real CSVs.
- External libraries (Claude SDK, JFreeChart, commons-csv) are *details*: wrap them behind an
  interface so a use case could swap or fake them.

SOLID checklist when reviewing or writing a class:
- **SRP** — one reason to change (one actor). Don't mix parsing, business rules, and display.
- **OCP** — extend via new classes/interfaces (e.g. a new `RankingStrategy`), don't edit working code.
- **LSP** — implementations of an interface honor its documented contract.
- **ISP** — small, focused interfaces; don't make a use case depend on methods it doesn't use.
- **DIP** — depend on abstractions; constructor-inject dependencies.

Design patterns from chapter 12 are fine where they remove real duplication (Strategy for
tie-break/ranking logic, Factory/Builder for view-model construction) but don't add them for show.

## Code style (enforced by the build)

- Google Java Style, 2-space indent, 100-col lines. Run `mvn spotless:apply`.
- Javadoc on every public class and method (checkstyle `MissingJavadoc*`).
- No magic numbers: use `static final` constants (`UPPER_SNAKE_CASE`). Braces on every `if`/loop.
- Classes `UpperCamelCase`, methods/vars `lowerCamelCase`. Clean as you code: leave touched code
  cleaner, and cover new behavior with a JUnit 5 test.
- Use case classes follow the naming in README: `CompareSongsInteractor`, `CompareSongsController`,
  `CompareSongsPresenter`, `CompareSongsViewModel`, `CompareSongsView`.

## Data (`data/`, tracked in git on purpose — school project)

Why the data looks the way it does (and the trade-offs) is recorded in **`docs/DECISIONS.md`**.
Read it before changing data, scope, or a library choice, and add a new entry for any new decision.
Write that file in plain language with no unexplained acronyms; the team uses it as study notes.

Source: Kaggle `gonzalopezgil/spotify-charts-daily-updated`, exported to CSV. The Python scripts that
produced it were deleted after validation. Chart files were trimmed to **4 countries: `ca` (default),
`global`, `us`, `gb`**. Don't rewrite the data files (git keeps every version). Parse with
**commons-csv** (titles contain commas and quotes), not `split(",")`. Total `data/` is about 118 MB.

| File | Rows | Key columns |
|---|---|---|
| `charts_songs_daily.csv` | 48,000 (200/day × 60 days × 4 countries) | date, country, rank, uri, artist_names, track_name, label, peak_rank, previous_rank, days_on_chart, streams, consecutive_days, entry_status, peak_date, entry_rank, entry_date, release_date, artist_uris |
| `charts_artists_daily.csv` | 48,000 | date, country, rank, uri, artist_name, peak_rank, previous_rank, days_on_chart, consecutive_days, entry_status, peak_date, entry_rank, entry_date |
| `charts_albums_weekly.csv` | 7,200 (9 weeks) | date, country, rank, uri, album_name, artist_names, label, peak_rank, previous_rank, weeks_on_chart, entry_status, release_date, artist_uris |
| `songs.csv` / `artists.csv` / `albums.csv` | 217k / 74k / 26k | metadata, not trimmed (`artists.csv` has monthly_listeners and ranks) |
| `artwork.csv` | 311,736 | uri, type (`song`/`album`/`artist`), image_url, last_seen_date |
| `links.csv` | 147,682 | spotify_uri → YouTube ids (unused so far) |

Verified facts (checked 2026-11-16, 0 malformed rows):
- All 4 countries cover the same dates: daily `2026-09-10..2026-11-08` (60 days), album weekly
  `2026-09-10..2026-11-05` (9 weeks). History is short. Use the all-time `peak_rank`, `peak_date`
  and `days_on_chart` columns for long-run stats.
- Country codes are lowercase: `ca`, `global`, `us`, `gb`. Default the UI to `ca`.
- **No genre column exists in any file.** Genres come from iTunes Search (DECISIONS #15).
- Duplicate IDs: 20 songs appear under 2 uris with the same title and artist. `songs.csv.all_uris`
  (pipe-delimited) groups all of them under one `track_uri`. Normalize to `track_uri` in the data
  access layer, and on a day where both versions charted, keep the better rank (DECISIONS #16).
- Join keys are full Spotify URIs: chart `uri` ↔ `songs.track_uri` ↔ `artwork.uri` (type `song`);
  artist chart `uri` ↔ `artists.artist_uri` ↔ `artwork.uri` (type `artist`).
- `charts_songs_daily` is self-contained (it carries track_name and artist_names), so don't require
  `songs.csv`, which lacks some charted songs. `artwork.csv` covers nearly all of them.
- **Multi-artist fields are pipe-delimited**: `artist_names` = `Tyler, The Creator|Kali Uchis`,
  `artist_uris` = `spotify:artist:...|spotify:artist:...`. Split on `\|`.
- `entry_status` values: `NEW_ENTRY`, `RE_ENTRY`, `MOVED_UP`, `MOVED_DOWN`, `NO_CHANGE`.
- The same title can map to several `uri`s (re-releases, remixes). Identify songs by `uri`.

## External APIs (verified 2026-11-16)

1. **Anthropic Java SDK** — `com.anthropic:anthropic-java:3.8.0` (Maven Central, current). Explains a
   song's chart run (James's feature). `Main` reads `ANTHROPIC_API_KEY` with
   `data_access.EnvFileSettings` (real environment variable first, then `.env`; DECISIONS #23) and
   passes it to both the proxy and the generator; never call `System.getenv` for it. It sits
   behind `use_case.explain_song.SongInsightGenerator`. Model `claude-opus-5-5` at effort `MEDIUM`
   (thinking is always on for this model; never send disabled thinking or a budget, both are 400s).
   **Every AI call goes through `data_access.SongInsightProxy`** (Proxy pattern): it checks the key,
   reuses saved answers for the same facts and question, and allows one request at a time. `Main`
   wraps `ClaudeSongInsightGenerator` in it; never wire the real generator in directly.
   Switching to `claude-haiku-5-5` is the user's call, not ours. Check `stopReason` for refusal.
   Catch the SDK's typed exceptions (`com.anthropic.errors.*`: `UnauthorizedException`,
   `RateLimitException`, `AnthropicIoException`, base `AnthropicServiceException`) and turn them
   into a short message. Never show a stack trace in the UI.
2. **JFreeChart** — `org.jfree:jfreechart:1.5.6` (current). Line chart for rank history, bar chart
   for comparisons; embed via `ChartPanel` in Swing. Lives in `view/` only.
3. **Cover art needs no API.** `artwork.csv` has direct `i.scdn.co` image URLs (spot-checked: HTTP
   200 `image/jpeg`). Load with `ImageIO.read(URL)` off the Swing thread and cache it.
4. **iTunes Search API** (`https://itunes.apple.com/search?term=...&entity=song&country=CA`): free,
   no key. Source of **genre** (`primaryGenreName`), since no CSV has genres. Rate-limited (roughly
   20 calls per minute), so cache results and never look up hundreds of songs at once. Matches by
   name, not Spotify ID, so check that the artist matches. Lives behind a use-case interface
   (for example `GenreDataAccessInterface`) in `data_access/`.
5. **Spotify Web API: not used** (DECISIONS #17). Duplicate IDs are resolved from
   `songs.csv.all_uris`: map any uri to its `track_uri`.
6. **commons-csv 1.14.1** for the dataset; **dotenv-java 3.2.0** (only inside `EnvFileSettings`)
   for `.env`; **JUnit 5.10.2** for tests. **org.json** (already in `pom.xml`) is for web API
   responses and for saving app data (favourites, DECISIONS #22). The course also teaches OkHttp;
   add it only if a feature actually calls a web API.

## Secrets and safety

- `.env` (Kaggle key and `ANTHROPIC_API_KEY`) is git-ignored and must never be read, printed, or
  committed. A project hook (`.claude/hooks/guard-env.mjs`) blocks Claude from reading it. To check
  a key, run `EnvFileSettings` in a throwaway test that prints only found/not found, the `sk-ant-`
  prefix check and the length. Never put a key in source code.
- GitHub rejects files over 100 MB. After the trim, the largest data file is `songs.csv` at about
  42 MB. Don't add files that push past that.

## Working agreement

- Don't commit or push unless asked. Run `mvn verify` before saying work is done.
- Prefer the smallest change that fits the architecture; if a change needs an inner layer to import
  an outer one, the design is wrong — add an interface instead.
- **Check before editing, not after.** Before changing code, check the plan against the Dependency
  Rule and each SOLID letter (especially LSP when moving logic between an interface's
  implementations). Say what was checked.

## Lessons learned (self-updating)

This file learns. **Whenever Claude makes a mistake, has a lapse in judgement, or notices a weird
pattern it missed earlier, it adds an entry here in the same session**, without being asked, and
it may also fix the rule above that should have prevented it. Keep each entry short and plain:
what went wrong, why, and the rule that prevents it next time. Newest first.

- **2026-11-30: Committed on a red build.** While building favourites, one shell call ran
  `mvn verify` and then `git commit` with no check in between, so a commit went in while
  Oliver's `MilestoneDemoTest` failed (it expected exactly four tabs). A follow-up commit fixed
  it. Rule: chain commits on the build's result (`mvn verify && git commit ...`), and when a
  feature adds a tab or changes shared wiring, search the tests for the old value
  (`grep -rn "Explain a song" src/test`) before running the suite.
- **2026-11-23: Two branches each wrote their own entities.** Explain-song and compare-songs both
  created `Song`/`ChartEntry`/`ChartHistory`, with a same-named `bestRank()` meaning "all-time"
  in one and "in our 60 days" in the other, so merging needed a rewrite rather than a pick-a-side.
  Also, after moving packages, `mvn test-compile` without `clean` reported success from stale
  classes. Rules: before writing a new entity, check `main` and open PRs for one that already
  exists and extend it; after renaming or moving packages, build with `mvn clean ...`.
- **2026-11-20: Edited before checking SOLID.** Removed the API key check from
  `ClaudeSongInsightGenerator` because the new proxy would do it. Alone, the class could then
  crash instead of throwing `InsightUnavailableException`, breaking its interface's promise (LSP).
  Caught only when the user asked "did you double check?". Rule: every implementation of an
  interface must keep the interface's promise on its own, even if a wrapper usually protects it.
- **2026-11-16 (caught 2026-11-20): Chart rules sat in the use case layer.** Trend, biggest moves
  and totals were written in `use_case.explain_song.SongFactsCalculator` instead of the `ChartHistory`
  entity. Rules about a chart run that any feature would agree on are enterprise rules and belong
  in `entity/`. Rule: before putting logic in a use case, ask "would this still be true if this
  screen did not exist?" If yes, it goes in an entity.
