# Favourite Songs Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a fifth "Favourites" tab where a fan finds songs, adds and removes favourites, and
finds the list again after restarting, saved as JSON.

**Architecture:** This is a new `favourites` use case through every Clean Architecture layer.
`FavouriteSongs` (entity) holds the no-duplicates rule. `FavouritesInteractor` depends only on two
interfaces it owns: a store (`JsonFavouritesStore` with `org.json`, faked in memory in tests) and
the shared chart lookup (`CsvChartDataAccessObject`).

**Tech Stack:** Java 22, Swing, `org.json` 20260814 (already in `pom.xml`), JUnit 5.10.2, Maven
with Checkstyle and Spotless.

**Spec:** `docs/superpowers/specs/2026-11-30-favourites-design.md`

## Global Constraints

- Work in a new worktree on branch `feature/favourites`, created from `origin/main`. Never touch
  the main folder, where `feature/env-api-key` has uncommitted work.
- No new dependencies. `org.json` is already declared at version `20260814`.
- File path: `~/.spotify-charts-explorer/favourites.json` (`System.getProperty("user.home")`).
- Dependency Rule: `entity` imports nothing outside the JDK. `use_case.favourites` imports only
  `entity` and itself. Only `app.Main` uses `new` across layers.
- Every `FavouritesInputBoundary` method returns `void`. Results go to `FavouritesOutputBoundary`.
- Don't edit any teammate's view, presenter or interactor. `CsvChartDataAccessObject` gets only a
  new `implements` clause. Its methods already exist.
- Google Java Style. Javadoc on every public class and method. No magic numbers (use `static final`).
  Braces on every `if`. Run `mvn spotless:apply` after editing (Windows line endings).
- Exact user-facing copy, from the spec:
  - `Enter a song title or keywords.`
  - `No songs match: <text>`
  - `<title> is already in your favourites.`
  - `not charted in <market display name>`
  - `Couldn't read your favourites file (<path>). Fix or delete it to start over.`
  - `Couldn't save favourites: <reason>.`
- Search choices are capped at 50 (`MAX_CHOICES`). Favourites are listed newest first, with no limit.
- Don't commit or push unless James says so (`CLAUDE.md`). Each task ends with a green `mvn verify`.
  Commit commands are written out for when James okays them.

## Review Focus

1. **A query that is only spaces** → treated as empty and shows `Enter a song title or keywords.`
   (Task 3, `search_blankQuery_asksForInput`).
2. **A song with a null release date or blank artist names** → the choice label drops `(year)`,
   and the store saves and reloads `releaseDate: null` (Task 2
   `roundTrip_keepsNullReleaseDate`; Task 4 `choiceLabel_withoutReleaseDate_omitsYear`).
3. **A hand-edited file with a repeated uri or extra fields** → loads, keeps the first copy of each
   uri, and ignores unknown fields (Task 2 `load_handEditedFile_dropsDuplicatesIgnoresExtras`).
4. **A double click on Add** → the second click reports the duplicate, and the file holds the song
   once (Task 3 `add_twice_reportsDuplicateAndSavesOnce`).
5. **The first save on a fresh computer** → creates `~/.spotify-charts-explorer/` (Task 2
   `save_createsMissingFolder`).

---

### Task 1: `FavouriteSongs` entity (plus worktree setup)

**Files:**
- Create: `src/main/java/entity/FavouriteSongs.java`
- Test: `src/test/java/entity/FavouriteSongsTest.java`
- Move: the spec and this plan into the worktree's `docs/superpowers/`

**Interfaces:**
- Consumes: `entity.Song(String uri, String title, String artistNames, LocalDate releaseDate)`
- Produces:
  - `public final class FavouriteSongs`
  - `FavouriteSongs()`
  - `FavouriteSongs(List<Song> newestFirst)`: keeps the first song for each repeated uri
  - `boolean add(Song song)`: inserts at the front; returns false if the uri is already present
  - `boolean remove(String uri)`
  - `boolean contains(String uri)`
  - `List<Song> songs()`: an unmodifiable copy, newest first

