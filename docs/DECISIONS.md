# Project Decisions

This file records every important choice we made for the project, why we made it, and what we
gave up. Each decision lists the good side and the bad side, so anyone on the team can see that the
downsides were known and accepted.

**How to use this file:** when you make a new decision, add a new section at the bottom with the
same headings. Don't delete old decisions. If we change our minds, add a new decision that says
which old one it replaces.

Last updated: 2026-11-16

---

## Quick summary

| # | Decision | Status |
|---|---|---|
| 1 | Organize the code in layers, following the course's "Clean Architecture" | Decided |
| 2 | Follow the five course design principles for every class | Decided |
| 3 | Let tools check and fix code formatting automatically | Decided |
| 4 | Store the chart data as files inside the project | Decided |
| 5 | Keep only four countries: Canada, Global, United States, United Kingdom | Decided |
| 6 | Use the most recent 60 days of chart data | Decided (forced by the data) |
| 7 | Delete the "daily artist listeners" file | Decided |
| 8 | Don't compress the data files, and don't use Git's large-file add-on | Decided |
| 9 | Delete the Python scripts that downloaded the data | Decided |
| 10 | Get cover art from our own data file, not from an online service | Decided |
| 11 | Draw graphs with the JFreeChart library | Decided |
| 12 | Use Anthropic's official Java library for the AI feature | Decided |
| 13 | Read data files with the Apache Commons CSV library | Decided |
| 14 | Keep a copy of the course notes inside the project | Decided |
| 15 | Get genres (and other song details) from the iTunes Search service | Decided |
| 16 | Use our own data to recognize when one song has two IDs | Decided |
| 17 | Don't use the Spotify Web API for now | Decided (can revisit) |
| 18 | Send AI explanation requests through a proxy | Decided |
| 19 | Share song entities and distinguish chart windows | Decided |
| 20 | Save a comparison between sessions | Decided |
| 21 | Report milestone line coverage in Maven | Decided |

---

## 1. Organize the code in layers ("Clean Architecture")

**The choice.** We split the program into four layers, like rings of an onion. The innermost layer
is the most important and the most stable. Code may only use code from layers *further in*, never
further out.

| Layer (inside → outside) | What lives there | Example in our project |
|---|---|---|
| Core business objects ("entities") | The basic things the app is about | `Song`, `Artist`, `ChartEntry` |
| Features ("use cases") | What a user can do, step by step | "Compare two songs" logic |
| Translators ("interface adapters") | Turn screen input into feature input, and feature results into screen-ready text | `CompareSongsController`, `CompareSongsPresenter` |
| Outside world ("frameworks and drivers") | The window, the buttons, reading files, calling the internet | The Swing window, the file reader, the AI connection |

When an inner layer needs something from the outside (like data from a file), it doesn't reach out
directly. It writes down what it needs as a Java `interface`, and the outer layer provides a class
that fulfills that interface. That way the inner code never knows or cares *how* the data arrives.

How one button click flows through the program:

1. The user clicks a button in the **view** (the window).
2. The view hands the raw input to a **controller**.
3. The controller packs it into an **input data** object and starts the feature (the **interactor**).
4. The interactor asks a **data access** object for the data. The data access object reads the file
   and builds the business objects.
5. The interactor does the real work using those business objects.
6. The interactor packs the result into an **output data** object and gives it to a **presenter**.
7. The presenter turns the result into display-ready text and stores it in a **view model**. The
   view model notifies the window, and the window redraws.

Nothing is ever "returned" back to the button. Results always flow forward through the presenter.

**Good side**
- It's what the course teaches and marks, so following it closely protects our grade.
- Each feature can be tested without opening a window or reading real files: we give it a fake data
  source that returns exactly what the test needs.
- Swapping a detail (a different data file, a different AI service) only changes one class.
- Each teammate works mostly in their own feature's folders, which means fewer Git conflicts.

**Bad side**
- Many more files. One feature needs about ten small classes and interfaces instead of one or two.
- More setup before anything appears on screen.
- It's easy to break the rule by accident (for example, importing a Swing class into a feature).
  We have to watch for this in code review.

---

## 2. Follow the five course design principles

**The choice.** Every class we write should satisfy the five design principles from the course
(chapter 9 of the course notes). In plain words:

