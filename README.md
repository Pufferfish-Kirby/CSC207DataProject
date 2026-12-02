# Spotify Charts Explorer
CSC207 Data Project, Fall 2026.
## Team Information
### Team Members
- Eva
- James
- Oliver
- Miyuki

---
## Project Description
### Domain
Spotify Charts Explorer is a Java desktop app (Swing) for music fans who want to dig into
Spotify's daily charts. Each of its five tabs answers one question:

- **Song history:** how has this song done on the charts, and is it rising or fading?
- **Compare two songs:** which of two songs performed better?
- **View artist profile:** how big is this artist across the charts?
- **Explain a song:** what does this song's chart run mean, in plain language? Claude writes the
  explanation and answers the fan's own question.
- **Favourites:** how are the songs I saved doing? The list is still there after a restart.

The app works from a saved copy of Spotify's daily charts for Canada (the default), the United
States, the United Kingdom and the whole world, covering September 10 to November 8, 2026. Spotify's
own all-time numbers (best rank ever, total days on the chart) fill in the longer history.
---
## User Stories
### As a music fan, I want to look up a song’s chart history so that I can see whether it’s rising or fading.
### As a music fan, I want to find two songs by full title or title keywords and compare their chart performance side by side, so I can see which performed better even when I only remember part of a title.
### As a music fan, I want to see an artist’s chart stats (best rank, total days charted) so that I can gauge how big they really are.
### As a music fan, I want a plain-language explanation of a song's chart run, and answers to my own questions about it, so that I understand how the song is really doing beyond the graphs. (James)
### As a music fan, I want to keep a list of favourite songs that is still there the next time I open the app, so that I can quickly check how they are doing on the charts. (James)
---
## Use Cases
### Look up song history (Eva)

**User story:** As a music fan, I want to look up a song's chart history so that I can see whether it's rising or fading.

**Primary actor:** Music fan

**Preconditions:** Chart data is loaded.

**Trigger:** The fan enters a song title or keywords, picks a country, and clicks "Look up".

**Main success scenario:**
1. The fan enters a song title or keywords, picks a country (Canada by default) and clicks "Look up".
2. A title that names exactly one song is used directly. Otherwise the system looks for titles containing all the entered words, ignoring case and word order; if none do, it looks for titles with words that start with the entered words, so a half-typed word such as `espres` still finds `Espresso`. Once the song is identified, the system finds its daily chart history in that country.
3. The system works out the latest rank, the all-time best rank and its date, and the all-time days on the chart.
4. The system decides the trend: it compares the average rank of the last 7 recorded days with the 7 before. Better by more than 3 places is rising, worse by more than 3 is fading, otherwise steady.
5. The system shows the facts, the trend, and a line chart of the daily rank. Days the song was off the chart show as a gap in the line.

**Extensions:**
- 1a. The title is empty → the system asks the fan to enter a song title.
- 2a. No song matches → the system shows "Song not found: <title>".
- 2b. Several songs match → the fan chooses the matching title, artist and release, then looks up again. Exact titles come first, then songs that charted, up to 50 choices; adding keywords narrows the list.
- 2c. The song never charted in the chosen country → the system shows "No chart data for: <title>".
- 4a. Fewer than 4 recorded days → the trend shows "Not enough recorded days to tell".
- 5a. The fan changes the country → the system repeats the lookup for the same song in that country.

**Classes:** `SongHistoryInteractor`, `SongHistoryController`, `SongHistoryPresenter`, `SongHistoryViewModel`, `SongHistoryView`, entities `Song`, `ChartEntry`, `ChartHistory` and `Trend`.


### Compare two songs (Oliver)
**User story:** As a music fan, I want to find two songs by full title or title keywords and compare their chart performance side by side, so I can see which performed better even when I only remember part of a title.

**Primary actor:** Music fan

**Preconditions:** Chart data is loaded.

**Trigger:** The fan enters a full title or keywords in each field and clicks "Compare".

