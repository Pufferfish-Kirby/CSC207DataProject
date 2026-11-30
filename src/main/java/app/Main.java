package app;

import data_access.ClaudeSongInsightGenerator;
import data_access.CsvArtistDataAccessObject;
import data_access.CsvChartDataAccessObject;
import data_access.EnvFileSettings;
import data_access.FileComparisonBookmarkStore;
import data_access.ItunesGenreDataAccessObject;
import data_access.JsonFavouritesStore;
import data_access.SongInsightProxy;
import entity.Country;
import interface_adapter.compare_songs.CompareSongsController;
import interface_adapter.compare_songs.CompareSongsPresenter;
import interface_adapter.compare_songs.CompareSongsViewModel;
import interface_adapter.explain_song.ExplainSongController;
import interface_adapter.explain_song.ExplainSongPresenter;
import interface_adapter.explain_song.ExplainSongViewModel;
import interface_adapter.favourites.FavouritesController;
import interface_adapter.favourites.FavouritesPresenter;
import interface_adapter.favourites.FavouritesViewModel;
import interface_adapter.song_history.SongHistoryController;
import interface_adapter.song_history.SongHistoryPresenter;
import interface_adapter.song_history.SongHistoryViewModel;
import interface_adapter.view_artist_profile.ViewArtistProfileController;
import interface_adapter.view_artist_profile.ViewArtistProfilePresenter;
import interface_adapter.view_artist_profile.ViewArtistProfileViewModel;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import use_case.compare_songs.CompareSongsDataAccessInterface;
import use_case.compare_songs.CompareSongsInteractor;
import use_case.compare_songs.ComparisonBookmarkDataAccessInterface;
import use_case.compare_songs.ComparisonBookmarkInteractor;
import use_case.explain_song.ExplainSongDataAccessInterface;
import use_case.explain_song.ExplainSongInteractor;
import use_case.favourites.FavouritesChartDataAccessInterface;
import use_case.favourites.FavouritesDataAccessInterface;
import use_case.favourites.FavouritesInteractor;
import use_case.song_history.SongHistoryDataAccessInterface;
import use_case.song_history.SongHistoryInteractor;
import use_case.view_artist_profile.ViewArtistProfileDataAccessInterface;
import use_case.view_artist_profile.ViewArtistProfileInteractor;
import view.CompareSongsView;
import view.ExplainSongView;
import view.FavouritesView;
import view.SongHistoryView;
import view.ViewArtistProfileView;

/**
 * Entry point and Clean Architecture main component for the Spotify Charts Explorer. It constructs
 * every view, controller, interactor, presenter and data access object and wires them together.
 */
public class Main {
  private static final String DATA_DIRECTORY = "data";

  /** The project folder, where {@code data/} and the git-ignored {@code .env} file live. */
  private static final String PROJECT_DIRECTORY = ".";

  private static final String WINDOW_TITLE = "Spotify Charts Explorer";

  /**
   * Starts the application.
   *
   * @param args command line arguments (unused)
   */
  public static void main(String[] args) {
    if (GraphicsEnvironment.isHeadless()) {
      System.out.println("CSC207 Data Project");
      return;
    }

    try {
      final Path dataDirectory = Path.of(DATA_DIRECTORY);
      final CsvChartDataAccessObject dataAccess = new CsvChartDataAccessObject(dataDirectory);
      final CsvArtistDataAccessObject artists =
          new CsvArtistDataAccessObject(
              dataDirectory.resolve("artists.csv"),
              dataDirectory.resolve("charts_artists_daily.csv"));
      SwingUtilities.invokeLater(() -> showWindow(createTabs(dataAccess, artists)));
    } catch (IOException error) {
      System.err.println("Could not load Spotify chart data: " + error.getMessage());
      SwingUtilities.invokeLater(
          () ->
              JOptionPane.showMessageDialog(
                  null,
                  "Could not load the charts. Run from the project folder containing data/.",
                  "Chart data unavailable",
                  JOptionPane.ERROR_MESSAGE));
    }
  }

  static CompareSongsView createCompareSongsView(CompareSongsDataAccessInterface dataAccess) {
    Path bookmark =
        Path.of(
            System.getProperty("user.home"), ".spotify-charts-explorer", "comparison.properties");
    return createCompareSongsView(dataAccess, new FileComparisonBookmarkStore(bookmark));
  }

