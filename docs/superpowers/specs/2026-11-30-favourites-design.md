# Favourite songs: design

Date: 2026-11-30. Owner: James.

## Why

A TA suggested a favourites feature, and it gives the project a real example of **data
persistence**: a list the fan builds up and trims over time, saved to a file and loaded again
the next time the app starts. That goes further than the existing "Save pair" bookmark, which
keeps a single slot and replaces it on every save. It follows the course notes' "Saving and
loading your data" pattern (`docs/course-notes/apis-json-and-files.md`): turn objects into JSON,
write the file, read it back on start-up.

## User story and use case (to add to README)

**User story:** As a music fan, I want to keep a list of favourite songs that is still there the
next time I open the app, so that I can quickly check how they are doing on the charts.

**Use case: Keep favourite songs (James)**

- **Primary actor:** music fan. **Precondition:** chart data is loaded.
- **Main success scenario:**
  1. When the app starts, the Favourites tab loads the saved favourites and shows each one with
     its latest recorded rank (and that date) and its all-time best rank in the selected market.
     The market defaults to Canada.
  2. The fan types a full title or keywords and clicks **Find**. The system lists matching songs
     as "title – artists (release year)", exact titles first, up to 50 choices.
  3. The fan picks one and clicks **Add favourite**. The system saves the list to the file
     straight away and shows the updated list, newest first.
  4. The fan selects a favourite and clicks **Remove**. The system saves the shorter list and
     shows it.
  5. Changing the market redraws the ranks for that market. The saved file does not change.
- **Extensions:**
  - 2a. The search box is empty → "Enter a song title or keywords."
  - 2b. Nothing matches → "No songs match: <text>"
  - 3a. The song is already a favourite → "<title> is already in your favourites." Nothing is saved.
  - 1a. A favourite has no chart data in the selected market → its row says "not charted in
    <market>" and it stays in the list.
  - 1b. The favourites file cannot be read (damaged or edited by hand) → "Couldn't read your
    favourites file (<path>). Fix or delete it to start over." The list is empty and Add and
    Remove are disabled, so the damaged file is never overwritten.
  - 3b/4a. Saving fails (disk full, no permission) → "Couldn't save favourites: <short reason>."
    The list on screen and the file on disk stay as they were before the click.
- **File:** `~/.spotify-charts-explorer/favourites.json`, next to the comparison bookmark.

## Goals, non-goals, anti-goals

- **Goals:** add, remove and list favourite songs; they survive a restart; the code shows clean
  persistence: the use case depends on an interface, the JSON file is one swappable
  implementation, and tests use an in-memory one.
- **Non-goals (for now):** favourite artists; ★ buttons in the other tabs; opening a favourite in
  Song history; sorting options; notes or ratings; sharing or syncing between computers.
- **Anti-goals:** losing the fan's favourites (a half-written file, or overwriting a damaged one);
  writing anything into `data/` or the repo; changing any teammate's tab.

## Approaches considered

- **Where favourites are added:** (A) a separate Favourites tab, (B) a ★ in Song history plus the
  tab, (C) a ★ in every tab. **Picked A:** everything stays in James's code, and a ★ elsewhere
  can later call the same controller.
- **File format:** (1) JSON with `org.json`, (2) CSV with `commons-csv`, (3) a `.properties` file
  like the bookmark. **Picked 1:** it is the course notes' own persistence example, and
  `org.json` is already a dependency (version 20260814, used by the iTunes genre lookup).
  `.properties` was dropped because a growing list turns into awkward numbered keys.

## Design

Dependency Rule: every arrow points inward. The use case owns both interfaces it needs.

- **Entity `entity.FavouriteSongs`:** an ordered list of `Song`, newest first, with no two songs
  sharing a `uri`. `add(Song)` reports whether it was added (false if already there);
  `remove(String uri)`; `contains(String uri)`; `songs()` returns an unmodifiable list. "No
  duplicates" stays true whatever the screen, so it lives in the entity.
