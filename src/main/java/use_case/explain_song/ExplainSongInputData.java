package use_case.explain_song;

import entity.Country;

/**
 * The fan's request to explain a song's chart run.
 *
 * @param title the song title as typed
 * @param artist the artist as typed, possibly empty
 * @param country the country whose chart to explain
 * @param question the fan's own question, or an empty string if none
 */
public record ExplainSongInputData(String title, String artist, Country country, String question) {}