- [ ] **Step 0: Create the worktree.**

  Run from the main folder:

  ```bash
  git fetch origin
  git worktree add -b feature/favourites "../CSC207DataProject-favourites" origin/main
  mkdir -p "../CSC207DataProject-favourites/docs/superpowers/specs" "../CSC207DataProject-favourites/docs/superpowers/plans"
  mv docs/superpowers/specs/2026-11-30-favourites-design.md "../CSC207DataProject-favourites/docs/superpowers/specs/"
  mv docs/superpowers/plans/2026-11-30-favourites.md "../CSC207DataProject-favourites/docs/superpowers/plans/"
  ```

  Expected: `git -C ../CSC207DataProject-favourites branch --show-current` prints
  `feature/favourites`. All later paths are relative to the worktree.

- [ ] **Step 1: Write the failing tests** in `FavouriteSongsTest`:
  - `add_putsNewestFirst`: add A, then B → `songs()` equals `[B, A]`.
  - `add_duplicateUri_returnsFalseAndKeepsOne`: add A twice → the second call returns `false`;
    `songs().size() == 1`.
  - `remove_existing_returnsTrue_missing_returnsFalse`.
  - `contains_reportsByUri`.
  - `constructor_dropsLaterDuplicates`: `new FavouriteSongs(List.of(a, b, aAgain))` →
    `songs()` equals `[a, b]`.
  - `songs_isUnmodifiable`: `assertThrows(UnsupportedOperationException.class, () -> f.songs().add(c))`.

  Use `new Song("spotify:track:a", "Golden", "HUNTR/X|EJAE", LocalDate.of(2025, 6, 20))` style fixtures.

- [ ] **Step 2: Run** `mvn -q test -Dtest=FavouriteSongsTest`. Expected: compilation FAIL
  (`FavouriteSongs` missing).
- [ ] **Step 3: Implement `FavouriteSongs`** with a `LinkedHashMap<String, Song>` or a list plus
  uri checks. Make `songs()` return `List.copyOf(...)`.
- [ ] **Step 4: Run** `mvn -q test -Dtest=FavouriteSongsTest`. Expected: PASS.
- [ ] **Step 5: Checkpoint.** Run `mvn spotless:apply && mvn verify`. Expected: BUILD SUCCESS.
  Commit when okayed: `git add src docs && git commit -m "Add FavouriteSongs entity"`.

### Task 2: Use case interfaces and `JsonFavouritesStore`

**Files:**
- Create: `src/main/java/use_case/favourites/FavouritesDataAccessInterface.java`
- Create: `src/main/java/use_case/favourites/FavouritesChartDataAccessInterface.java`
- Create: `src/main/java/data_access/JsonFavouritesStore.java`
- Modify: `src/main/java/data_access/CsvChartDataAccessObject.java` (class declaration only: add
  `FavouritesChartDataAccessInterface` to `implements`)
- Test: `src/test/java/data_access/JsonFavouritesStoreTest.java`

**Interfaces:**
- Consumes: `FavouriteSongs` (Task 1)
- Produces:
  - `FavouritesDataAccessInterface`:
    - `FavouriteSongs load() throws IOException`: an empty list if no file exists
    - `void save(FavouriteSongs favourites) throws IOException`: replaces the file only after a
      complete write
    - `String location()`: where favourites are kept, for messages
  - `FavouritesChartDataAccessInterface`:
    - `List<Song> searchSongsByTitle(String query)`
    - `Optional<ChartHistory> findChartHistory(String songUri, String country)`
  - `JsonFavouritesStore(Path file)`, which implements `FavouritesDataAccessInterface`

  File shape (from the spec):

  ```json
  {"version": 1, "favourites": [{"uri": "...", "title": "...", "artists": "A|B", "releaseDate": "2025-06-20"}]}
  ```

  `releaseDate` may be JSON `null`. Use `JSONObject.NULL` when writing.

