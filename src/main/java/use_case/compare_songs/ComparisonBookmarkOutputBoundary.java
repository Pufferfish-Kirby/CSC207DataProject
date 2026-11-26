package use_case.compare_songs;

import entity.Country;
import use_case.compare_songs.ComparisonBookmarkDataAccessInterface.SavedPair;

/** Presents the result of saving or opening a comparison. */
public interface ComparisonBookmarkOutputBoundary {
  /** Presents a status message next to the comparison. */
  void prepareBookmarkMessage(String message);

  /** Restores the form before presenting the recalculated comparison. */
  void prepareRestoredPair(SavedPair pair, Country market);
}
