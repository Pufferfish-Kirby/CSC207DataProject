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
    interactor.execute(new ViewArtistProfileInputData(artistName, ""));
  }

  /**
   * Runs the use case for an artist the fan picked from the dropdown.
   *
   * @param artistUri the picked artist's URI
   */
  public void selectArtist(String artistUri) {
    interactor.execute(new ViewArtistProfileInputData("", artistUri));
  }
}