- [ ] **Step 1: Write the failing tests** in `JsonFavouritesStoreTest`, each using `@TempDir Path dir`:
  - `load_missingFile_returnsEmpty`
  - `roundTrip_keepsOrderAndFields`: save `[B, A]` and load → equal songs in the same order.
    Titles include `Tyler, The Creator`, `"Quoted"` and `Beyoncé`.
  - `roundTrip_keepsNullReleaseDate`
  - `save_createsMissingFolder`: file `dir.resolve("new/sub/favourites.json")`
  - `load_badJson_throwsIOException`: file contains `{not json`
  - `load_missingField_throwsIOException`: an entry without `"uri"`
  - `load_unsupportedVersion_throwsIOException`: `"version": 2`
  - `load_handEditedFile_dropsDuplicatesIgnoresExtras`: two entries with the same uri plus an
    `"extra": 1` field → one song, and no exception
  - `save_failure_throwsAndLeavesNoTempFile`: the target path is an existing non-empty directory
    → `save` throws `IOException`, and the folder contains no leftover `favourites-*.tmp`. The
    old file stays intact because the store writes a temporary file first and then renames it.
    Task 3's `save_failure_keepsListUnchanged` covers the list side.
  - `location_isFilePath`: `location()` equals `file.toAbsolutePath().toString()`
- [ ] **Step 2: Run** `mvn -q test -Dtest=JsonFavouritesStoreTest`. Expected: compilation FAIL.
- [ ] **Step 3: Implement.**
  - Write the two interfaces, Javadoc on each method.
  - `JsonFavouritesStore` follows `FileComparisonBookmarkStore`: `Files.createDirectories`, a
    temporary file in the same folder, `Files.move(ATOMIC_MOVE, REPLACE_EXISTING)`, and
    `deleteIfExists(temp)` in `finally`. Use UTF-8 and `toString(2)`.
  - Wrap `JSONException` and `DateTimeParseException` in `IOException("Invalid favourites file.", cause)`.
  - Constants: `FORMAT_VERSION = 1`, plus the key names.
  - Add the `implements` clause to `CsvChartDataAccessObject`.
- [ ] **Step 4: Run** `mvn -q test -Dtest=JsonFavouritesStoreTest`. Expected: PASS.
- [ ] **Step 5: Checkpoint.** Run `mvn spotless:apply && mvn verify`. Expected: BUILD SUCCESS.
  Commit when okayed: `"Save favourite songs as JSON"`.

### Task 3: `FavouritesInteractor`

**Files:**
- Create in `src/main/java/use_case/favourites/`:
  - `FavouritesInputBoundary.java`
  - `FavouritesInputData.java`
  - `FavouritesOutputBoundary.java`
  - `FavouritesOutputData.java`
  - `FavouriteRow.java`
  - `FavouritesInteractor.java`
- Test: `src/test/java/use_case/favourites/FavouritesInteractorTest.java`

**Interfaces:**
- Consumes: Task 1 and Task 2 interfaces.
- Produces:
  - `record FavouritesInputData(String query, String songUri, String market)`. Static factories:
    - `forShow(String market)`
    - `forSearch(String query, String market)`
    - `forSong(String songUri, String market)`

    Unused fields are `""`. `market` is a `Country` code such as `"ca"`.
  - `FavouritesInputBoundary` (all `void`):
    - `show(FavouritesInputData)`
    - `search(FavouritesInputData)`
    - `add(FavouritesInputData)`
    - `remove(FavouritesInputData)`
  - `record FavouriteRow(Song song, Optional<ChartEntry> latest, OptionalInt bestRank)`: `latest`
    is `ChartHistory.latest()` and `bestRank` is `ChartHistory.bestRank()`. Both are empty when
    there's no history in the market.
  - `record FavouritesOutputData(String market, List<FavouriteRow> favourites, List<Song> choices, String message)`
  - `FavouritesOutputBoundary`:
    - `prepareSuccessView(FavouritesOutputData)`
    - `prepareFailView(String error)`: a message only; list and choices unchanged
    - `prepareUnreadableView(String error)`: empty list, Add and Remove disabled
  - `FavouritesInteractor(FavouritesDataAccessInterface store, FavouritesChartDataAccessInterface charts, FavouritesOutputBoundary presenter)`

  Behaviour:
  - The interactor keeps the current `FavouriteSongs`, the last search's choices, and a
    `boolean unreadable`.
  - `show` loads from the store the first time only.
  - `add` looks the uri up in the last choices.
  - `add` and `remove` change a copy (`new FavouriteSongs(current.songs())`) and save it. The
    field is replaced only after the save succeeds.
  - Every success output carries the whole current picture: market, rows recomputed for that
    market, choices and message.

