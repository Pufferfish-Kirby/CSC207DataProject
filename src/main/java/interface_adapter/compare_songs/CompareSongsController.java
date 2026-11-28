package interface_adapter.compare_songs;

import use_case.compare_songs.CompareSongsInputBoundary;
import use_case.compare_songs.CompareSongsInputData;

/** Starts a comparison from the titles, chart market, and optional song selections in the form. */
public final class CompareSongsController {
  private final CompareSongsInputBoundary interactor;

  /** Connects the controller to the comparison input boundary. */
  public CompareSongsController(CompareSongsInputBoundary interactor) {
    this.interactor = interactor;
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
}
