package interface_adapter.favourites;

import entity.ChartEntry;
import entity.Country;
import entity.Song;
import java.util.List;
import use_case.favourites.FavouriteRow;
import use_case.favourites.FavouritesOutputBoundary;
import use_case.favourites.FavouritesOutputData;

/** Turns favourites results into the lines the Favourites screen shows. */
public final class FavouritesPresenter implements FavouritesOutputBoundary {
  private static final String SEPARATOR = "  ·  ";
  private static final String TITLE_SEPARATOR = " – ";
  private static final String ARTIST_JOINER = ", ";

  private final FavouritesViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel the view model to update
   */
  public FavouritesPresenter(FavouritesViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(FavouritesOutputData outputData) {
    final String marketName = Country.fromCode(outputData.market()).displayName();
    final List<FavouriteRow> rows = outputData.favourites();
    final List<Song> choices = outputData.choices();
    update(
        new FavouritesState(
            outputData.message(),
            rows.stream().map(row -> rowLabel(row, marketName)).toList(),
            rows.stream().map(row -> row.song().uri()).toList(),
            choices.stream().map(FavouritesPresenter::choiceLabel).toList(),
            choices.stream().map(Song::uri).toList(),
            outputData.market(),
            true));
  }

  @Override
  public void prepareFailView(String error) {
    final FavouritesState old = viewModel.getState();
    update(
        new FavouritesState(
            error,
            old.favouriteLabels(),
            old.favouriteUris(),
            old.choiceLabels(),
            old.choiceUris(),
            old.market(),
            old.editable()));
  }

  @Override
  public void prepareSearchFailView(String error) {
    final FavouritesState old = viewModel.getState();
    update(
        new FavouritesState(
            error,
            old.favouriteLabels(),
            old.favouriteUris(),
            List.of(),
            List.of(),
            old.market(),
            old.editable()));
  }

  @Override
  public void prepareUnreadableView(String error) {
    update(
        new FavouritesState(
            error,
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            viewModel.getState().market(),
            false));
  }

  private void update(FavouritesState state) {
    viewModel.setState(state);
    viewModel.firePropertyChanged();
  }

  private static String songLabel(Song song) {
    return song.title() + TITLE_SEPARATOR + String.join(ARTIST_JOINER, song.artists());
  }

  private static String choiceLabel(Song song) {
    if (song.releaseDate() == null) {
      return songLabel(song);
    }
    return songLabel(song) + " (" + song.releaseDate().getYear() + ")";
  }

  private static String rowLabel(FavouriteRow row, String marketName) {
    if (row.latest().isEmpty() || row.bestRank().isEmpty()) {
      return songLabel(row.song()) + SEPARATOR + "not charted in " + marketName;
    }
    final ChartEntry latest = row.latest().get();
    return songLabel(row.song())
        + SEPARATOR
        + "latest #"
        + latest.rank()
        + " on "
        + latest.date()
        + SEPARATOR
        + "best #"
        + row.bestRank().getAsInt();
  }
}