- [ ] **Step 1: Write the failing tests**, using an in-memory fake store and a fake chart lookup
  written inside the test file.
  - The fake store has flags `failLoad` and `failSave`, and counts `saveCount`.
  - The fake chart lookup is a map of uri to `ChartHistory`, plus a fixed search result.
  - `presenter` is a recording fake.

  Tests:
  - `show_emptyStore_succeedsWithNoRows`: message `No favourites yet. Find a song to add one.`
  - `show_rowsUseSelectedMarket`: history exists in `"ca"` but not `"us"` → the `"us"` row has
    empty `latest` and empty `bestRank`.
  - `search_blankQuery_asksForInput`: query `"   "` → `prepareFailView("Enter a song title or keywords.")`
  - `search_noMatches`: `prepareFailView("No songs match: zzz")`
  - `search_capsChoicesAt50`: 60 results → 50 choices
  - `add_savesAndShowsNewestFirst`: message `Added Golden.`, `saveCount == 1`
  - `add_twice_reportsDuplicateAndSavesOnce`: the second call →
    `prepareFailView("Golden is already in your favourites.")`, `saveCount == 1`
  - `add_unknownUri_asksToFindFirst`: `prepareFailView("Find the song first.")`
  - `remove_savesAndShows`: message `Removed Golden.`
  - `save_failure_keepsListUnchanged`: `failSave`, then add →
    `prepareFailView("Couldn't save favourites: disk full.")`, and a later `show` has no rows
  - `load_failure_isUnreadableAndBlocksEdits`: `failLoad`, then show →
    `prepareUnreadableView("Couldn't read your favourites file (/tmp/fav.json). Fix or delete it to start over.")`.
    After that, add and remove each give the same `prepareUnreadableView` call, and `saveCount == 0`.
- [ ] **Step 2: Run** `mvn -q test -Dtest=FavouritesInteractorTest`. Expected: compilation FAIL.
- [ ] **Step 3: Implement** the six files, with `MAX_CHOICES = 50` as a constant in the
  interactor. Fake save errors use the message `disk full`. The interactor appends `.` to the
  reason.
- [ ] **Step 4: Run** `mvn -q test -Dtest=FavouritesInteractorTest`. Expected: PASS.
- [ ] **Step 5: Checkpoint.** Run `mvn spotless:apply && mvn verify`. Expected: BUILD SUCCESS.
  Commit when okayed: `"Add favourites use case"`.

### Task 4: Controller, presenter, state and view model

**Files:**
- Create in `src/main/java/interface_adapter/favourites/`:
  - `FavouritesController.java`
  - `FavouritesPresenter.java`
  - `FavouritesState.java`
  - `FavouritesViewModel.java`
- Test: `src/test/java/interface_adapter/favourites/FavouritesPresenterTest.java`
- Test: `src/test/java/interface_adapter/favourites/FavouritesControllerTest.java`

**Interfaces:**
- Consumes: Task 3 boundaries and records. Also `entity.Country.fromCode(String).displayName()`
  and `interface_adapter.ViewModel<T>`, which has a `ViewModel(String viewName)` constructor plus
  `getState`, `setState` and `firePropertyChanged`.
