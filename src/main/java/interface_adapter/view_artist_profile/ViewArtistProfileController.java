package interface_adapter.view_artist_profile;

import use_case.view_artist_profile.ViewArtistProfileInputBoundary;
import use_case.view_artist_profile.ViewArtistProfileInputData;

/** Controller: turns the fan's input into a call to the use case. */
public class ViewArtistProfileController {
  private final ViewArtistProfileInputBoundary interactor;

  /**
   * Creates the controller.
   *
   * @param interactor the use case to run
   */
  public ViewArtistProfileController(ViewArtistProfileInputBoundary interactor) {
    this.interactor = interactor;
  }

  /**
   * Runs the use case for an artist name.
   *
   * @param artistName the name the fan typed
   */
  public void execute(String artistName) {
    execute(artistName, "");
  }

  /** Looks up the selected artist within the current search results. */
  public void execute(String artistName, String selectedUri) {
    interactor.execute(new ViewArtistProfileInputData(artistName, selectedUri));
  }
}