1. **One reason to change.** A class should serve one purpose for one kind of person. Reading the
   file, deciding which song wins, and drawing the result are three different jobs, so they go in
   three different classes.
2. **Add, don't edit.** New behaviour should come from adding new classes, not rewriting working
   ones. For example, a new way of ranking songs becomes a new class, not another `if` statement.
3. **Stand-ins must behave.** If a class claims to fulfill an interface, it must honour everything
   that interface promises. A fake data source used in tests must act like the real one.
4. **Small, focused interfaces.** Don't make a class depend on methods it never uses. Several small
   interfaces beat one giant one.
5. **Depend on promises, not specifics.** Important code depends on interfaces, not on concrete
   classes. Concrete classes are passed in from outside, through the constructor.

**Good side**
- This is the vocabulary the course uses to judge designs.
- The code is easier to test, change and split between teammates.

**Bad side**
- More interfaces and more indirection, which can feel like overkill for small features.
- Judgment calls ("is this really one reason to change?") take discussion time.

---

## 3. Let tools check and fix code formatting

**The choice.** We follow Google's Java style, which is what the course uses. Two tools are wired
into the project:

- **Checkstyle** checks the style every time the project is built. If anything is off (missing
  documentation comment, unexplained number, missing braces), *the build fails*.
- **Spotless** reformats code automatically when you run `mvn spotless:apply`.

Commands: `mvn verify` (check everything and run the tests), `mvn spotless:apply` (auto-format).

**Good side**
- Everyone's code looks the same, so code reviews show real changes and not spacing noise.
- It matches exactly what the course's own project uses (same tool version, same rules file).
- Formatting is never argued about by hand.

**Bad side**
- The build refuses to pass until the style problems are fixed, even small ones. This can be
  annoying when you just want to try something quickly.
- Every public class and method needs a documentation comment, which takes time.
- IntelliJ's default formatting (4 spaces) doesn't match. Install the google-java-format and
  CheckStyle-IDEA plugins, or just run `mvn spotless:apply` before committing.

---

## 4. Store the chart data as files inside the project

**The choice.** The Spotify chart data lives in the `data/` folder and is committed to Git like
code. It came from a public Kaggle dataset ("spotify-charts-daily-updated"). The program reads these
files directly and doesn't download anything at startup.

**Good side**
- Anyone who downloads the project can run it immediately, with no accounts, keys or downloads.
- The data never changes underneath us mid-project, so results are repeatable.
- It's allowed: this is a school project, and the data is public.

**Bad side**
- The data is a snapshot that won't update with new charts.
- It makes the project download bigger (about 118 MB in total).
- If we ever replace the data files, Git keeps the old copies forever and the project gets
  heavier. **Commit the data once and avoid changing it.**

---

## 5. Keep only four countries

**The choice.** The three chart files now contain only **Canada** (`ca`, the default), **Global**
(`global`, worldwide), the **United States** (`us`) and the **United Kingdom** (`gb`). The other 67
countries were removed. Our focus is depth (songs, artists, albums, charts, genres) rather than
covering many countries.

| File | Before | After |
|---|---|---|
| Daily song charts | 194 MB, 71 countries | 10 MB, 48,000 rows |
| Daily artist charts | 98 MB, 71 countries | 5.4 MB, 48,000 rows |
| Weekly album charts | 19 MB, 51 countries | 1.4 MB, 7,200 rows |

We checked the trimmed rows against the originals, and they are unchanged.

**Good side**
- GitHub refuses any file over 100 MB. Before the trim, two files were over that limit. Now the
  largest data file is about 42 MB.
- The files are still ordinary spreadsheet-style text files. You can open them in Excel or IntelliJ.
- The program loads faster and uses far less memory.
- "Canada vs. the world / the US / the UK" is still possible, and all four countries cover exactly
  the same dates, so comparisons are fair.

**Bad side**
- The other 67 countries are gone. To get them back we'd have to re-download from Kaggle.
- Features like "where in the world is this song popular?" are no longer possible.

---

## 6. Use the most recent 60 days of chart data

**The choice.** All four countries cover the same window: **2026-09-10 to 2026-11-08**, which is 60
daily charts of the top 200 songs and the top 200 artists. Album charts are weekly: 9 weeks in the
same period. We originally asked for about 3 months, but the dataset only has these countries from
September 10.

