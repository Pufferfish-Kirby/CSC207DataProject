package use_case.view_artist_profile;

/**
 * Input data for the use case. Either a typed name, or the URI of an artist the fan picked from the
 * list of matches.
 *
 * @param artistName the artist name the fan typed (may be empty when a choice was picked)
 * @param artistUri the URI of the picked artist, or an empty string
 */
public record ViewArtistProfileInputData(String artistName, String artistUri) {}
