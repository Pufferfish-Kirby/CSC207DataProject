package use_case.compare_songs;

import use_case.compare_songs.CompareSongsOutputData.SongChoices;

/** Receives the states that can result from an attempt to compare two songs. */
public interface CompareSongsOutputBoundary {
  /** Presents the metrics, their individual winners, and the overall result. */
  void prepareSuccessView(CompareSongsOutputData output);

  /** Asks the fan to identify which song they meant by each ambiguous title. */
  void prepareSelectionView(SongChoices choices);

  /** Presents why the requested songs cannot be compared. */
  void prepareFailView(String error);
}