- Produces:
  - `record FavouritesState(String message, List<String> favouriteLabels, List<String> favouriteUris, List<String> choiceLabels, List<String> choiceUris, String market, boolean editable)`
  - `static FavouritesState initial()`: market `"ca"`, editable, everything else empty
  - `FavouritesViewModel extends ViewModel<FavouritesState>`, view name `"favourites"`
  - `FavouritesPresenter(FavouritesViewModel)` implements `FavouritesOutputBoundary`.
    `prepareFailView` keeps the lists and replaces only the message.
  - `FavouritesController(FavouritesInputBoundary)` with:
    - `show(String market)`
    - `search(String query, String market)`
    - `add(String songUri, String market)`
    - `remove(String songUri, String market)`

    Each builds the matching `FavouritesInputData`.

  Label formats:
  - Choice: `"<title> – <artists joined by ", ">" (<year>)"`. Drop ` (<year>)` when
    `releaseDate` is null.
  - Favourite row: `"<title> – <artists>  ·  latest #4 on 2026-11-08  ·  best #1"`. When there's
    no history: `"<title> – <artists>  ·  not charted in Canada"`.

- [ ] **Step 1: Write the failing tests:**
  - `choiceLabel_includesYear`
  - `choiceLabel_withoutReleaseDate_omitsYear`
  - `rowLabel_charted`: `"Golden – HUNTR/X, EJAE  ·  latest #4 on 2026-11-08  ·  best #1"`
  - `rowLabel_notCharted_usesMarketName`: market `"gb"` → ends with `not charted in UK`
  - `failView_keepsListsAndReplacesMessage`
  - `unreadableView_clearsListAndDisablesEditing`
  - `controller_add_passesUriAndMarket`: a recording fake input boundary receives
    `FavouritesInputData.forSong("spotify:track:a", "ca")`
- [ ] **Step 2: Run** `mvn -q test -Dtest='Favourites*Test'`. Expected: compilation FAIL.
- [ ] **Step 3: Implement** the four classes. Use a `SEPARATOR = "  ·  "` constant.
- [ ] **Step 4: Run** `mvn -q test -Dtest='Favourites*Test'`. Expected: PASS.
- [ ] **Step 5: Checkpoint.** Run `mvn spotless:apply && mvn verify`. Expected: BUILD SUCCESS.
  Commit when okayed: `"Add favourites presenter and controller"`.

### Task 5: `FavouritesView` and wiring in `Main`

**Files:**
- Create: `src/main/java/view/FavouritesView.java`
- Modify: `src/main/java/app/Main.java` (add the two factory methods and one `addTab` line at the
  end of `createTabs`)
- Test: `src/test/java/app/FavouritesViewTest.java`

**Interfaces:**
- Consumes: Task 4 classes, `JsonFavouritesStore` and `FavouritesInteractor`.
- Produces:
  - `FavouritesView(FavouritesController controller, FavouritesViewModel viewModel)`. It extends
    `JPanel` and implements `PropertyChangeListener` and `ActionListener`.
  - Components, with names set for tests:
    - `queryField`
    - `findButton`
    - `choiceList` (`JList<String>`)
    - `addButton`
    - `marketBox` (`JComboBox<String>` of `Country` display names, Canada first)
    - `favouriteList` (`JList<String>`)
    - `removeButton`
    - `messageLabel`
  - `addButton` is enabled only when a choice is selected and `editable` is true.
    `removeButton` follows the same rule with a selected favourite.
  - Changing `marketBox` calls `controller.show(code)`.
  - In `Main`:
    - `static FavouritesView createFavouritesView(FavouritesChartDataAccessInterface charts, FavouritesDataAccessInterface store)`
      wires the classes, calls `controller.show(Country.CANADA.code())`, and returns the view.
    - An overload `createFavouritesView(CsvChartDataAccessObject)` builds
      `JsonFavouritesStore(Path.of(System.getProperty("user.home"), ".spotify-charts-explorer", "favourites.json"))`.
    - `createTabs` adds `tabs.addTab("Favourites", createFavouritesView(dataAccess));` as the last tab.

