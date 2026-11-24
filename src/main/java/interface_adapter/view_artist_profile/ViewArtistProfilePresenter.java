package interface_adapter.view_artist_profile;

import entity.Artist;
import interface_adapter.view_artist_profile.ViewArtistProfileState.ArtistOption;
import java.util.List;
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
    viewModel.setState(state);
    viewModel.firePropertyChange();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    ViewArtistProfileState state = new ViewArtistProfileState();
    state.setErrorMessage(errorMessage);
    viewModel.setState(state);
    viewModel.firePropertyChange();
  }

  @Override
  public void prepareSelectionView(List<Artist> artists) {
    ViewArtistProfileState state = new ViewArtistProfileState();
    state.setChoices(
        artists.stream()
            .map(
                artist -> {
                  String listeners =
                      artist.monthlyListeners() == null
                          ? "listeners unknown"
                          : String.format("%,d monthly listeners", artist.monthlyListeners());
                  return new ArtistOption(
                      artist.uri(), artist.name() + " (" + listeners + ") · " + artist.uri());
                })
            .toList());
    state.setErrorMessage("Select an artist, then click View Profile.");
    viewModel.setState(state);
    viewModel.firePropertyChange();
  }

  private String buildText(ViewArtistProfileOutputData data) {
    StringBuilder text = new StringBuilder(data.artistName()).append("\n");
    String listeners =
        data.monthlyListeners() == null ? "N/A" : String.format("%,d", data.monthlyListeners());
    text.append("Monthly listeners: ").append(listeners);
    if (data.monthlyListenersRank() != null) {
      text.append(" (rank #").append(String.format("%,d", data.monthlyListenersRank())).append(")");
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
          .append(String.format("%.1f", chart.averageRank()))
          .append("\n");
      text.append("  Peak rank since first chart entry: #").append(chart.peakRank()).append("\n");
      text.append("  Total days on chart: ").append(String.format("%,d", chart.totalDaysOnChart()));
      text.append("\n");
    }
    return text.toString();
  }
}
