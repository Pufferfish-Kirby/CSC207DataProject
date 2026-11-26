package use_case.compare_songs;

import java.io.IOException;
import java.util.Optional;

/** Saves one comparison's input selections so a fan can open it in a later session. */
public interface ComparisonBookmarkDataAccessInterface {
  /** Canonical song titles and URIs, together with the market used for the comparison. */
  record SavedPair(
      String firstTitle, String firstUri, String secondTitle, String secondUri, String market) {}

  /** Saves the current pair, replacing the previous bookmark only after a successful write. */
  void save(SavedPair pair) throws IOException;

  /** Reads the saved inputs, or returns empty when the fan has never saved a comparison. */
  Optional<SavedPair> load() throws IOException;
}
