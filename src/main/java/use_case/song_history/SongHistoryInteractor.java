package use_case.song_history;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Song;
import java.util.List;
import java.util.Optional;

/** Looks up one song's chart history in a market and reports whether it is rising or fading. */
public final class SongHistoryInteractor implements SongHistoryInputBoundary {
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

    final ChartHistory chart = history.get();
    final ChartEntry latest = chart.latest();
    presenter.prepareSuccessView(
        new SongHistoryOutputData(
            song,
            input.country(),
            chart.dailyEntries(),
            latest.rank(),
            latest.date(),
            chart.bestRank(),
            chart.bestRankDate(),
            chart.daysCharted(),
            chart.trend()));
  }

  /**
   * Uses a title that names exactly one song directly; otherwise searches by keywords. Keeps the
   * fan's pick if it is still among the matches; otherwise returns every match.
   */
  private List<Song> findMatches(String title, String selectedUri) {
    final List<Song> exact = dataAccess.findSongsByTitle(title);
    final List<Song> matches = exact.size() == 1 ? exact : dataAccess.searchSongsByTitle(title);
    final List<Song> selected =
        matches.stream().filter(song -> song.uri().equals(selectedUri)).toList();
    return selected.isEmpty() ? matches : selected;
  }
}
