package use_case.compare_songs;

import entity.Country;
import java.io.IOException;
import java.util.Optional;
import use_case.compare_songs.ComparisonBookmarkDataAccessInterface.SavedPair;

/** Stores comparison inputs and delegates chart calculations to the comparison use case. */
public final class ComparisonBookmarkInteractor implements ComparisonBookmarkInputBoundary {
  private final ComparisonBookmarkDataAccessInterface bookmarks;
  private final CompareSongsInputBoundary comparison;
  private final ComparisonBookmarkOutputBoundary presenter;

  /** Connects storage, the comparison use case, and the bookmark presenter. */
  public ComparisonBookmarkInteractor(
      ComparisonBookmarkDataAccessInterface bookmarks,
      CompareSongsInputBoundary comparison,
      ComparisonBookmarkOutputBoundary presenter) {
    this.bookmarks = bookmarks;
    this.comparison = comparison;
    this.presenter = presenter;
  }

  @Override
  public void savePair(SavedPair pair) {
    try {
      bookmarks.save(pair);
      presenter.prepareBookmarkMessage("Comparison saved.");
    } catch (IOException error) {
      presenter.prepareBookmarkMessage("Could not save the comparison: " + error.getMessage());
    }
  }

  @Override
  public void loadPair() {
    final Optional<SavedPair> saved;
    try {
      saved = bookmarks.load();
    } catch (IOException error) {
      presenter.prepareBookmarkMessage("Could not load the comparison: " + error.getMessage());
      return;
    }
    if (saved.isEmpty()) {
      presenter.prepareBookmarkMessage("No saved comparison yet.");
      return;
    }

    final SavedPair pair = saved.get();
    final Country market;
    try {
      market = Country.fromCode(pair.market());
    } catch (IllegalArgumentException error) {
      presenter.prepareBookmarkMessage("Could not load the comparison: Unknown saved market.");
      return;
    }
    presenter.prepareRestoredPair(pair, market);
    comparison.execute(
        new CompareSongsInputData(
            pair.firstTitle(),
            pair.secondTitle(),
            market.code(),
            pair.firstUri(),
            pair.secondUri()));
  }
}
