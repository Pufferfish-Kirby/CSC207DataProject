package app;

import data_access.CsvChartDataAccessObject;
import interface_adapter.compare_songs.CompareSongsController;
import interface_adapter.compare_songs.CompareSongsPresenter;
import interface_adapter.compare_songs.CompareSongsViewModel;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import use_case.compare_songs.CompareSongsDataAccessInterface;
import use_case.compare_songs.CompareSongsInteractor;
import view.CompareSongsView;

/** Entry point and Clean Architecture main component for the Spotify Charts Explorer. */
public class Main {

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
      final CsvChartDataAccessObject dataAccess = new CsvChartDataAccessObject(Path.of("data"));
      SwingUtilities.invokeLater(() -> showWindow(dataAccess));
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

  private static void showWindow(CompareSongsDataAccessInterface dataAccess) {
    final JFrame frame = new JFrame("Spotify Charts Explorer — Compare two songs");
    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    frame.setContentPane(createCompareSongsView(dataAccess));
    frame.pack();
    frame.setMinimumSize(frame.getSize());
    frame.setLocationByPlatform(true);
    frame.setVisible(true);
  }
}