**Main success scenario:**
1. The fan enters a full title or keywords in each field and clicks "Compare".
2. A unique exact title is selected automatically. Otherwise the system looks for titles containing all the entered words, ignoring case and word order; if none do, it looks for titles with words that start with the entered words, so a half-typed word still works. Once both recordings are identified, it loads their chart history for the selected market.
3. The system calculates each song's best rank, date of best rank, days charted, and average rank.
4. The system decides which song performed better: the lower best rank wins; if tied, the song with more days charted wins; if still tied, the result is a tie.
5. The system displays both songs' stats side by side, marks the better song for each metric, and shows an overall result.

The comparison defaults to Canada. The fan can also choose Global, United States, or United Kingdom.
Best rank, its date, and days charted use Spotify's historical totals. Average rank uses the
recorded days on which the song appears in the selected market. If the best rank was reported on
multiple dates, the table shows the earliest reported date.

**Extensions:**
- 1a. Either field is empty → the system asks the fan to enter two songs.
- 1b. Both titles refer to the same song → the system asks the fan to pick two different songs.
- 2a. A song cannot be found → the system shows "Song not found: <title>".
- 2b. A song has no chart data → the system shows "No chart data for: <title>".
- 2c. Several recordings match → the fan chooses by title, artist and release date, then clicks "Compare" again. Exact titles appear first, followed by partial matches. Each field shows up to 50 choices; adding keywords narrows the list.
- 2d. To choose one recording before entering the other, the fan types keywords and clicks "Find" beside that field. For example, typing `see you again` includes `See You Again (feat. Kali Uchis)` by Tyler, The Creator and Kali Uchis even when another recording is titled `See You Again`.

**Save and reopen:** After a successful comparison, **Save pair** saves the two recording IDs,
their canonical titles and the market on this computer. After restarting the app, **Load saved
pair** restores the selection and recalculates the results from the current chart files.
Saving again replaces the previous pair. The file lives at
`~/.spotify-charts-explorer/comparison.properties`.

**Classes:** `CompareSongsInteractor`, `CompareSongsController`, `CompareSongsPresenter`, `CompareSongsViewModel`, `CompareSongsView`, entities `Song` and `ChartEntry`.


### View artist profile (Miyuki)
**User story:** As a music fan, I want to see an artist's chart stats (best rank, total days charted) so that I can gauge how big they really are.

**Primary actor:** Music fan

**Preconditions:** Chart and artist data are loaded.

**Trigger:** The fan enters an artist name and clicks "View Profile".

**Main success scenario:**
1. The fan enters an artist name and clicks "View Profile".
2. The system finds the artists whose name contains the typed text.
3. The system finds the artist's rows in the daily artist chart for each of the four charts (Global, Canada, United Kingdom, United States).
4. For each chart where the artist appears, the system works out the best rank in the chart window and its date (the earliest date if reached more than once), days charted in the window, average rank, and peak rank and total days on the chart since their first chart entry.
5. The system orders the charts with Global first, then Canada, United Kingdom and United States.
6. The system displays the artist's current monthly listeners and listener ranking, followed by the stats for each chart where they charted. Charts where the artist did not appear are not shown. A total that equals every day since the chart began is labelled as such.

**Extensions:**
- 1a. The artist name is empty → the system shows "Please enter an artist name." under the search row.
- 2a. No artist matches → the system shows "Artist not found: <name>" in the same place.
- 2b. More than one artist matches the typed name → the system shows a dropdown listing every artist whose name contains the typed text. Artists with exactly that name come first (the ones on more charts first), then the others from most to fewest monthly listeners, up to 50. The fan picks one, and that artist's profile is shown.
- 3a. The artist charted on none of the four charts → the system says they did not chart in this period and still shows their monthly listeners and listener ranking.

**Classes:** `ViewArtistProfileInteractor`, `ViewArtistProfileController`, `ViewArtistProfilePresenter`, `ViewArtistProfileViewModel`, `ViewArtistProfileView`, `CsvArtistDataAccessObject`, entities `Artist`, `ArtistPerformance` and `ArtistChartRun`.

### Explain a song's chart run (James)
**User story:** As a music fan, I want a plain-language explanation of a song's chart run, and answers to my own questions about it, so that I understand how the song is really doing beyond the graphs.

**Primary actor:** Music fan

