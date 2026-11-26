package app;

import data_access.ClaudeSongInsightGenerator;
import data_access.CsvArtistDataAccessObject;
import data_access.CsvChartDataAccessObject;
import data_access.ItunesGenreDataAccessObject;
import data_access.SongInsightProxy;
import interface_adapter.compare_songs.CompareSongsController;
import interface_adapter.compare_songs.CompareSongsPresenter;
import interface_adapter.compare_songs.CompareSongsViewModel;
import interface_adapter.explain_song.ExplainSongController;
import interface_adapter.explain_song.ExplainSongPresenter;
import interface_adapter.explain_song.ExplainSongViewModel;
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
import use_case.explain_song.ExplainSongDataAccessInterface;
import use_case.explain_song.ExplainSongInteractor;
import use_case.song_history.SongHistoryDataAccessInterface;
import use_case.song_history.SongHistoryInteractor;
import use_case.view_artist_profile.ViewArtistProfileDataAccessInterface;
import use_case.view_artist_profile.ViewArtistProfileInteractor;
import view.CompareSongsView;
import view.ExplainSongView;
import view.SongHistoryView;
import view.ViewArtistProfileView;

/**
 * Entry point and Clean Architecture main component for the Spotify Charts Explorer. It constructs
 * every view, controller, interactor, presenter and data access object and wires them together.
 */
public class Main {
  private static final String DATA_DIRECTORY = "data";
  private static final String WINDOW_TITLE = "Spotify Charts Explorer";
  private static final String ARTISTS_FILE = "artists.csv";
  private static final String ARTIST_CHARTS_FILE = "charts_artists_daily.csv";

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
      final CsvChartDataAccessObject dataAccess =
          new CsvChartDataAccessObject(Path.of(DATA_DIRECTORY));
      final CsvArtistDataAccessObject artistData =
          new CsvArtistDataAccessObject(
              Path.of(DATA_DIRECTORY, ARTISTS_FILE), Path.of(DATA_DIRECTORY, ARTIST_CHARTS_FILE));
      SwingUtilities.invokeLater(() -> showWindow(dataAccess, artistData));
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
    final CompareSongsViewModel viewModel = new CompareSongsViewModel();
    final CompareSongsPresenter presenter = new CompareSongsPresenter(viewModel);
    final CompareSongsInteractor interactor = new CompareSongsInteractor(dataAccess, presenter);
    final CompareSongsController controller = new CompareSongsController(interactor);
    return new CompareSongsView(controller, viewModel);
  }

  static ExplainSongView createExplainSongView(ExplainSongDataAccessInterface dataAccess) {
    final ExplainSongViewModel viewModel = new ExplainSongViewModel();
    final ExplainSongPresenter presenter = new ExplainSongPresenter(viewModel);
    final ExplainSongInteractor interactor =
        new ExplainSongInteractor(
            dataAccess,
            new ItunesGenreDataAccessObject(),
            new SongInsightProxy(
                new ClaudeSongInsightGenerator(),
                System.getenv(ClaudeSongInsightGenerator.API_KEY_VARIABLE)),
            presenter);
    final ExplainSongController controller = new ExplainSongController(interactor);
    return new ExplainSongView(viewModel, controller);
  }

  static ViewArtistProfileView createViewArtistProfileView(
      ViewArtistProfileDataAccessInterface dataAccess) {
    final ViewArtistProfileViewModel viewModel = new ViewArtistProfileViewModel();
    final ViewArtistProfilePresenter presenter = new ViewArtistProfilePresenter(viewModel);
    final ViewArtistProfileInteractor interactor =
        new ViewArtistProfileInteractor(dataAccess, presenter);
    return new ViewArtistProfileView(viewModel, new ViewArtistProfileController(interactor));
  }

  static SongHistoryView createSongHistoryView(SongHistoryDataAccessInterface dataAccess) {
    final SongHistoryViewModel viewModel = new SongHistoryViewModel();
    final SongHistoryPresenter presenter = new SongHistoryPresenter(viewModel);
    final SongHistoryInteractor interactor = new SongHistoryInteractor(dataAccess, presenter);
    final SongHistoryController controller = new SongHistoryController(interactor);
    return new SongHistoryView(controller, viewModel);
  }

  private static void showWindow(
      CsvChartDataAccessObject dataAccess, CsvArtistDataAccessObject artistData) {
    final JTabbedPane tabs = new JTabbedPane();
    tabs.addTab("Song history", createSongHistoryView(dataAccess));
    tabs.addTab("Compare two songs", createCompareSongsView(dataAccess));
    tabs.addTab("Explain a song", createExplainSongView(dataAccess));
    tabs.addTab("View artist profile", createViewArtistProfileView(artistData));

    final JFrame frame = new JFrame(WINDOW_TITLE);
    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    frame.setContentPane(tabs);
    frame.pack();
    frame.setMinimumSize(frame.getSize());
    frame.setLocationByPlatform(true);
    frame.setVisible(true);
  }
}
