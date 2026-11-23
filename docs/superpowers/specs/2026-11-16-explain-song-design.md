# Design: Explain a Song's Chart Run (James)

Status: approved direction (2026-11-16), document awaiting review.

## Why this feature exists

The graphs (Eva's and Oliver's features) show *what* happened to a song. This feature tells a fan
what it *means*, in plain language: is the song a hit or a flash in the pan, is it growing or
fading, and is it bigger in Canada than elsewhere? The fan can also type their own question
about the song. The goal is a **high-level understanding beyond the graphs**.

**User story:** As a music fan, I want a plain-language explanation of a song's chart run, and
answers to my own questions about it, so that I understand how the song is really doing beyond
the graphs.

## Goals, non-goals, anti-goals

- **Goals:** one focused feature (one user goal, one use case, as the course asks). Explanations
  that are detailed and accurate. Works offline except for the AI and genre parts.
- **Non-goals:** song recommendations (a different user goal, so a possible future story). Graphs
  (Eva's and Oliver's features). A chat conversation with memory (one question per explanation).
- **Anti-goals (these would make it a failure even if it "works"):**
  - The AI invents numbers or backstory. **Every number comes from our data, computed in Java.**
    The AI only puts those facts into words.
  - The window freezes while waiting for the AI.
  - A missing key or no internet crashes the program or hides everything. The facts must still
    show.
  - The code becomes teammates' features (see "Boundaries with teammates").

## What the fan sees

```
 Song title: [ Choosin' Texas      ]  Artist (optional): [            ]
 Country:    [ Canada v ]
 Your question (optional): [ Why has it stayed at #1 so long?            ]
                                                              [ Explain ]
 ─────────────────────────────────────────────────────────────────────────
 Choosin' Texas · Ella Langley · Country                       [cover art]
 KEY FACTS (Canada, Sep 10 - Nov 8)
   • Now #1 · best #1 · worst #3 in this period
   • Trend: steady at the top (last 7 days vs. the 7 before)
   • All-time peak #1 on Apr 8 · 328 days on the chart · 259 in a row
   • Around the world: Canada #1 · US #4 · Global #12 · UK not charting
 EXPLANATION
   Choosin' Texas has been one of the most dominant songs in Canada this fall...
 YOUR QUESTION
   It has stayed at #1 because...
```

## The use case (goes in the README)

- **Name:** Explain a song's chart run
- **Primary actor:** Music fan
- **Preconditions:** Chart data is loaded.
- **Trigger:** The fan enters a song title (and optionally an artist and a question), picks a
  country, and clicks "Explain".
- **Main success scenario:**
  1. The fan enters a song title, optionally an artist and a question, picks a country (Canada by
     default) and clicks "Explain".
  2. The system finds the song in the chart data.
  3. The system works out the key facts from the chart history (list below).
  4. The system looks up the song's genre.
  5. The system asks the AI to write an explanation of those facts, and to answer the fan's
     question if there is one, using only the facts provided.
  6. The system shows the song, the key facts, the explanation and the answer.
- **Extensions (what can go wrong):**
  - 1a. The title is empty → "Please enter a song title."
  - 1b. The question is longer than 300 characters → "Please keep your question under 300
    characters."
  - 2a. No charted song matches → "Song not found: <title>".
  - 2b. Several different songs match (for example "Babydoll" by two artists) → "Which one did you
    mean?" with up to 5 "title — artist" options. The fan adds the artist and tries again.
  - 3a. The song never charted in the chosen country → the facts show "Not on the <country> chart
    in this period", plus where it *did* chart. The explanation still runs.
  - 4a. The genre lookup fails (no internet, or no match) → continue without a genre.
  - 5a. The AI fails (no key, no internet, service error) → the facts still show. The explanation
    area says "AI explanation unavailable: <short reason>".

## Key facts the system works out (all in Java, never by the AI)

For the chosen country, over the data window (2026-09-10 to 2026-11-08):
- current rank (latest day), best and worst rank in the window, days charted in the window
- trend: average rank over the last 7 charted days vs. the 7 before. Rising, fading or steady
  (steady = within 3 places; exact threshold settled in the plan)
- biggest one-day jump and drop, with dates
- all-time peak rank and date, total days on the chart, current streak (`consecutive_days`), and
  whether it's a re-entry. These come from the data columns, so they cover more than 60 days.
- release date and days since release
- total streams in the window (blank for some data; treat as unknown). A separate stream trend
  was left out (my call): the rank trend already tells that story.
- the latest rank in each of Canada, Global, US and UK, or "not charting"
- the artist's other songs on this country's chart in the window (up to 5)
- genre (from iTunes, when available)

## Approaches considered

