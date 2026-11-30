package use_case.compare_songs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import entity.Country;
import java.io.IOException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import use_case.compare_songs.ComparisonBookmarkDataAccessInterface.SavedPair;

class ComparisonBookmarkInteractorTest {
  private static final String FILE_DETAIL = "C:\\Users\\fan\\.spotify-charts-explorer\\x.tmp";
  private static final SavedPair PAIR =
      new SavedPair("First", "spotify:track:1", "Second", "spotify:track:2", "us");

  private final FakeStore store = new FakeStore();
  private final RecordedComparison comparison = new RecordedComparison();
  private final RecordedOutput output = new RecordedOutput();
  private final ComparisonBookmarkInteractor interactor =
      new ComparisonBookmarkInteractor(store, comparison, output);

  @Test
  void savingReportsSuccess() {
    interactor.savePair(PAIR);

    assertEquals(PAIR, store.saved);
    assertEquals("Comparison saved.", output.message);
  }

  @Test
  void saveFailureDoesNotShowTheFilePath() {
    store.failure = new IOException(FILE_DETAIL);

    interactor.savePair(PAIR);

    assertEquals("Could not save the comparison.", output.message);
  }

  @Test
  void loadFailureDoesNotShowTheFilePath() {
    store.failure = new IOException(FILE_DETAIL);

    interactor.loadPair();

    assertEquals(
        "Could not load the comparison. The saved file is damaged or cannot be read.",
        output.message);
    assertNull(comparison.input);
  }

  @Test
  void loadingRestoresTheFormThenRerunsTheComparison() {
    store.saved = PAIR;

    interactor.loadPair();

    assertEquals(Country.US, output.restoredMarket);
    assertEquals(
        new CompareSongsInputData("First", "Second", "us", "spotify:track:1", "spotify:track:2"),
        comparison.input);
  }

  private static final class FakeStore implements ComparisonBookmarkDataAccessInterface {
    private SavedPair saved;
    private IOException failure;

    @Override
    public void save(SavedPair pair) throws IOException {
      if (failure != null) {
        throw failure;
      }
      saved = pair;
    }

    @Override
    public Optional<SavedPair> load() throws IOException {
      if (failure != null) {
        throw failure;
      }
      return Optional.ofNullable(saved);
    }
  }

  private static final class RecordedComparison implements CompareSongsInputBoundary {
    private CompareSongsInputData input;

    @Override
    public void findSongs(String query, boolean firstField) {}

    @Override
    public void execute(CompareSongsInputData input) {
      this.input = input;
    }
  }

  private static final class RecordedOutput implements ComparisonBookmarkOutputBoundary {
    private String message;
    private Country restoredMarket;

    @Override
    public void prepareBookmarkMessage(String message) {
      this.message = message;
    }

    @Override
    public void prepareRestoredPair(SavedPair pair, Country market) {
      restoredMarket = market;
    }
  }
}
