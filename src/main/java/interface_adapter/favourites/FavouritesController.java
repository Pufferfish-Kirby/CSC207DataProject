package interface_adapter.favourites;

import use_case.favourites.FavouritesInputBoundary;
import use_case.favourites.FavouritesInputData;

/** Turns Favourites screen actions into favourites use case input. */
public final class FavouritesController {
  private final FavouritesInputBoundary interactor;

  /**
   * Creates the controller.
   *
   * @param interactor the favourites use case
   */
  public FavouritesController(FavouritesInputBoundary interactor) {
    this.interactor = interactor;
  }

  /**
   * Shows the favourites in a market.
   *
   * @param market the market's country code
   */
  public void show(String market) {
    interactor.show(FavouritesInputData.forShow(market));
  }

  /**
   * Searches for songs to add.
   *
   * @param query the text the fan typed
   * @param market the market's country code
   */
  public void search(String query, String market) {
    interactor.search(FavouritesInputData.forSearch(query, market));
  }

  /**
   * Adds the chosen search result.
   *
   * @param songUri the chosen song's uri
   * @param market the market's country code
   */
  public void add(String songUri, String market) {
    interactor.add(FavouritesInputData.forSong(songUri, market));
  }

  /**
   * Removes the selected favourite.
   *
   * @param songUri the selected favourite's uri
   * @param market the market's country code
   */
  public void remove(String songUri, String market) {
    interactor.remove(FavouritesInputData.forSong(songUri, market));
  }
}