**Good side**
- Recent, relevant data that the team will recognize.
- Small enough to load quickly.

**Bad side**
- A song's chart history only goes back 60 days. A song that peaked in the summer will look like it
  is only fading. The chart files do include each song's all-time `peak_rank`, `peak_date` and
  `days_on_chart`, which partly makes up for this.
- "Rising or fading" is judged on a short window.

---

## 7. Delete the "daily artist listeners" file

**The choice.** We removed `artist_listeners_daily.csv` (123 MB, about 3 million rows).

**Good side**
- None of our features use it.
- It used a different ID format from every other file, so connecting it to artists needed extra work.
- It alone was over GitHub's 100 MB limit.
- `artists.csv` still has each artist's current monthly listeners and listener ranking.

**Bad side**
- We can't draw an artist's listener count *over time*. Only the current number is available.

---

## 8. Don't compress the data files, and don't use Git's large-file add-on

**The choice.** We considered two other ways around GitHub's 100 MB limit and turned both down.

- **Compressing (zipping) the files.** We tested it, and it loses nothing: the unzipped files were
  identical to the originals. It would have shrunk the song charts from 194 MB to 70 MB. Once we
  decided to keep only four countries, though, the files were small enough without it.
- **Git Large File Storage (a Git add-on for big files).** Its free plan only allows about 1 GB of
  downloads per month, and each teammate cloning the project would use a big chunk of that.

**Good side**
- The files stay readable in Excel, and the reading code stays simple (no unzipping step).
- No extra tools to install, and no download quotas.

**Bad side**
- None for now. If we ever wanted all 71 countries back, compression is the fallback, and it's
  proven safe.

---

## 9. Delete the Python download scripts

**The choice.** We deleted the three Python scripts (`main.py`, `kaggle_auth.py`, `peek.py`) that
downloaded the data from Kaggle, after confirming the data was correct.

**Good side**
- The project is Java-only, which keeps it simple for markers and teammates.
- No Kaggle account or password is needed to run the project.

**Bad side**
- We can't regenerate or refresh the data with one command anymore. A refresh would mean
  downloading from Kaggle by hand and trimming it again.

---

## 10. Get cover art from our own data file

**The choice.** `data/artwork.csv` already contains a direct image web address for almost every
song, album and artist. The program loads the picture straight from that address. We do **not** call
iTunes, Spotify or any other service to find cover art.

**Good side**
- Covers 16,499 of the 16,500 charted songs (in the original full data).
- We tested the addresses, and they return real images.
- No account, no key and no request limits.

**Bad side**
- The images are hosted by Spotify. If Spotify removes an image, it won't load, so the program must
  show a placeholder instead of crashing.
- It needs an internet connection to show pictures.

---

## 11. Draw graphs with JFreeChart

**The choice.** We use the JFreeChart library (version 1.5.6) for line graphs (a song's rank over
time) and bar graphs (comparing two songs).

**Good side**
- Made for Java desktop windows (Swing), which is what the course uses.
- Free, mature and well-documented.

**Bad side**
- The graphs look a bit old-fashioned without extra styling work.
- It's a "frameworks and drivers" detail, so it must stay in the window code and never appear in
  the feature logic.

---

## 12. Use Anthropic's official Java library for the AI feature

