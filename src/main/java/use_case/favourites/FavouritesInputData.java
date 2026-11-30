package use_case.favourites;

/**
 * Input for one favourites action. Fields an action doesn't use are empty strings.
 *
 * @param query the search text, for {@link FavouritesInputBoundary#search}
 * @param songUri the chosen or selected song, for add and remove
 * @param market the market's country code, such as {@code "ca"}
 */
public record FavouritesInputData(String query, String songUri, String market) {
  private static final String UNUSED = "";

  /**
   * Input for showing the favourites in a market.
   *
   * @param market the market's country code
   * @return the input data
   */
  public static FavouritesInputData forShow(String market) {
    return new FavouritesInputData(UNUSED, UNUSED, market);
  }

  /**
   * Input for searching songs to add.
   *
   * @param query a full title or keywords
   * @param market the market's country code
   * @return the input data
   */
  public static FavouritesInputData forSearch(String query, String market) {
    return new FavouritesInputData(query, UNUSED, market);
  }

  /**
   * Input for adding or removing one song.
   *
   * @param songUri the song's uri
   * @param market the market's country code
   * @return the input data
   */
  public static FavouritesInputData forSong(String songUri, String market) {
    return new FavouritesInputData(UNUSED, songUri, market);
  }
}