| Approach | Trade-off | Picked? |
|---|---|---|
| **Facts first:** Java computes every number, the AI only writes the words | More Java code, but the numbers are always right, testable and cheap to send | **Yes** |
| Raw rows to the AI: send all 60 days and let it work things out | Less code, but it can misread or invent numbers, can't be unit-tested, and costs more per request | No |
| No AI: fill-in-the-blank sentences | Fully predictable, but it's not an AI feature and can't answer the fan's own question | No |

## How it fits the layers

Package `explainsong` in each layer (feature-specific; no underscores, because the style check
rejects them). Shared parts in **bold**.

| Layer | Classes |
|---|---|
| Entities (`entity`) | **`Song`** (uri, title, artist names, release date), **`ChartEntry`** (one day: date, country, rank, streams, peak rank, peak date, days on chart, consecutive days, entry status), **`ChartHistory`** (a song's entries in one country, with basic questions such as best rank, current rank and days charted) |
| Use case (`usecase.explainsong`) | `ExplainSongInputBoundary`, `ExplainSongInteractor`, `ExplainSongInputData`, `ExplainSongOutputBoundary`, `ExplainSongOutputData`, `ExplainSongDataAccessInterface` (find songs by title or artist, get chart history, other songs by the artist, cover art address), `GenreDataAccessInterface`, `SongInsightGenerator` (the AI, as an interface), `SongFacts` (the computed facts) |
| Interface adapters (`interfaceadapter.explainsong`) | `ExplainSongController`, `ExplainSongPresenter`, `ExplainSongViewModel`, `ExplainSongState` |
| Outside world | `view.ExplainSongView` (Swing). `dataaccess.CsvChartDataAccessObject` (**shared** file reader, implements `ExplainSongDataAccessInterface`), `dataaccess.ItunesGenreDataAccessObject`, `dataaccess.ClaudeSongInsightGenerator` |
| Main (`app`) | builds and connects everything, shows the window |

Details:
- The input boundary method returns nothing (`void`). Results go to the presenter through
  `prepareSuccessView(ExplainSongOutputData)` or `prepareFailView(String)`.
- The view runs the Explain call in a background thread (`SwingWorker`) and shows "Explaining..."
  so the window never freezes. It redraws on the Swing thread when the view model changes.
- The AI gets: instructions to use only the facts given, the facts as labelled text, and the
  fan's question. It's asked for a 120-200 word explanation plus a short answer. Model: Claude
  Opus 5.5 (`claude-opus-5-5`) at medium effort, kept in one constant. Every call goes through
  `SongInsightProxy` first (see DECISIONS #18). It's Anthropic's recommended
  default and gives the most detailed, relevant writing, at roughly 1-2 cents per explanation.
  Switching to the cheaper Haiku 5.5 is a one-line change if James prefers. The key comes from the
  `ANTHROPIC_API_KEY` environment variable.
- iTunes is called with Java's built-in `HttpClient`. Its JSON answer is read with `org.json`
  (the course's JSON library, added as a dependency). Answers are cached in memory so the same
  song is never looked up twice. We check that the artist matches.
- Finding the song (my call): ignore upper/lower case. First look for an exact title match; if
  there's none, look for titles that *contain* what the fan typed. If an artist was entered, keep
  only songs whose artist names contain it. Matches with the same main ID count as one song.
  "Other songs by the artist" means songs sharing any artist ID.
- Duplicate song IDs: the shared file reader maps every ID to its main ID using
  `songs.csv.all_uris`, and keeps the better rank on days when both versions charted
  (DECISIONS #16).

## Boundaries with teammates

- **Mine:** everything named `explainsong`, `ItunesGenreDataAccessObject`,
  `ClaudeSongInsightGenerator`, `GenreDataAccessInterface`, `SongInsightGenerator`.
- **Shared, minimal, built only because my feature needs it:** `Song`, `ChartEntry`,
  `ChartHistory` and `CsvChartDataAccessObject`. They hold data and simple questions about it
  (best rank, current rank) and contain no feature logic. Explanation-specific logic (trend
  wording, big moves, the cross-country summary, everything sent to the AI) stays inside
  `usecase.explainsong`.
- Teammates **don't** have to use my versions. Each feature defines its *own* data interface
  (for example `CompareSongsDataAccessInterface`). If they want to reuse the shared file reader,
  they make it also implement their interface: one class, several small interfaces, each feature
  independent. Tell the team before merging so nobody builds a second file reader by accident.
- `app.Main` will show only my view for now. When the team's views exist, Main gains a way to
  switch between them (agreed with the team, not decided here).

## Testing

- Interactor tests with in-memory fakes for all three interfaces: success, empty title,
  question too long, not found, several matches, not in the chosen country, genre failure,
  AI failure (facts still delivered), question passed through to the AI.
- Entity tests for `ChartHistory`.
- Presenter test: output data becomes the right display text.
- File reader test against a tiny CSV in `src/test/resources`, including a duplicate-ID case.
- No automated tests call the real AI or iTunes. They're tried by hand.

## Left to the plan

Exact method names, the steady threshold, prompt wording, the layout code, and the order of work.