**The choice.** The AI feature (summarize a song's chart run and suggest similar music) uses
Anthropic's official Java library, version 3.8.0. It sits behind our own interface, so the feature
logic never knows it's talking to an AI service. We plan to use a cheaper, faster model.

**Good side**
- An official, maintained library, so we don't hand-build web requests.
- Because it's behind our own interface, tests can use a fake AI that returns a fixed sentence:
  free, fast and predictable.
- The service could be swapped out later by changing one class.

**Bad side**
- Each person who runs the AI feature needs their own secret key (`ANTHROPIC_API_KEY`), stored in
  the `.env` file or an environment variable (see #23). Never put it in the code or commit it.
- Each request costs a small amount of money, and it needs an internet connection.
- The answers vary from run to run, so they can't be tested for an exact result.
- The program must handle "no key", "no internet" and "service error" politely, with a message on
  screen rather than a crash.

---

## 13. Read data files with Apache Commons CSV

**The choice.** We use the Apache Commons CSV library (version 1.14.1) to read the data files,
instead of splitting each line on commas ourselves.

**Good side**
- Song and artist names contain commas and quotation marks (for example `"Tyler, The Creator"`).
  Splitting on commas by hand would break these. The library handles them correctly.
- Columns can be read by name (`record.get("track_name")`), which is clearer than numbers.

**Bad side**
- One more library to learn.
- Remember: when one song has several artists, the names are separated by a `|` character
  (`Tyler, The Creator|Kali Uchis`). That's a second split we must do ourselves.

---

## 14. Keep a copy of the course notes inside the project

**The choice.** The course notes on design principles, layered design, Clean Architecture, design
patterns, refactoring, Swing, writing specifications, code style and working with files are copied
into `docs/course-notes/`, including the diagrams. That folder is **not** uploaded to GitHub (Git
ignores it). It's a personal reference copy on each person's own computer.

**Good side**
- The notes are always one click away while coding, including for AI coding assistants.
- The shared project stays focused on our own work and doesn't include the course's material.

**Bad side**
- Teammates don't get the folder automatically. They can copy it from the course notes repository
  (github.com/Pufferfish-Kirby/207-course-notes) into the same place.
- If the course updates its notes, our copy won't update by itself.

---

## 15. Get genres from the iTunes Search service

**The situation.** None of our data files contain a genre. We checked every column of every file.

**The choice.** We use Apple's free iTunes Search service (`itunes.apple.com/search`) to look up a
song's genre (and other details if useful). It needs no account or key. We tested it: searching
"Choosin' Texas Ella Langley" returned the genre "Country". Like every outside service, it sits
behind our own interface, so features never know where the genre came from.

**Good side**
- No sign-up and no secret key, so every teammate can use it right away.
- Gives a main genre for each song.

**Bad side**
- It needs an internet connection, and Apple limits how many searches we can make (roughly 20 per
  minute). We'd have to save the results rather than look up hundreds of songs at once.
- Matching is by name, not by Spotify ID, so it can occasionally pick the wrong song.
- Genres are broad ("Pop", "Country", "Hip-Hop/Rap") and only one per song.

---

## 16. Use our own data to recognize when one song has two IDs

**The situation.** Spotify sometimes gives the same song more than one ID, for example a re-release
or a single vs. album version. In our trimmed data there are 818 different song IDs, and **20 songs
appear twice with the same title and the same artist** (for example "Dead Fresh" by Lil Baby).
Four more titles are shared by different artists ("Babydoll", for example).

This affects anything that searches by song title, especially "look up a song's history" and
"compare two songs" (whose use case already says "if both titles refer to the same song, ask the
user to pick two different songs").

**The choice.** `songs.csv` has a column called `all_uris` that lists every ID belonging to the same
song, with one "main" ID (`track_uri`). We checked it against all 20 duplicates, and it groups every
one of them correctly. So the program translates any ID into the song's main ID and treats them as
one song. This lives in one shared place (the class that reads the data), not inside each feature.

When a title matches *different* songs (like "Babydoll" by two different artists), the program shows
a short list with the artist names and lets the user pick.

**Good side**
- Correct for all 20 known duplicates, with no outside service, no internet and no key.
- Every feature gets the same answer, because the logic exists once.

**Bad side**
- If both versions of a song charted on the same day, we must take the better rank for that day and
  not count it twice.
- It only works for songs listed in `songs.csv`. A charted song missing from it is just treated as
  its own song.

---

## 17. Don't use the Spotify Web API for now

**The situation.** Since February 2026, a Spotify developer app needs its owner to have Spotify
Premium (James has it) and allows at most 5 test users (our team of 4 fits).

**The choice.** We don't need Spotify yet. Our data already handles duplicate song IDs (#16), and
iTunes already gives genres (#15).

**Good side**
- One fewer secret key to manage and one fewer outside service that can break.
- Spotify recently removed some data (song and artist popularity, follower counts), and developers
  report that artist genres often come back empty, so it isn't the most reliable source.

**Bad side**
- If we later want something only Spotify has, we'll need to create a developer app and share its
  keys safely (in `.env`, never in code). James's Premium account makes that possible.

## 18. Send every AI request through a proxy, and let the AI think a bit harder

**The situation.** The app sent each request straight to Claude. Clicking "Explain" twice on the
same song paid for two identical answers, and the missing-key check lived inside the class that
talks to Claude.

**The choice.** A new class, `SongInsightProxy`, stands in front of the real Claude class. It looks
the same from the outside (it implements the same `SongInsightGenerator` interface). This is the
Proxy design pattern. Before anything reaches the AI, it:
1. stops right away if no API key is set,
2. gives back the saved answer if the same song facts and question were already asked,
3. lets only one request through at a time, so a double click waits and then gets the saved answer.

Failed requests are not saved, so trying again later can still work. We also raised the AI's effort
setting (how much it thinks before writing) from low to medium.

**Good side**
- Repeat questions are free and instant.
- The use case doesn't know the proxy exists. `Main` just wraps the real class in it, so the
  Dependency Rule is untouched.
- The proxy can be tested with a fake writer, with no internet and no key.

**Bad side**
- Saved answers only last until the app closes, and only an exact repeat is reused.
- Medium effort is a little slower and costs a little more per explanation than low.
- The key check now happens in two places. The Claude class keeps a backup check so it is still
  safe if someone uses it without the proxy.

## 19. One shared set of song entities, with two kinds of chart numbers

**The situation.** Two features were built at the same time on different branches. Compare-songs
(Oliver) and explain-song (James) each wrote their own `Song`, `ChartEntry` and `ChartHistory`
classes, and their own class for reading the chart file. Both had a method called `bestRank()`,
but they meant different things. In compare-songs it was the best rank the song *ever* reached,
taken from Spotify's `peak_rank` column. In explain-song it was the best rank *in our 60 days of
data*. For "See You Again" in Canada, the first is #11 and the second is #180. Git could not merge
the two versions on its own.

**The choice.** Keep compare-songs' classes exactly as they were, because they were already on
`main` and Eva's song-history feature builds on them. Add explain-song's rules (trend, biggest
climb and drop, worst rank, re-entry, total streams) to the same `ChartHistory` under new names,
so nothing that already existed changes meaning:
- *All-time* numbers keep their old names: `bestRank()`, `bestRankDate()`, `daysCharted()`.
- *Recorded* numbers (only our 60 days) get new names: `bestRecordedRank()`,
  `worstRecordedRank()`, `recordedDays()`, plus the trend and move methods.

There is now one `CsvChartDataAccessObject` that reads the files once and serves both features
through each feature's own small interface. We also moved explain-song into the team's
underscore package names (`use_case.explain_song`, `data_access`, `interface_adapter`).

**Good side**
- Every feature agrees on what a song and a chart run are, and teammates' open work keeps working.
- The two meanings of "best rank" now have different names, so nobody can mix them up by accident.
- The chart file is read once instead of twice, so the app starts faster.

**Bad side**
- Explain-song's code had to change to fit (for example, artist names are one text field
  separated by `|`, and a country where the song never charted now has no history at all
  instead of an empty one).
- The chart reader now stops on a blank number cell instead of skipping it. Our data has none
  (all 48,000 rows checked), but a future data file with gaps would fail to load.
- Changing these shared classes now affects every feature, so changes need more care.

## 20. Save a comparison between sessions

**The choice.** Save one pair of canonical song titles, recording URIs, and the selected market.
The comparison controller calls the bookmark use case, which owns the storage interface. The file
adapter writes the bookmark, and the presenter restores the form on load before recalculating.

**Good side**
- The recording URIs distinguish songs with the same title.
- Reopening a pair uses the current chart data.
- A temporary file and atomic rename protect the previous bookmark if writing fails.

**Bad side**
- Saving another pair replaces the previous bookmark.
- A restored recording needs chart data in the current dataset to compare successfully.

## 21. Report milestone line coverage in Maven

**The choice.** Generate JaCoCo reports during `mvn verify`. Use the report to check the
milestone goal of 100% line coverage in the Entity and Use Case packages.

**Good side**
- Everyone can run the same command and see uncovered lines while developing.
- Test failures and Checkstyle violations still fail the build.

**Bad side**
- The team needs to check the report when preparing a milestone submission.

## 22. Save favourite songs as JSON

**The choice.** The Favourites tab saves the fan's list in a JSON file (JSON is a plain-text way
of writing lists and labelled values) at `~/.spotify-charts-explorer/favourites.json`, using the
`org.json` library. This is the "Saving and loading your data" pattern from the course notes. Each
favourite keeps its Spotify link, title, artists and release date. The use case only knows a
storage interface, so the tests use a list kept in memory instead of a real file. A TA suggested
the feature as a real example of saving data between sessions.

**Good side**
- It follows the course notes, so the saving and loading code is easy to explain.
- Anyone can open the file and read it.
- No new library: `org.json` was already used for the iTunes genre lookup.
- Saving writes a temporary file first and then swaps it in, so a failed save never leaves half
  a file behind.
- Every add or remove reads the file again before changing it, so if the app is open twice, one
  window doesn't wipe out a song the other just added.
- Swapping the real file for an in-memory list in tests shows the Dependency Inversion idea: the
  use case does not care where favourites are stored.

**Bad side**
- If the file is damaged or edited badly by hand, the fan can't add or remove favourites until
  they fix or delete it. We chose this so the app never overwrites their list.
- "Latest rank" only covers our 60 recorded days, so a song that left the chart earlier shows the
  last day it charted.
- Favourites live on one computer only. They are not shared between teammates or devices.

## 23. Read the AI key from the `.env` file too

**The situation.** The app only looked for the Anthropic key in a Windows or Mac environment
variable. Every teammate already keeps a `.env` file in the project folder (it holds the Kaggle
key, and git ignores it), but Java does not read `.env` files on its own, so a key written there
was ignored and the "Explain a song" tab said no key was set.

**The choice.** A small new class, `EnvFileSettings`, finds the key. It checks the real environment
variable first and, if that is missing or blank, reads the `.env` file in the project folder. It
uses a small library, `dotenv-java`, to read the file, so quotes, comments and Windows line endings
are handled for us. The file is only read when the environment variable is missing. A missing
file, a broken line, or a file that can't be read at all (for example one a Windows editor saved
as UTF-16) is skipped instead of stopping the app from opening. `Main`
reads the key once and hands it to both the proxy and the Claude class, instead of each class
looking it up on its own.

**Good side**
- Teammates add one line (`ANTHROPIC_API_KEY=sk-ant-...`) to a file they already have. No system
  settings and no restarting programs.
- The key still never goes into code or git, because `.env` stays git-ignored.
- An environment variable still works and wins if both are set, so nothing breaks for anyone who
  already set one.
- Passing the key in (instead of each class reading the environment) makes the Claude class
  easier to test: a test can hand it no key and check that it fails politely.

**Bad side**
- One more library to keep up to date.
- The app must be started from the project folder to find `.env`. That is already true for the
  `data/` folder, so it is not a new limit.
- The Kaggle key and the Anthropic key now share one file, so a leaked `.env` would leak both.

## 24. Let a half-typed word find a song, and search by keywords in Song history

**The situation.** The song search shared by the Compare and Favourites tabs only matched whole
words: "espresso" found Espresso, but "espres" found nothing, so the search felt like it needed
the exact title whenever the fan stopped typing mid-word. The Song history tab was stricter still:
it only accepted the full, exact title.

**The choice.** The shared search first looks for titles that contain every typed word as a whole
word, as before. Only if that finds nothing does it try again, this time accepting a title word
that *starts with* each typed word. A word in the middle of a title word never counts, so "ash"
does not find "Flashing Lights". Song history now uses the same search as Compare: a title that
names exactly one song goes straight to its chart, and anything else shows a list of up to 50
matches to pick from.

**Good side**
- A half-typed title such as "golden hou" or "espres" now finds the song in all three tabs.
- Short searches stay tidy: when whole words already find something ("blind", "a"), the results are
  exactly what they were, so the extra matches only appear when the fan would otherwise get none.
- All three song-search tabs now behave the same way, using one piece of search code.

**Bad side**
- It changes a rule Oliver chose and tested in the Compare tab ("flash" used to find nothing; it now
  finds "Flashing Lights").
- A fan who types a full word that happens to start a longer word ("blind") still won't see the
  longer one ("Blinding Lights") if shorter whole-word matches exist; they need to type more
  ("blinding").
- Misspellings ("blinding lihgts") still find nothing. Catching those would need a different kind
  of search.
