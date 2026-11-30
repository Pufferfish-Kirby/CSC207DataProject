package use_case.favourites;

/** Presents the results of the favourites actions. */
public interface FavouritesOutputBoundary {
  /**
   * Presents the favourites, search choices and a message.
   *
   * @param outputData what to show
   */
  void prepareSuccessView(FavouritesOutputData outputData);

  /**
   * Presents a message without changing the favourites or choices on screen.
   *
   * @param error the message
   */
  void prepareFailView(String error);

  /**
   * Presents a search that found nothing: clears the choices but keeps the favourites.
   *
   * @param error the message
   */
  void prepareSearchFailView(String error);

  /**
   * Presents a saved favourites file that cannot be read: no favourites, and no editing.
   *
   * @param error the message
   */
  void prepareUnreadableView(String error);
}