**Preconditions:** Chart data is loaded.

**Trigger:** The fan enters a song title (and optionally an artist and a question), picks a country, and clicks "Explain".

**Main success scenario:**
1. The fan enters a song title, optionally an artist and a question, picks a country (Canada by default) and clicks "Explain".
2. The system finds the song in the chart data.
3. The system works out the key facts from the song's chart history: current, best and worst rank, trend (rising, fading or steady), biggest jumps and drops, all-time peak, days on the chart, streams, and its rank in Canada, the US, the UK and worldwide.
4. The system looks up the song's genre (iTunes Search API).
5. The system asks the AI (Claude) to explain those facts in plain language, and to answer the fan's question if there is one, using only the facts provided.
6. The system shows the song, the key facts, the explanation and the answer.

**Extensions:**
- 1a. The title is empty → the system asks the fan to enter a song title.
- 1b. The question is over 300 characters → the system asks the fan to shorten it.
- 2a. No song matches → the system shows "Song not found: <title>".
- 2b. Several different songs match → the system lists up to 5 "title — artist" options so the fan can add the artist.
- 3a. The song never charted in the chosen country → the system says so and shows where it did chart.
- 4a. The genre lookup fails → the system continues without a genre.
- 5a. The AI is unavailable (no key, no internet, error) → the system still shows the key facts and says the explanation is unavailable.

**Classes:** `ExplainSongInteractor`, `ExplainSongController`, `ExplainSongPresenter`, `ExplainSongViewModel`, `ExplainSongView`, entities `Song`, `ChartEntry` and `ChartHistory`.

### Keep favourite songs (James)
**User story:** As a music fan, I want to keep a list of favourite songs that is still there the next time I open the app, so that I can quickly check how they are doing on the charts.

**Primary actor:** Music fan

**Preconditions:** Chart data is loaded.

**Trigger:** The fan opens the app and goes to the **Favourites** tab.

**Main success scenario:**
1. When the app starts, the Favourites tab loads the saved favourites and shows each one with its latest recorded rank (and that date) and its all-time best rank in the selected market. The market defaults to Canada.
2. The fan types a full title or keywords and clicks **Find**. The system lists matching songs as "title – artists (release year)", exact titles first, up to 50 choices. If no title contains all the words, words that start with them also count, so a half-typed word such as `espres` still finds `Espresso`.
3. The fan picks one and clicks **Add favourite**. The system saves the list to the file straight away and shows the updated list, newest first.
4. The fan selects a favourite and clicks **Remove**. The system saves the shorter list and shows it.
5. Changing the market redraws the ranks for that market. The saved file does not change.

**Extensions:**
- 1a. A favourite has no chart data in the selected market → its row says "not charted in <market>" and it stays in the list.
- 1b. The favourites file cannot be read (damaged or edited by hand) → "Couldn't read your favourites file (<path>). Fix or delete it to start over." The list is empty and Add and Remove are disabled, so the damaged file is never overwritten.
- 2a. The search box is empty → "Enter a song title or keywords."
- 2b. Nothing matches → "No songs match: <text>"
- 3a. The song is already a favourite → "<title> is already in your favourites." Nothing is saved.
- 3b/4a. Saving fails (disk full, no permission) → "Couldn't save favourites: <short reason>." The list on screen and the file on disk stay as they were before the click.

