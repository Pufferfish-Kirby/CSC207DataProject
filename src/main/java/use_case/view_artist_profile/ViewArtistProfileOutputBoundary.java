package use_case.view_artist_profile;

import entity.Artist;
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
   * Shows an error message.
   *
   * @param errorMessage what went wrong
   */
  void prepareFailView(String errorMessage);

  /** Offers matching artists in descending listener order so the fan can select by identity. */
  void prepareSelectionView(List<Artist> artists);
}
