package use_case.favourites;

/** The actions a fan can take on their favourite songs. Results go to the output boundary. */
public interface FavouritesInputBoundary {
  /**
   * Shows the favourites with their ranks in a market, loading them the first time.
   *
   * @param inputData the market
   */
  void show(FavouritesInputData inputData);

  /**
   * Finds songs the fan can add.
   *
   * @param inputData the search text and market
   */
  void search(FavouritesInputData inputData);

  /**
   * Adds a song from the latest search results and saves the favourites.
   *
   * @param inputData the song's uri and market
   */
  void add(FavouritesInputData inputData);

  /**
   * Removes a favourite and saves the favourites.
   *
   * @param inputData the song's uri and market
   */
  void remove(FavouritesInputData inputData);
}
