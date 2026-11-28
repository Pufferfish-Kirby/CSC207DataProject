package interface_adapter.compare_songs;

import entity.Country;
import entity.Song;
import interface_adapter.compare_songs.CompareSongsState.Comparison;
import interface_adapter.compare_songs.CompareSongsState.DisplaySong;
import interface_adapter.compare_songs.CompareSongsState.Metric;
import interface_adapter.compare_songs.CompareSongsState.RestoredPair;
import interface_adapter.compare_songs.CompareSongsState.SongOption;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import use_case.compare_songs.CompareSongsOutputBoundary;
import use_case.compare_songs.CompareSongsOutputData;
import use_case.compare_songs.CompareSongsOutputData.SongChoices;
import use_case.compare_songs.CompareSongsOutputData.SongStats;
import use_case.compare_songs.CompareSongsOutputData.Winner;
import use_case.compare_songs.ComparisonBookmarkDataAccessInterface.SavedPair;
import use_case.compare_songs.ComparisonBookmarkOutputBoundary;

/** Formats comparison results and messages for the view model. */
public final class CompareSongsPresenter
    implements CompareSongsOutputBoundary, ComparisonBookmarkOutputBoundary {
  private static final int MAX_OPTIONS = 50;
  private final CompareSongsViewModel viewModel;

  /** Connects the presenter's output to the view model. */
  public CompareSongsPresenter(CompareSongsViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(CompareSongsOutputData output) {
    final SongStats first = output.first();
    final SongStats second = output.second();
    final List<Metric> metrics =
        List.of(
            metric(
                "Best rank",
                "#" + first.bestRank(),
                "#" + second.bestRank(),
                output.bestRankWinner()),
            new Metric(
                "Best rank date",
                first.bestRankDate().toString(),
                second.bestRankDate().toString()),
            metric(
                "Days charted",
                Integer.toString(first.daysCharted()),
                Integer.toString(second.daysCharted()),
                output.daysChartedWinner()),
            metric(
                "Average rank (recorded days)",
                formatAverage(first.averageRank()),
                formatAverage(second.averageRank()),
                output.averageRankWinner()));
    final Comparison comparison = new Comparison(displaySong(first), displaySong(second), metrics);
    viewModel.setState(
        new CompareSongsState(
            overallMessage(output), List.of(), List.of(), Optional.of(comparison)));
  }

  @Override
  public void prepareSelectionView(SongChoices choices) {
    final boolean truncated =
        choices.first().size() > MAX_OPTIONS || choices.second().size() > MAX_OPTIONS;
    final String message =
        truncated
            ? "Showing the first "
                + MAX_OPTIONS
                + " matches per field. Add keywords to narrow the list."
            : "Choose a recording by title and artist, then click Compare.";
    viewModel.setState(
        new CompareSongsState(
            message, options(choices.first()), options(choices.second()), Optional.empty()));
  }

  @Override
  public void prepareFailView(String error) {
    viewModel.setState(new CompareSongsState(error, List.of(), List.of(), Optional.empty()));
  }

  @Override
  public void prepareBookmarkMessage(String message) {
    viewModel.setBookmarkMessage(message);
  }

  @Override
  public void prepareRestoredPair(SavedPair pair, Country market) {
    viewModel.restorePair(
        new RestoredPair(
            new SongOption(pair.firstUri(), pair.firstTitle()),
            new SongOption(pair.secondUri(), pair.secondTitle()),
            market.displayName()));
  }

  private static Metric metric(String label, String first, String second, Winner winner) {
    return new Metric(
        label,
        winner == Winner.FIRST ? first + " (better)" : first,
        winner == Winner.SECOND ? second + " (better)" : second);
  }

  private static List<SongOption> options(List<Song> songs) {
    return songs.stream().limit(MAX_OPTIONS).map(CompareSongsPresenter::songOption).toList();
  }

  private static SongOption songOption(Song song) {
    final String name = songLabel(song);
    final String label = song.releaseDate() == null ? name : name + " (" + song.releaseDate() + ")";
    return new SongOption(song.uri(), label);
  }

  private static DisplaySong displaySong(SongStats stats) {
    return new DisplaySong(
        stats.song().uri(),
        stats.song().title(),
        songLabel(stats.song()),
        stats.bestRank(),
        stats.averageRank());
  }

  private static String songLabel(Song song) {
    return song.title() + " — " + song.artistNames().replace("|", ", ");
  }

  private static String formatAverage(double average) {
    return String.format(Locale.ROOT, "%.4f", average);
  }

  private static String overallMessage(CompareSongsOutputData output) {
    if (output.overallWinner() == Winner.TIE) {
      return "Overall tie: both songs have the same best rank and days charted.";
    }
    final Song winner =
        output.overallWinner() == Winner.FIRST ? output.first().song() : output.second().song();
    final String reason =
        output.bestRankWinner() == Winner.TIE ? "more days charted" : "a better peak rank";
    return "Overall winner: " + songLabel(winner) + " (" + reason + ").";
  }
}
