package interface_adapter.view_artist_profile;

import entity.Artist;
import interface_adapter.view_artist_profile.ViewArtistProfileState.ArtistOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import use_case.view_artist_profile.ArtistChoice;
import use_case.view_artist_profile.ChartStats;
import use_case.view_artist_profile.ViewArtistProfileOutputBoundary;
import use_case.view_artist_profile.ViewArtistProfileOutputData;

/** Presenter: turns use case results into display-ready text. */
public class ViewArtistProfilePresenter implements ViewArtistProfileOutputBoundary {
  private final ViewArtistProfileViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel the view model to update
   */
  public ViewArtistProfilePresenter(ViewArtistProfileViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(ViewArtistProfileOutputData outputData) {
    ViewArtistProfileState state = new ViewArtistProfileState();
    state.setProfileText(buildText(outputData));
    publish(state);
  }

  @Override
  public void prepareSelectionView(List<ArtistChoice> choices) {
    ViewArtistProfileState state = new ViewArtistProfileState();
    state.setPrompt("Several artists match. Choose the one you mean:");
    List<ArtistOption> options = new ArrayList<>();
    for (ArtistChoice choice : choices) {
      options.add(new ArtistOption(choice.artist().uri(), label(choice)));
    }
    state.setOptions(options);
    publish(state);
  }

  @Override
  public void prepareFailView(String errorMessage) {
    ViewArtistProfileState state = new ViewArtistProfileState();
    state.setErrorMessage(errorMessage);
    publish(state);
  }

  private void publish(ViewArtistProfileState state) {
    viewModel.setState(state);
    viewModel.firePropertyChanged();
  }

  private static String label(ArtistChoice choice) {
    Artist artist = choice.artist();
    String listeners =
        artist.monthlyListeners() == null
            ? "listeners unknown"
            : String.format(Locale.ENGLISH, "%,d monthly listeners", artist.monthlyListeners());
    String charts =
        choice.chartedOn().isEmpty()
            ? "no chart data"
            : "charted on " + String.join(", ", choice.chartedOn());
    return artist.name() + " · " + listeners + " · " + charts;
  }

  private String buildText(ViewArtistProfileOutputData data) {
    StringBuilder text = new StringBuilder(data.artistName()).append("\n");
    String listeners =
        data.monthlyListeners() == null
            ? "N/A"
            : String.format(Locale.ENGLISH, "%,d", data.monthlyListeners());
    text.append("Monthly listeners: ").append(listeners);
    if (data.monthlyListenersRank() != null) {
      text.append(" (rank #")
          .append(String.format(Locale.ENGLISH, "%,d", data.monthlyListenersRank()))
          .append(")");
    }
    text.append("\n\n");

    List<ChartStats> stats = data.chartStats();
    if (stats.isEmpty()) {
      text.append(data.artistName()).append(" did not chart in this period.");
      return text.toString();
    }

    text.append("Charted in: ");
    for (int i = 0; i < stats.size(); i++) {
      text.append(i == 0 ? "" : ", ").append(stats.get(i).chartName());
    }
    text.append("\n");
    for (ChartStats chart : stats) {
      text.append("\n").append(chart.chartName()).append("\n");
      text.append("  Best rank (chart window): #")
          .append(chart.bestRank())
          .append(" on ")
          .append(chart.bestRankDate())
          .append("\n");
      text.append("  Days charted (chart window): ").append(chart.daysCharted()).append("\n");
      text.append("  Average rank: ")
          .append(String.format(Locale.ENGLISH, "%.1f", chart.averageRank()))
          .append("\n");
      text.append("  Peak rank since first chart entry: #").append(chart.peakRank()).append("\n");
      String total = String.format(Locale.ENGLISH, "%,d", chart.totalDaysOnChart());
      if (chart.sinceChartBegan()) {
        total += " (every day since the artist chart began)";
      }
      text.append("  Total days on chart: ").append(total);
      text.append("\n");
    }
    return text.toString();
  }
}
