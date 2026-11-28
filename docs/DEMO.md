# Spotify Charts Explorer team rehearsal

Run from the project root with Java 22 and Maven. Run `mvn clean verify`, then
`mvn compile exec:java`. The four Swing tabs use the bundled snapshot from September 10
through November 8, 2026. North American examples below use Canada unless noted.

| Time | Speaker | Action and handoff |
| --- | --- | --- |
| 0:00–1:00 | Eva | Introduce the four questions a music fan can ask about the same chart snapshot. |
| 1:00–3:00 | Eva | Look up **Flashing Lights** in Canada. Its latest recorded rank is **#170** on Nov 8. Switch to United States and click **Look up** again for **#63**. Point out the gap in the chart line where no daily rank is recorded. Hand off with “What if we want to compare it with another recording?” |
| 3:00–5:30 | Oliver | On **Compare two songs**, type **see you again**, click **Find**, and choose **See You Again (feat. Kali Uchis)** by Tyler, The Creator and Kali Uchis. Enter **Flashing Lights** in the other field. Click **Compare** in Canada. Tyler's recording wins on all-time peak, **#11 versus #77**. The recorded average favors Flashing Lights, **177.2391 versus 190.0000**. Lower ranks are better. |
| 5:30–6:30 | Oliver | Click **Save pair**, close the app, relaunch from the same folder, and click **Load saved pair**. Both recordings and the market come back. The URI identifies the recording even when several songs share a title. Hand off with “How does Tyler do as an artist across markets?” |
| 6:30–8:15 | Miyuki | Open **View artist profile**, enter **Tyler, The Creator**, then **View Profile**. The snapshot lists **36,143,440** monthly listeners. His best recorded artist rank in Canada is **#88**, with **60** recorded days. These numbers describe the artist across songs. |
| 8:15–10:15 | James | Open **Explain a song**. Enter **Flashing Lights**, artist **Kanye West**, choose Canada and click **Explain**. Show the 60-day best of **#141** alongside the all-time peak of **#77**. With a configured API key, try “How does the latest rank compare with the recorded best?” Without a key, the facts still appear and the app labels the unavailable AI summary. |
| 10:15–12:15 | Oliver and James | Trace the comparison through its controller, interactor and presenter. Explain how the CSV adapter implements a use-case interface, and how the insight proxy caches a successful answer within a running session. |
| 12:15–13:15 | Eva and Miyuki | Show the JaCoCo package report, one interactor test with a fake and the example keyword-search review in PR #6. |
| 13:15–15:00 | All four | Buffer and questions. Agree who answers each design question before the lab. |

## Examples for questions

- **Which song wins?** Compare first uses the lower historical peak rank. A tie goes to the song with more historical days charted. Equal peaks and days give an overall tie. The windowed average remains visible as a separate metric.
- **What do you store?** The saved pair contains both canonical song titles, both Spotify URIs and the market. Loading it runs the comparison again. The chart CSVs are bundled, the bookmark persists across app launches, and the AI proxy cache lasts one session.
- **Does the app update daily?** The Kaggle source supplies daily data. This build reads the bundled CSV snapshot. The last chart date shown here is November 8.
- **How does the app handle a missing day?** Song history leaves a break in its line. Average rank includes only recorded chart appearances.
- **Where do the interfaces belong?** Compare owns its input, output and chart-data contracts. A test supplies an in-memory data source instead of parsing CSV. The interactor makes the decision, and the presenter formats it.
- **Which design choices are visible?** Dependency Inversion lets the interactor depend on the chart lookup interface. Single Responsibility separates chart calculations from Swing formatting. The Proxy wraps the AI writer and reuses successful answers for identical facts and questions.

## Before presenting together

Each member should run their own scenario on the presentation laptop. Time one uninterrupted rehearsal
with all four people. Agree on the handoffs, record the actual elapsed time, and apply any feedback
from the TA. Test the live AI summary on that machine if James plans to show it.
