package use_case.compare_songs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Song;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import use_case.compare_songs.CompareSongsOutputData.SongChoices;
import use_case.compare_songs.CompareSongsOutputData.Winner;

class CompareSongsInteractorTest {
  private static final String CANADA = "ca";
  private static final LocalDate PEAK_DATE = LocalDate.of(2026, 9, 1);
  private static final LocalDate RECORDED_DATE = LocalDate.of(2026, 11, 8);
  private static final Song FIRST = new Song("first", "First", "Artist A", null);
  private static final Song SECOND = new Song("second", "Second", "Artist B", null);
  private static final Song ALTERNATE = new Song("alternate", "First", "Artist C", null);

  private final InMemoryData data = new InMemoryData();
  private final RecordedOutput output = new RecordedOutput();
  private final CompareSongsInteractor interactor = new CompareSongsInteractor(data, output);

  @Test
  void betterPeakWinsEvenWhenOtherSongHasMoreDaysAndBetterAverage() {
    data.histories.put(FIRST.uri(), history(1, 30, 12));
    data.histories.put(SECOND.uri(), history(2, 100, 4));

    compare(" first  ", "SECOND", CANADA);

    assertNotNull(output.result);
    assertEquals(1, output.result.first().bestRank());
    assertEquals(PEAK_DATE, output.result.first().bestRankDate());
    assertEquals(30, output.result.first().daysCharted());
    assertEquals(12.0, output.result.first().averageRank());
    assertEquals(Winner.FIRST, output.result.bestRankWinner());
    assertEquals(Winner.SECOND, output.result.daysChartedWinner());
    assertEquals(Winner.SECOND, output.result.averageRankWinner());
    assertEquals(Winner.FIRST, output.result.overallWinner());
  }

  @Test
  void moreDaysBreaksPeakTie() {
    data.histories.put(FIRST.uri(), history(1, 30, 10));
    data.histories.put(SECOND.uri(), history(1, 45, 12));

    compare("First", "Second", CANADA);

    assertEquals(Winner.TIE, output.result.bestRankWinner());
    assertEquals(Winner.SECOND, output.result.overallWinner());
  }

  @Test
  void matchingPeakAndDaysTieEvenWhenAverageRanksDiffer() {
    data.histories.put(FIRST.uri(), history(1, 30, 10));
    data.histories.put(SECOND.uri(), history(1, 30, 12));

    compare("First", "Second", CANADA);

    assertEquals(Winner.FIRST, output.result.averageRankWinner());
    assertEquals(Winner.TIE, output.result.overallWinner());
  }

  @Test
  void blankTitleProducesValidationMessage() {
    compare("First", "  ", CANADA);

    assertEquals("Enter two song titles.", output.error);
    assertNull(output.result);
  }

  @Test
  void twoTitlesForTheSameCanonicalSongAreRejected() {
    data.matches.put("first re-release", List.of(FIRST));

    compare("First", "First re-release", CANADA);

    assertEquals("Pick two different songs.", output.error);
  }

  @Test
  void unknownTitleProducesNotFoundMessage() {
    compare("First", "Missing", CANADA);

    assertEquals("Song not found: Missing", output.error);
  }

  @Test
  void knownSongsMayHaveNoDataInSelectedMarket() {
    data.histories.put(FIRST.uri(), history(1, 30, 10));
    data.histories.put(SECOND.uri(), history(2, 45, 12));

    compare("First", "Second", "gb");

    assertEquals("No chart data for: First", output.error);
  }

  @Test
  void sharedTitleCanResolveToTwoDifferentSongs() {
    data.matches.put("first", List.of(FIRST, ALTERNATE));
    data.histories.put(FIRST.uri(), history(1, 30, 6));
    data.histories.put(ALTERNATE.uri(), history(2, 10, 12));

    compare("First", "First", CANADA);

    assertEquals(List.of(FIRST, ALTERNATE), output.choices.first());
    assertEquals(List.of(FIRST, ALTERNATE), output.choices.second());
    assertNull(output.result);

    interactor.execute(new CompareSongsInputData("First", "First", CANADA, "alternate", "first"));

    assertEquals(ALTERNATE, output.result.first().song());
    assertEquals(FIRST, output.result.second().song());
    assertEquals(Winner.SECOND, output.result.overallWinner());
  }

  @Test
  void chosenRecordingThatNoLongerExistsSaysSoInsteadOfNotFound() {
    data.histories.put(FIRST.uri(), history(1, 30, 6));
    data.histories.put(SECOND.uri(), history(2, 10, 12));

    interactor.execute(new CompareSongsInputData("First", "Second", CANADA, "first", "gone"));

    assertEquals(
        "The chosen recording of Second is no longer in the chart data. Search for it again.",
        output.error);
    assertNull(output.result);
  }

  @Test
  void findReportsMissingInputAndUnknownKeywordsWithoutSelectingASong() {
    interactor.findSongs("   ", true);
    assertEquals("Enter a song title or keywords.", output.error);
    interactor.findSongs("  missing  ", false);
    assertEquals("Song not found: missing", output.error);
    assertNull(output.choices);
  }

  private void compare(String first, String second, String country) {
    interactor.execute(new CompareSongsInputData(first, second, country, "", ""));
  }

  private static ChartHistory history(int peak, int days, int dailyRank) {
    return new ChartHistory(
        List.of(
            new ChartEntry(
                RECORDED_DATE, CANADA, dailyRank, 100, peak, PEAK_DATE, days, 1, "NO_CHANGE")));
  }

  private static final class InMemoryData implements CompareSongsDataAccessInterface {
    private final Map<String, List<Song>> matches =
        new HashMap<>(Map.of("first", List.of(FIRST), "second", List.of(SECOND)));
    private final Map<String, ChartHistory> histories = new HashMap<>();

    @Override
    public List<Song> findSongsByTitle(String title) {
      return matches.getOrDefault(title.toLowerCase(Locale.ROOT), List.of());
    }

    @Override
    public List<Song> searchSongsByTitle(String query) {
      return findSongsByTitle(query);
    }

    @Override
    public Optional<ChartHistory> findChartHistory(String songUri, String country) {
      return CANADA.equals(country)
          ? Optional.ofNullable(histories.get(songUri))
          : Optional.empty();
    }
  }

  private static final class RecordedOutput implements CompareSongsOutputBoundary {
    private CompareSongsOutputData result;
    private SongChoices choices;
    private String error;

    @Override
    public void prepareSuccessView(CompareSongsOutputData output) {
      result = output;
    }

    @Override
    public void prepareSelectionView(SongChoices output) {
      choices = output;
    }

    @Override
    public void prepareFailView(String message) {
      error = message;
    }
  }
}
