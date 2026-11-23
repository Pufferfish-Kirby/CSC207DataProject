package use_case.song_history;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Song;
import java.util.List;
import java.util.Optional;
import use_case.song_history.SongHistoryOutputData.Trend;

/** Looks up one song's chart history in a market and decides whether it is rising or fading. */
public final class SongHistoryInteractor implements SongHistoryInputBoundary {
  private static final int TREND_WINDOW_DAYS = 7;
  private static final int MIN_WINDOW_DAYS = 2;
  private static final double STEADY_THRESHOLD = 3.0;

  private final SongHistoryDataAccessInterface dataAccess;
  private final SongHistoryOutputBoundary presenter;

  /** Connects the song and chart lookup to the history's output boundary. */
  public SongHistoryInteractor(
      SongHistoryDataAccessInterface dataAccess, SongHistoryOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(SongHistoryInputData input) {
    final String title = input.title().strip();
    if (title.isEmpty()) {
      presenter.prepareFailView("Enter a song title.");
      return;
    }

    final List<Song> matches = findMatches(title, input.selectedUri());
    if (matches.isEmpty()) {
      presenter.prepareFailView("Song not found: " + title);
      return;
    }
    if (matches.size() > 1) {
      presenter.prepareSelectionView(matches);
      return;
    }

    final Song song = matches.getFirst();
    final Optional<ChartHistory> history = dataAccess.findChartHistory(song.uri(), input.country());
    if (history.isEmpty()) {
      presenter.prepareFailView("No chart data for: " + song.title());
      return;
    }

    final List<ChartEntry> entries = history.get().dailyEntries();
    final ChartEntry latest = entries.getLast();
    presenter.prepareSuccessView(
        new SongHistoryOutputData(
            song,
            input.country(),
            entries,
            latest.rank(),
            latest.date(),
            history.get().bestRank(),
            history.get().bestRankDate(),
            history.get().daysCharted(),
            trend(entries)));
  }

  /** Keeps the fan's pick if it still matches the title; otherwise returns every match. */
  private List<Song> findMatches(String title, String selectedUri) {
    final List<Song> matches = dataAccess.findSongsByTitle(title);
    final List<Song> selected =
        matches.stream().filter(song -> song.uri().equals(selectedUri)).toList();
    return selected.isEmpty() ? matches : selected;
  }

  /**
   * Compares the average rank of the latest recorded days with the days just before them. Lower
   * ranks are better, so a drop in the average of more than the threshold means rising.
   */
  private static Trend trend(List<ChartEntry> entries) {
    final int window = Math.min(TREND_WINDOW_DAYS, entries.size() / 2);
    if (window < MIN_WINDOW_DAYS) {
      return Trend.NOT_ENOUGH_DATA;
    }
    final int size = entries.size();
    final double previous = meanRank(entries.subList(size - 2 * window, size - window));
    final double recent = meanRank(entries.subList(size - window, size));
    final double improvement = previous - recent;
    if (improvement > STEADY_THRESHOLD) {
      return Trend.RISING;
    }
    if (improvement < -STEADY_THRESHOLD) {
      return Trend.FADING;
    }
    return Trend.STEADY;
  }

  private static double meanRank(List<ChartEntry> window) {
    return window.stream().mapToInt(ChartEntry::rank).average().orElseThrow();
  }
}
