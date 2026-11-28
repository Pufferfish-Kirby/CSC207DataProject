package use_case.compare_songs;

import use_case.compare_songs.ComparisonBookmarkDataAccessInterface.SavedPair;

/** Saves and reopens a comparison. */
public interface ComparisonBookmarkInputBoundary {
  /** Saves the selected songs and market from the current comparison. */
  void savePair(SavedPair pair);

  /** Reopens the saved songs and compares them using the current chart data. */
  void loadPair();
}
