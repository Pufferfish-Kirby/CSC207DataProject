package interface_adapter.song_history;

import entity.Song;
import entity.Trend;
import interface_adapter.song_history.SongHistoryState.HistoryResult;
import interface_adapter.song_history.SongHistoryState.RankPoint;
import interface_adapter.song_history.SongHistoryState.SongOption;
import java.util.List;
import java.util.Optional;
import use_case.song_history.SongHistoryOutputBoundary;
import use_case.song_history.SongHistoryOutputData;

/** Formats a song's chart history and messages for the view model. */
public final class SongHistoryPresenter implements SongHistoryOutputBoundary {
  /** The most matches listed, the same limit as the Compare and Favourites tabs. */
  private static final int MAX_OPTIONS = 50;

  private final SongHistoryViewModel viewModel;

  /** Connects the presenter's output to the view model. */
  public SongHistoryPresenter(SongHistoryViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(SongHistoryOutputData output) {
    final String label = songLabel(output.song());
    final List<String> facts =
        List.of(
            "Latest rank: #" + output.currentRank() + " on " + output.currentRankDate(),
            "Best rank (all-time): #" + output.bestRank() + " on " + output.bestRankDate(),
            "Days on the chart (all-time): " + output.daysCharted(),
            "Trend: " + trendText(output.trend()));
    final List<RankPoint> points =
        output.dailyEntries().stream()
            .map(entry -> new RankPoint(entry.date(), entry.rank()))
            .toList();
    viewModel.setState(
        new SongHistoryState(
            label + " is " + headline(output.trend()) + ".",
            List.of(),
            Optional.of(new HistoryResult(label, facts, points))));
  }

  @Override
  public void prepareSelectionView(List<Song> matches) {
    final List<SongOption> options =
        matches.stream()
            .limit(MAX_OPTIONS)
            .map(song -> new SongOption(song.uri(), optionLabel(song)))
            .toList();
    final String message =
        matches.size() > MAX_OPTIONS
            ? "Showing the first " + MAX_OPTIONS + " matches. Add keywords to narrow the list."
            : "Several songs match. Choose one, then click Look up.";
    viewModel.setState(new SongHistoryState(message, options, Optional.empty()));
  }

  @Override
  public void prepareFailView(String error) {
    viewModel.setState(new SongHistoryState(error, List.of(), Optional.empty()));
  }

  private static String headline(Trend trend) {
    return switch (trend) {
      case RISING -> "rising";
      case FADING -> "fading";
      case STEADY -> "holding steady";
      case NOT_ENOUGH_DATA -> "too new to call";
    };
  }

  private static String trendText(Trend trend) {
    return switch (trend) {
      case RISING -> "Rising (its recent average rank beats the week before)";
      case FADING -> "Fading (its recent average rank is worse than the week before)";
      case STEADY -> "Steady (its average rank moved by 3 places or fewer)";
      case NOT_ENOUGH_DATA -> "Not enough recorded days to tell";
    };
  }

  private static String songLabel(Song song) {
    return song.title() + " — " + song.artistNames().replace("|", ", ");
  }

  private static String optionLabel(Song song) {
    final String name = songLabel(song);
    return song.releaseDate() == null ? name : name + " (" + song.releaseDate() + ")";
  }
}