**Saved file:** `~/.spotify-charts-explorer/favourites.json`, next to the comparison bookmark. It is plain JSON (the course notes' "Saving and loading your data" pattern), so you can open it and read it.

**Classes:** `FavouritesInteractor`, `FavouritesController`, `FavouritesPresenter`, `FavouritesViewModel`, `FavouritesView`, `JsonFavouritesStore`, entities `FavouriteSongs`, `Song` and `ChartHistory`.

---
## Minimal Viable Product (MVP)
| Team Member | MVP Use Case         |
|-------------|----------------------|
| Eva         | Look up song history |
| Oliver      | Compare two songs    |
| Miyuki      | View artist profile  |
| James       | Explain a song's chart run (AI) |
---
## Entities
### Song
One song on the charts, identified by its Spotify link, with its title, artists and release date (the genre comes from the iTunes lookup and travels with the song's chart facts).
### ChartEntry
One song's position on one day's chart: the date, rank and number of streams.
### ChartHistory
All the chart entries of one song in one country, used to work out its best rank, days on the chart and recent trend.
### Country
One of the four charts we keep: Canada, US, UK or Global.
### Artist
One artist, identified by their Spotify link, with their name, current monthly listeners and listener rank (the listener numbers can be missing for artists not in the listener ranking).
### ArtistPerformance
One artist's position on one chart on one day: the date, country, rank, and the peak rank and days on the chart reported on that date.
### ArtistChartRun
All the performances of one artist on one chart, used to work out their best rank and its date, days charted, average rank and latest all-time totals.
### FavouriteSongs
The fan's favourite songs, newest first. The same song can never be in the list twice.

---
## API Usage
### API #1:
### - Name: Anthropic Java AI API (with maven integration)
### - Link: https://platform.claude.com/docs/en/cli-sdks-libraries/sdks/java
### - Explains a song's chart run in plain language and answers the fan's question about it
### API #2
### - Name: JFreeChart
### - Link: https://www.jfree.org/jfreechart/
### - Creates bar and line graphs
### API #3
### - Name: iTunes Search API
### - Link: https://performance-partners.apple.com/search-api
### - Looks up each song's genre (our chart data has no genres). Free, no key needed.
---
## Data
- **Source:** the Kaggle dataset
  [`gonzalopezgil/spotify-charts-daily-updated`](https://www.kaggle.com/datasets/gonzalopezgil/spotify-charts-daily-updated). The chart numbers themselves come from Spotify's public charts.
- **What we kept:** the dataset was exported to CSV files in `data/` and cut down to four charts
  (Canada, United States, United Kingdom, Global). Daily charts cover 2026-09-10 to 2026-11-08.
- **Cover art:** the image links in `data/artwork.csv` point to Spotify's image servers, so the app
  needs no extra API for pictures.
- **Genres:** none of the files have a genre column, so genres come from the iTunes Search API
  (API #3 above).
- The reasons behind these choices, and their trade-offs, are in [docs/DECISIONS.md](docs/DECISIONS.md).
---
## Design diagrams

In the Compare use case the interactor depends on interfaces defined in the use-case layer.
The CSV adapter and presenter implement those interfaces.

```mermaid
classDiagram
  CompareSongsController --> CompareSongsInputBoundary
  CompareSongsInputBoundary <|.. CompareSongsInteractor
  CompareSongsInteractor --> CompareSongsDataAccessInterface
  CompareSongsInteractor --> CompareSongsOutputBoundary
  CompareSongsInteractor --> ChartHistory
  CompareSongsDataAccessInterface <|.. CsvChartDataAccessObject
  CompareSongsOutputBoundary <|.. CompareSongsPresenter
  CompareSongsPresenter --> CompareSongsViewModel
```

```mermaid
sequenceDiagram
  participant View as Compare view
  participant Controller
  participant UseCase as Compare interactor
  participant Data as Chart data
  participant Presenter
  View->>Controller: Find keywords or compare selected IDs
  Controller->>UseCase: Submit inputs
  UseCase->>Data: Look up recordings and market histories
  Data-->>UseCase: Songs and chart histories
  UseCase->>Presenter: Choices, comparison or failure
  Presenter-->>View: ViewModel publishes new state
```

## How to Run
You need JDK 22 and Maven.

1. Optional: add a line `ANTHROPIC_API_KEY=sk-ant-...` to the `.env` file in the project folder (the same git-ignored file that holds the Kaggle key), or set it as an environment variable, which wins if both are set. Without a key the chart facts still show, and the explanation says it is unavailable.
2. Run `mvn compile exec:java` from the project folder containing `data/`.
---
## Demo and verification

Run `mvn clean verify` for the tests, Checkstyle, and the JaCoCo report.
Use `target/site/jacoco/index.html` to check Entity and Use Case coverage for the milestone.
The [team rehearsal guide](docs/DEMO.md) includes the four live examples and speaker handoffs.
