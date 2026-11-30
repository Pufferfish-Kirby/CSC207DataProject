package use_case.favourites;

import entity.ChartHistory;
import entity.FavouriteSongs;
import entity.Song;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Shows, searches, adds and removes the fan's favourite songs. Every action reads the saved list
 * fresh and every change is saved straight away, so two open windows never undo each other's
 * changes. The favourites on screen change only after a save succeeds. If the saved file cannot be
 * read, no change is allowed, so the damaged file is never overwritten.
 */
public final class FavouritesInteractor implements FavouritesInputBoundary {
  private static final int MAX_CHOICES = 50;
  private static final String PERIOD = ".";

  private final FavouritesDataAccessInterface store;
  private final FavouritesChartDataAccessInterface charts;
  private final FavouritesOutputBoundary presenter;
  private List<Song> choices = List.of();

  /**
   * Connects the saved favourites, the chart data and the presenter.
   *
   * @param store where favourites are saved
   * @param charts the song search and chart histories
   * @param presenter receives the results
   */
  public FavouritesInteractor(
      FavouritesDataAccessInterface store,
      FavouritesChartDataAccessInterface charts,
      FavouritesOutputBoundary presenter) {
    this.store = store;
    this.charts = charts;
    this.presenter = presenter;
  }

  @Override
  public void show(FavouritesInputData inputData) {
    final FavouriteSongs saved = loadOrReport();
    if (saved == null) {
      return;
    }
    final String message =
        saved.songs().isEmpty() ? "No favourites yet. Find a song to add one." : "";
    presentSuccess(saved, inputData.market(), message);
  }

  @Override
  public void search(FavouritesInputData inputData) {
    final String query = inputData.query().trim();
    if (query.isEmpty()) {
      choices = List.of();
      presenter.prepareSearchFailView("Enter a song title or keywords.");
      return;
    }
    final FavouriteSongs saved = loadOrReport();
    if (saved == null) {
      return;
    }
    final List<Song> results = charts.searchSongsByTitle(query);
    if (results.isEmpty()) {
      choices = List.of();
      presenter.prepareSearchFailView("No songs match: " + query);
      return;
    }
    choices = List.copyOf(results.subList(0, Math.min(MAX_CHOICES, results.size())));
    presentSuccess(saved, inputData.market(), "Pick a song and click Add favourite.");
  }

  @Override
  public void add(FavouritesInputData inputData) {
    final FavouriteSongs saved = loadOrReport();
    if (saved == null) {
      return;
    }
    final Optional<Song> chosen =
        choices.stream().filter(song -> song.uri().equals(inputData.songUri())).findFirst();
    if (chosen.isEmpty()) {
      presenter.prepareFailView("Find the song first.");
      return;
    }
    final Song song = chosen.get();
    if (!saved.add(song)) {
      presenter.prepareFailView(song.title() + " is already in your favourites.");
      return;
    }
    saveAndShow(saved, inputData.market(), sentence("Added " + song.title()));
  }

  @Override
  public void remove(FavouritesInputData inputData) {
    final FavouriteSongs saved = loadOrReport();
    if (saved == null) {
      return;
    }
    final Optional<Song> existing =
        saved.songs().stream().filter(song -> song.uri().equals(inputData.songUri())).findFirst();
    if (existing.isEmpty()) {
      presenter.prepareFailView("That song is not in your favourites.");
      return;
    }
    saved.remove(inputData.songUri());
    saveAndShow(saved, inputData.market(), sentence("Removed " + existing.get().title()));
  }

  /**
   * Reads the saved list fresh for every action, so a change made in another window is kept and a
   * file that has become unreadable is never overwritten.
   *
   * @return the saved favourites, or null after telling the presenter the file can't be read
   */
  private FavouriteSongs loadOrReport() {
    try {
      return store.load();
    } catch (IOException error) {
      presenter.prepareUnreadableView(
          "Couldn't read your favourites file ("
              + store.location()
              + "). Fix or delete it to start over.");
      return null;
    }
  }

  /** Ends the text with one full stop, even when a title or reason already ends with one. */
  private static String sentence(String text) {
    return text.endsWith(PERIOD) ? text : text + PERIOD;
  }

  private void saveAndShow(FavouriteSongs changed, String market, String message) {
    try {
      store.save(changed);
    } catch (IOException error) {
      presenter.prepareFailView(sentence("Couldn't save favourites: " + error.getMessage()));
      return;
    }
    presentSuccess(changed, market, message);
  }

  private void presentSuccess(FavouriteSongs saved, String market, String message) {
    final List<FavouriteRow> rows = saved.songs().stream().map(song -> row(song, market)).toList();
    presenter.prepareSuccessView(new FavouritesOutputData(market, rows, choices, message));
  }

  private FavouriteRow row(Song song, String market) {
    final Optional<ChartHistory> history = charts.findChartHistory(song.uri(), market);
    if (history.isEmpty()) {
      return new FavouriteRow(song, Optional.empty(), OptionalInt.empty());
    }
    return new FavouriteRow(
        song, Optional.of(history.get().latest()), OptionalInt.of(history.get().bestRank()));
  }
}