- **Use case `use_case.favourites`:**
  - `FavouritesDataAccessInterface`: `FavouriteSongs load() throws IOException` (empty when no
    file exists yet) and `void save(FavouriteSongs favourites) throws IOException`.
  - `FavouritesChartDataAccessInterface`: `searchSongsByTitle(String query)` and
    `findChartHistory(String songUri, String country)`. `CsvChartDataAccessObject` implements it,
    keeping the rule that one CSV data access object serves every feature.
  - `FavouritesInputBoundary` (all `void`): `show(market)`, `search(query, market)`,
    `add(song details, market)`, `remove(uri, market)`. One interactor with several actions
    follows the `ComparisonBookmarkInteractor` precedent.
  - `FavouritesInteractor`, `FavouritesInputData`, `FavouritesOutputData` (one row per favourite:
    uri, title, artists, latest rank and date or "not charted", all-time best rank; plus search
    choices and a message), `FavouritesOutputBoundary` with `prepareSuccessView` /
    `prepareFailView(String error)`.
  - If `load()` failed at start-up, the interactor remembers it and refuses add and remove with
    the 1b message, so a damaged file is never replaced.
- **Interface adapters `interface_adapter.favourites`:** `FavouritesController`,
  `FavouritesPresenter` (formats "#4 on 2026-11-08", "not charted in Canada", "best #1"),
  `FavouritesState`, `FavouritesViewModel extends ViewModel<FavouritesState>`.
- **Data access `data_access.JsonFavouritesStore`:** implements `FavouritesDataAccessInterface`
  with `org.json`. File shape:
  ```json
  { "version": 1,
    "favourites": [
      { "uri": "spotify:track:…", "title": "Golden", "artists": "HUNTR/X|EJAE",
        "releaseDate": "2025-06-20" } ] }
  ```
  It saves all four `Song` parts, so the list can be drawn without looking each song up again.
  `releaseDate` may be `null`. It writes a temporary file in the same folder and then renames it
  over the old one, like `FileComparisonBookmarkStore`. It reads with UTF-8. A missing file means
  an empty list. Bad JSON or a missing field throws `IOException`.
- **View `view.FavouritesView`:** search field + **Find**, a choices list, **Add favourite**, a
  market selector, the favourites list, **Remove** (enabled only when a favourite is selected),
  and a message line. It reads only the view model and calls only the controller.
- **Main:** builds the store at the path above and adds a fifth tab, "Favourites", after the
  other four. It shows the saved list as soon as the window opens.

## Tests

- `FavouriteSongs`: no duplicates, newest first, remove, unmodifiable list.
- `FavouritesInteractor` with in-memory fakes of both interfaces: each scenario and extension
  above, including "load failed → add refused" and "save failed → list unchanged".
- `JsonFavouritesStore` with `@TempDir`: round trip; missing file → empty; bad JSON → exception;
  titles with commas, quotes and accents; a failed write leaves the old file intact.
- Presenter formatting. Plus a throwaway check against the real `data/` CSVs.

## Docs to update

- README: the user story and use case above.
- DECISIONS: a new entry, "Save favourite songs as JSON", with its good and bad sides, numbered
  with the next free number when it merges (`main` ends at 21; the `.env` branch will take 22).
- CLAUDE.md: allow `org.json` for saving files as well as web APIs; add a Feature status row.

## Process

Build on a new branch, `feature/favourites`, from the current `origin/main`, in a separate
worktree, so the uncommitted `.env` work on `feature/env-api-key` is untouched. `mvn verify`
must pass. Nothing is committed or pushed without James asking.

## Calls I made (check these)

1. One market selector for the whole tab, not a saved market per favourite.
2. Newest favourites first, and no limit on how many.
3. The file saves the song's title, artists and release date as well as its URI.
4. A damaged file disables Add and Remove instead of being replaced.
5. One interactor with four actions, following the bookmark precedent, not four separate use
   cases.
6. The use case is listed under James in the README.

## Left to the builder

Exact Swing layout and components (list vs. table), how the add input carries the chosen song's
details from the search results, and the exact wording of the formatted dates.
