package interface_adapter.compare_songs;

import interface_adapter.compare_songs.CompareSongsState.Comparison;
import use_case.compare_songs.CompareSongsInputBoundary;
import use_case.compare_songs.CompareSongsInputData;
import use_case.compare_songs.ComparisonBookmarkDataAccessInterface.SavedPair;
import use_case.compare_songs.ComparisonBookmarkInputBoundary;

/** Starts a comparison from the titles, chart market, and optional song selections in the form. */
public final class CompareSongsController {
  private final CompareSongsInputBoundary interactor;
  private final ComparisonBookmarkInputBoundary bookmarks;

  /** Connects the controller to the comparison and bookmark input boundaries. */
  public CompareSongsController(
      CompareSongsInputBoundary interactor, ComparisonBookmarkInputBoundary bookmarks) {
    this.interactor = interactor;
    this.bookmarks = bookmarks;
  }

  /** Finds recordings for the indicated field using the entered title or keywords. */
  public void findSongs(String query, boolean firstField) {
    interactor.findSongs(query, firstField);
  }

  /** Starts a comparison for the two titles in the selected market. */
  public void execute(
      String firstTitle,
      String secondTitle,
      String country,
      String firstSelection,
      String secondSelection) {
    interactor.execute(
        new CompareSongsInputData(
            firstTitle, secondTitle, country, firstSelection, secondSelection));
  }

  /** Saves the canonical titles and identifiers from a successful comparison. */
  public void savePair(Comparison result, String market) {
    bookmarks.savePair(
        new SavedPair(
            result.first().title(),
            result.first().uri(),
            result.second().title(),
            result.second().uri(),
            market));
  }

  /** Opens and reruns the saved comparison. */
  public void loadPair() {
    bookmarks.loadPair();
  }
}
