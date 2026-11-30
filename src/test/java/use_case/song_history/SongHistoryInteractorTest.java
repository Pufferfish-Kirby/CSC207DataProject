package use_case.song_history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Song;
import entity.Trend;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SongHistoryInteractorTest {
  private static final String CANADA = "ca";
  private static final LocalDate START = LocalDate.of(2026, 10, 1);
  private static final LocalDate PEAK_DATE = LocalDate.of(2026, 9, 15);
  private static final Song SONG = new Song("song", "Song", "Artist A", null);
  private static final Song SONG_TWO = new Song("song-two", "Song Two", "Artist D", null);
  private static final Song OTHER = new Song("other", "Shared", "Artist B", null);
  private static final Song ALTERNATE = new Song("alternate", "Shared", "Artist C", null);

  private final InMemoryData data = new InMemoryData();
  private final RecordedOutput output = new RecordedOutput();
  private final SongHistoryInteractor interactor = new SongHistoryInteractor(data, output);

  @Test
  void betterRecentRanksMeanRising() {
    data.histories.put(SONG.uri(), history(20, 20, 20, 20, 20, 20, 20, 5, 5, 5, 5, 5, 5, 5));

    lookUp(" song ", "");

    assertEquals(Trend.RISING, output.result.trend());
    assertEquals(5, output.result.currentRank());
    assertEquals(START.plusDays(13), output.result.currentRankDate());
    assertEquals(1, output.result.bestRank());
    assertEquals(PEAK_DATE, output.result.bestRankDate());
    assertEquals(14, output.result.dailyEntries().size());
  }

  @Test
  void worseRecentRanksMeanFading() {
    data.histories.put(SONG.uri(), history(5, 5, 5, 5, 30, 30, 30, 30));

    lookUp("Song", "");

    assertEquals(Trend.FADING, output.result.trend());
  }

  @Test
  void smallMovesCountAsSteady() {
    data.histories.put(SONG.uri(), history(10, 11, 12, 10, 9, 11));

    lookUp("Song", "");

    assertEquals(Trend.STEADY, output.result.trend());
  }

  @Test
  void fewRecordedDaysAreNotEnoughForATrend() {
    data.histories.put(SONG.uri(), history(50, 3, 1));

    lookUp("Song", "");

    assertEquals(Trend.NOT_ENOUGH_DATA, output.result.trend());
  }

  @Test
  void blankTitleProducesValidationMessage() {
    lookUp("   ", "");

    assertEquals("Enter a song title.", output.error);
    assertNull(output.result);
  }

  @Test
  void unknownTitleProducesNotFoundMessage() {
    lookUp("Missing", "");

    assertEquals("Song not found: Missing", output.error);
  }

  @Test
  void songWithoutDataInMarketProducesMessage() {
    data.histories.put(SONG.uri(), history(5, 5));

    interactor.execute(new SongHistoryInputData("Song", "gb", ""));

    assertEquals("No chart data for: Song", output.error);
  }

  @Test
  void sharedTitleAsksForSelectionThenUsesIt() {
    data.histories.put(ALTERNATE.uri(), history(8, 8));

    lookUp("Shared", "");
    assertEquals(List.of(OTHER, ALTERNATE), output.choices);
    assertNull(output.result);

    lookUp("Shared", "alternate");
    assertEquals(ALTERNATE, output.result.song());
  }

  @Test
  void partialTitleListsKeywordMatchesThenUsesThePick() {
    data.histories.put(OTHER.uri(), history(3, 3));

    lookUp("sha", "");
    assertEquals(List.of(OTHER, ALTERNATE), output.choices);
    assertNull(output.result);

    lookUp("sha", "other");
    assertEquals(OTHER, output.result.song());
  }

  @Test
  void uniqueExactTitleSkipsTheListEvenWhenKeywordsMatchMore() {
    data.histories.put(SONG.uri(), history(5, 5));

    lookUp("Song", "");

    assertNull(output.choices);
    assertEquals(SONG, output.result.song());
  }

  @Test
  void staleSelectionFromAnotherTitleIsIgnored() {
    data.histories.put(SONG.uri(), history(5, 5));

    lookUp("Song", "alternate");

    assertEquals(SONG, output.result.song());
  }

  private void lookUp(String title, String selectedUri) {
    interactor.execute(new SongHistoryInputData(title, CANADA, selectedUri));
  }

  private static ChartHistory history(int... ranks) {
    final List<ChartEntry> entries = new ArrayList<>();
    for (int day = 0; day < ranks.length; day++) {
      entries.add(
          new ChartEntry(
              START.plusDays(day),
              CANADA,
              ranks[day],
              1000,
              1,
              PEAK_DATE,
              60,
              day + 1,
              "NO_CHANGE"));
    }
    return new ChartHistory(entries);
  }

  private static final class InMemoryData implements SongHistoryDataAccessInterface {
    private final Map<String, List<Song>> matches =
        Map.of("song", List.of(SONG), "shared", List.of(OTHER, ALTERNATE));
    private final List<Song> allSongs = List.of(SONG, SONG_TWO, OTHER, ALTERNATE);
    private final Map<String, ChartHistory> histories = new HashMap<>();

    @Override
    public List<Song> findSongsByTitle(String title) {
      return matches.getOrDefault(title.strip().toLowerCase(Locale.ROOT), List.of());
    }

    @Override
    public List<Song> searchSongsByTitle(String query) {
      final String wanted = query.strip().toLowerCase(Locale.ROOT);
      return allSongs.stream()
          .filter(song -> song.title().toLowerCase(Locale.ROOT).contains(wanted))
          .toList();
    }

    @Override
    public Optional<ChartHistory> findChartHistory(String songUri, String country) {
      return CANADA.equals(country)
          ? Optional.ofNullable(histories.get(songUri))
          : Optional.empty();
    }
  }

  private static final class RecordedOutput implements SongHistoryOutputBoundary {
    private SongHistoryOutputData result;
    private List<Song> choices;
    private String error;

    @Override
    public void prepareSuccessView(SongHistoryOutputData data) {
      result = data;
    }

    @Override
    public void prepareSelectionView(List<Song> matches) {
      choices = matches;
    }

    @Override
    public void prepareFailView(String message) {
      error = message;
    }
  }
}
