package use_case.explain_song;

/**
 * The result of explaining a song. Exactly one of {@code explanation} and {@code explanationError}
 * is non-null.
 *
 * @param facts the computed chart facts
 * @param coverArtUrl the cover art image URL, or null if none
 * @param explanation the written explanation, or null if it could not be generated
 * @param explanationError a short reason the explanation is missing, or null if it exists
 */
public record ExplainSongOutputData(
    SongFacts facts, String coverArtUrl, String explanation, String explanationError) {}
