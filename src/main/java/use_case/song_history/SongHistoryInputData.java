package use_case.song_history;

/**
 * A title query, a chart market, and an optional song uri chosen after a title collision.
 *
 * @param title the song title the fan typed
 * @param country the chart market code, such as {@code ca}
 * @param selectedUri the uri picked from the matches, or an empty string
 */
public record SongHistoryInputData(String title, String country, String selectedUri) {}
