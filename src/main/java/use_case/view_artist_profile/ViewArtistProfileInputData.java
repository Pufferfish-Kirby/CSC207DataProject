package use_case.view_artist_profile;

/**
 * Input data for the use case.
 *
 * @param artistName the artist name the fan typed
 * @param selectedUri the recording artist selected from a previous search, if any
 */
public record ViewArtistProfileInputData(String artistName, String selectedUri) {
  /** Starts a search without a previous selection. */
  public ViewArtistProfileInputData(String artistName) {
    this(artistName, "");
  }
}
