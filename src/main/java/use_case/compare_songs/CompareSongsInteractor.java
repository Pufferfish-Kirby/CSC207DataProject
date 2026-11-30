package use_case.compare_songs;

import entity.ChartHistory;
import entity.Song;
import java.util.List;
import java.util.Optional;
import use_case.compare_songs.CompareSongsOutputData.SongChoices;
import use_case.compare_songs.CompareSongsOutputData.SongStats;
import use_case.compare_songs.CompareSongsOutputData.Winner;

/** Compares two distinct songs using their chart performance in one market. */
public final class CompareSongsInteractor implements CompareSongsInputBoundary {
  private final CompareSongsDataAccessInterface dataAccess;
  private final CompareSongsOutputBoundary presenter;

  /** Connects the song and chart lookup to the comparison's output boundary. */
  public CompareSongsInteractor(
      CompareSongsDataAccessInterface dataAccess, CompareSongsOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.presenter = presenter;
  }

  @Override
  public void findSongs(String query, boolean firstField) {
    if (query.isBlank()) {
      presenter.prepareFailView("Enter a song title or keywords.");
      return;
    }
    final List<Song> matches = dataAccess.searchSongsByTitle(query.strip());
    if (matches.isEmpty()) {
      presenter.prepareFailView("Song not found: " + query.strip());
      return;
    }
    presenter.prepareSelectionView(
        firstField ? new SongChoices(matches, List.of()) : new SongChoices(List.of(), matches));
  }

  @Override
  public void execute(CompareSongsInputData input) {
    final String firstTitle = input.firstTitle().strip();
    final String secondTitle = input.secondTitle().strip();
    if (firstTitle.isEmpty() || secondTitle.isEmpty()) {
      presenter.prepareFailView("Enter two song titles.");
      return;
    }

    final List<Song> firstMatches = findMatches(firstTitle, input.firstSelection());
    final List<Song> secondMatches = findMatches(secondTitle, input.secondSelection());
    if (firstMatches.isEmpty() || secondMatches.isEmpty()) {
      final boolean firstMissing = firstMatches.isEmpty();
      presenter.prepareFailView(
          notFoundMessage(
              firstMissing ? firstTitle : secondTitle,
              firstMissing ? input.firstSelection() : input.secondSelection()));
      return;
    }
    if (firstMatches.size() > 1 || secondMatches.size() > 1) {
      presenter.prepareSelectionView(
          new SongChoices(
              firstMatches.size() > 1 ? firstMatches : List.of(),
              secondMatches.size() > 1 ? secondMatches : List.of()));
      return;
    }

    final Song first = firstMatches.getFirst();
    final Song second = secondMatches.getFirst();
    if (first.uri().equals(second.uri())) {
      presenter.prepareFailView("Pick two different songs.");
      return;
    }

    final Optional<ChartHistory> firstHistory =
        dataAccess.findChartHistory(first.uri(), input.country());
    final Optional<ChartHistory> secondHistory =
        dataAccess.findChartHistory(second.uri(), input.country());
    if (firstHistory.isEmpty() || secondHistory.isEmpty()) {
      final Song missingHistory = firstHistory.isEmpty() ? first : second;
      presenter.prepareFailView("No chart data for: " + missingHistory.title());
      return;
    }

    presenter.prepareSuccessView(
        compare(stats(first, firstHistory.get()), stats(second, secondHistory.get())));
  }

  /**
   * A chosen recording can only go missing when it came from a saved pair whose song has since left
   * the data, so that case gets its own message instead of a plain "not found".
   */
  private static String notFoundMessage(String title, String selectedUri) {
    if (selectedUri.isEmpty()) {
      return "Song not found: " + title;
    }
    return "The chosen recording of "
        + title
        + " is no longer in the chart data. Search for it again.";
  }

  private List<Song> findMatches(String title, String selectedUri) {
    if (selectedUri.isEmpty()) {
      final List<Song> exact = dataAccess.findSongsByTitle(title);
      return exact.size() == 1 ? exact : dataAccess.searchSongsByTitle(title);
    }
    return dataAccess.searchSongsByTitle(title).stream()
        .filter(song -> song.uri().equals(selectedUri))
        .toList();
  }

  private static SongStats stats(Song song, ChartHistory history) {
    return new SongStats(
        song,
        history.bestRank(),
        history.bestRankDate(),
        history.daysCharted(),
        history.averageRank());
  }

  private static CompareSongsOutputData compare(SongStats first, SongStats second) {
    final Winner bestRank = winner(Integer.compare(second.bestRank(), first.bestRank()));
    final Winner daysCharted = winner(Integer.compare(first.daysCharted(), second.daysCharted()));
    final Winner averageRank = winner(Double.compare(second.averageRank(), first.averageRank()));
    final Winner overall = bestRank == Winner.TIE ? daysCharted : bestRank;
    return new CompareSongsOutputData(first, second, bestRank, daysCharted, averageRank, overall);
  }

  private static Winner winner(int comparison) {
    if (comparison > 0) {
      return Winner.FIRST;
    }
    if (comparison < 0) {
      return Winner.SECOND;
    }
    return Winner.TIE;
  }
}
