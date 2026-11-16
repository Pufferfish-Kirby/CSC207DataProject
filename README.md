## CSC207 DATAProject
# Project Name
## Team Information
### Team Members
- Eva
- James
- Oliver
- Miyuki

---
## Project Description
### Domain
[Project description]
---
## User Stories
### As a music fan, I want to look up a song’s chart history so that I can see whether it’s rising or fading.
### As a music fan, I want to compare two songs side by side so that I can settle which one performed better.
### As a music fan, I want to see an artist’s chart stats (best rank, total days charted) so that I can gauge how big they really are.
### AI (James)
(Add additional user stories as needed.)
---
## Use Cases
### Look up song history (Eva)
### Compare two songs (Oliver)
**User story:** As a music fan, I want to compare two songs side by side so that I can settle which one performed better.

**Primary actor:** Music fan

**Preconditions:** Chart data is loaded.

**Trigger:** The fan enters two song titles and clicks "Compare".

**Main success scenario:**
1. The fan enters two song titles and clicks "Compare".
2. The system looks up both songs and their chart history.
3. The system calculates each song's best rank, date of best rank, days charted, and average rank.
4. The system decides which song performed better: the lower best rank wins; if tied, the song with more days charted wins; if still tied, the result is a tie.
5. The system displays both songs' stats side by side, marks the better song for each metric, and shows an overall result.

**Extensions:**
- 1a. Either field is empty → the system asks the fan to enter two songs.
- 1b. Both titles refer to the same song → the system asks the fan to pick two different songs.
- 2a. A song cannot be found → the system shows "Song not found: <title>".
- 2b. A song has no chart data → the system shows "No chart data for: <title>".

**Classes:** `CompareSongsInteractor`, `CompareSongsController`, `CompareSongsPresenter`, `CompareSongsViewModel`, `CompareSongsView`, entities `Song` and `ChartEntry`.


### View artist profile (Miyuki)
### AI (James)
(Add additional use cases as needed.)
---
## Minimal Viable Product (MVP)
| Team Member | MVP Use Case         |
|-------------|----------------------|
| Eva.        | Look up song history |
| Oliver      | Compare two songs    |
| Miyuki      | View artist profile  |
| James       | AI                   |
---
## Entities
### Entity 1
### Entity 2
(Add additional entities as needed.)
---
## API Usage
**API Name:**
**Documentation:** [Link]
**How it is used in the program:**
### API #1:
### - Name: Anthropic Java AI API (with maven integration)
### - Link: https://platform.claude.com/docs/en/cli-sdks-libraries/sdks/java
### - Summarize chart run	and get recommendations
### API #2
### - Name: JFreeChart
### - Link: https://www.jfree.org/jfreechart/
### - Creates bar and line graphs
### API #3
### - Name: iTunes Search API
### - Link: https://performance-partners.apple.com/search-api
### - Looks up each song's genre (our chart data has no genres). Free, no key needed.
---
## Design Diagrams 
### UML Class Diagram
### Sequence Diagrams
---
## How to Run
[Instructions for running the program.]
### Run the main java file.
---
## Notes
[Any additional project information.]