  static CompareSongsView createCompareSongsView(
      CompareSongsDataAccessInterface dataAccess, ComparisonBookmarkDataAccessInterface store) {
    final CompareSongsViewModel viewModel = new CompareSongsViewModel();
    final CompareSongsPresenter presenter = new CompareSongsPresenter(viewModel);
    final CompareSongsInteractor interactor = new CompareSongsInteractor(dataAccess, presenter);
    final ComparisonBookmarkInteractor bookmarks =
        new ComparisonBookmarkInteractor(store, interactor, presenter);
    final CompareSongsController controller = new CompareSongsController(interactor, bookmarks);
    return new CompareSongsView(controller, viewModel);
  }

  static FavouritesView createFavouritesView(CsvChartDataAccessObject dataAccess) {
    final Path favourites =
        Path.of(System.getProperty("user.home"), ".spotify-charts-explorer", "favourites.json");
    return createFavouritesView(dataAccess, new JsonFavouritesStore(favourites));
  }

  static FavouritesView createFavouritesView(
      FavouritesChartDataAccessInterface charts, FavouritesDataAccessInterface store) {
    final FavouritesViewModel viewModel = new FavouritesViewModel();
    final FavouritesPresenter presenter = new FavouritesPresenter(viewModel);
    final FavouritesInteractor interactor = new FavouritesInteractor(store, charts, presenter);
    final FavouritesController controller = new FavouritesController(interactor);
    final FavouritesView view = new FavouritesView(controller, viewModel);
    controller.show(Country.CANADA.code());
    return view;
  }

  static ExplainSongView createExplainSongView(ExplainSongDataAccessInterface dataAccess) {
    final ExplainSongViewModel viewModel = new ExplainSongViewModel();
    final ExplainSongPresenter presenter = new ExplainSongPresenter(viewModel);
    final String apiKey =
        new EnvFileSettings(Path.of(PROJECT_DIRECTORY))
            .get(ClaudeSongInsightGenerator.API_KEY_VARIABLE);
    final ExplainSongInteractor interactor =
        new ExplainSongInteractor(
            dataAccess,
            new ItunesGenreDataAccessObject(),
            new SongInsightProxy(new ClaudeSongInsightGenerator(apiKey), apiKey),
            presenter);
    final ExplainSongController controller = new ExplainSongController(interactor);
    return new ExplainSongView(viewModel, controller);
  }

  static SongHistoryView createSongHistoryView(SongHistoryDataAccessInterface dataAccess) {
    final SongHistoryViewModel viewModel = new SongHistoryViewModel();
    final SongHistoryPresenter presenter = new SongHistoryPresenter(viewModel);
    final SongHistoryInteractor interactor = new SongHistoryInteractor(dataAccess, presenter);
    final SongHistoryController controller = new SongHistoryController(interactor);
    return new SongHistoryView(controller, viewModel);
  }

  static ViewArtistProfileView createViewArtistProfileView(
      ViewArtistProfileDataAccessInterface dataAccess) {
    final ViewArtistProfileViewModel viewModel = new ViewArtistProfileViewModel();
    final ViewArtistProfilePresenter presenter = new ViewArtistProfilePresenter(viewModel);
    final ViewArtistProfileInteractor interactor =
        new ViewArtistProfileInteractor(dataAccess, presenter);
    final ViewArtistProfileController controller = new ViewArtistProfileController(interactor);
    return new ViewArtistProfileView(viewModel, controller);
  }

  static JTabbedPane createTabs(
      CsvChartDataAccessObject dataAccess, ViewArtistProfileDataAccessInterface artists) {
    final JTabbedPane tabs = new JTabbedPane();
    tabs.addTab("Song history", createSongHistoryView(dataAccess));
    tabs.addTab("Compare two songs", createCompareSongsView(dataAccess));
    tabs.addTab("View artist profile", createViewArtistProfileView(artists));
    tabs.addTab("Explain a song", createExplainSongView(dataAccess));
    tabs.addTab("Favourites", createFavouritesView(dataAccess));
    return tabs;
  }

  private static void showWindow(JTabbedPane tabs) {
    final JFrame frame = new JFrame(WINDOW_TITLE);
    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    frame.setContentPane(tabs);
    frame.pack();
    frame.setMinimumSize(frame.getSize());
    frame.setLocationByPlatform(true);
    frame.setVisible(true);
  }
}