- [ ] **Step 1: Write the failing tests**, wiring through `Main.createFavouritesView`.
  - Use an in-memory store, a fake chart lookup and `@TempDir`. Find components with a small
    `find(Component root, String name)` helper.
  - Run the assertions on the Swing thread with `SwingUtilities.invokeAndWait`.

  Tests:
  - `findThenAdd_showsFavouriteAndClearsAddState`: set `queryField` to `"golden"` → click
    `findButton` → `choiceList` has 2 items → select index 0 → `addButton` enabled → click →
    `favouriteList` has 1 item starting `"Golden – "`.
  - `remove_disabledUntilSelection`
  - `marketChange_redrawsRows`: select `"US"` → the row ends with `not charted in US`.
  - `unreadableStore_disablesAddAndRemove`
- [ ] **Step 2: Run** `mvn -q test -Dtest=FavouritesViewTest`. Expected: compilation FAIL.
- [ ] **Step 3: Implement** the view and the `Main` changes.
  - Layout is the builder's choice. A `BorderLayout` works, with search on top, choices in the
    middle and favourites at the bottom.
  - `render(viewModel.getState())` runs from the constructor and from `propertyChange`.
- [ ] **Step 4: Run** `mvn -q test -Dtest=FavouritesViewTest`. Expected: PASS.
- [ ] **Step 5: Run the app.** Run `mvn -q exec:java`. Add 2 favourites, close the app, reopen it.
  Expected: both are listed newest first, and `~/.spotify-charts-explorer/favourites.json` holds
  version 1 with two entries.
- [ ] **Step 6: Checkpoint.** Run `mvn spotless:apply && mvn verify`. Expected: BUILD SUCCESS.
  Commit when okayed: `"Add Favourites tab"`.

### Task 6: Real-data check and docs

**Files:**
- Modify: `README.md`
  - Add the user story under "User Stories".
  - Add the "Keep favourite songs (James)" use case from the spec, verbatim, under "Use Cases".
- Modify: `docs/DECISIONS.md`
  - Add `## 22. Save favourite songs as JSON`, written in plain language, with **The choice**,
    **Good side** and **Bad side** sections.
  - Good: course pattern; readable file; no new library; a safe save; tests use an in-memory list.
  - Bad: a damaged file blocks edits until it's fixed; ranks use only the 60 recorded days; it's
    for one computer only.
  - Renumber to 23 if the `.env` branch's entry merges first. Check `main` and open PRs before
    pushing.
- Modify: `CLAUDE.md`
  - External APIs item 6: `org.json` is allowed "for web API responses and for saving app data
    (favourites)".
  - Add a Feature status row: `| Favourite songs | James | branch feature/favourites |`.
- Test (throwaway, delete after): `src/test/java/app/FavouritesRealDataCheck.java`

- [ ] **Step 1: Write the throwaway check.** Build `CsvChartDataAccessObject(Path.of("data"))`
  and a `JsonFavouritesStore` in `@TempDir`. Search `"golden"`, add the first choice, and print
  each row label for `ca` and `global`. Expected: at least one row shows `latest #` and a
  `best #` value.
- [ ] **Step 2: Run** `mvn -q test -Dtest=FavouritesRealDataCheck`. Read the printed labels, then
  delete the file.
- [ ] **Step 3: Update** README, DECISIONS and CLAUDE.md as listed above.
- [ ] **Step 4: Final checkpoint.** Run `mvn clean verify`. Expected: BUILD SUCCESS with 0
  Checkstyle violations. Then run `git status` to confirm the throwaway check is gone.
  Commit when okayed: `"Document favourites use case"`.
