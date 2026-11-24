package use_case.view_artist_profile;

import java.util.List;

/** Output boundary: how the interactor hands results to the presenter. */
public interface ViewArtistProfileOutputBoundary {

  /**
   * Shows a successful result.
   *
   * @param outputData the artist's profile
   */
  void prepareSuccessView(ViewArtistProfileOutputData outputData);

  /**
   * Asks the fan to pick one of several artists that match.
   *
   * @param choices the matching artists, artists that charted first
   */
  void prepareSelectionView(List<ArtistChoice> choices);

  /**
   * Shows an error message.
   *
   * @param errorMessage what went wrong
   */
  void prepareFailView(String errorMessage);
}
