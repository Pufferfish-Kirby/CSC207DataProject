package app;

import dataaccess.ClaudeSongInsightGenerator;
import dataaccess.CsvChartDataAccessObject;
import dataaccess.ItunesGenreDataAccessObject;
import dataaccess.SongInsightProxy;
import interfaceadapter.explainsong.ExplainSongController;
import interfaceadapter.explainsong.ExplainSongPresenter;
import interfaceadapter.explainsong.ExplainSongViewModel;
import java.awt.Dimension;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import usecase.explainsong.ExplainSongInteractor;
import view.ExplainSongView;

/**
 * Entry point and Clean Architecture "main component". It constructs every view, controller,
 * interactor, presenter and data access object and wires them together.
 */
public class Main {

  private static final String DATA_DIRECTORY = "data";
  private static final String WINDOW_TITLE = "Spotify Charts Explorer";
  private static final int MIN_WIDTH = 640;
  private static final int MIN_HEIGHT = 600;

  /**
   * Starts the application.
   *
   * @param args command line arguments (unused)
   */
  public static void main(String[] args) {
    CsvChartDataAccessObject chartData;
    try {
      chartData = new CsvChartDataAccessObject(Path.of(DATA_DIRECTORY));
    } catch (IOException e) {
      JOptionPane.showMessageDialog(
          null,
          "Could not load the chart data from the \"" + DATA_DIRECTORY + "\" folder.",
          WINDOW_TITLE,
          JOptionPane.ERROR_MESSAGE);
      System.exit(1);
      return;
    }

    ExplainSongViewModel viewModel = new ExplainSongViewModel();
    ExplainSongPresenter presenter = new ExplainSongPresenter(viewModel);
    ExplainSongInteractor interactor =
        new ExplainSongInteractor(
            chartData,
            new ItunesGenreDataAccessObject(),
            new SongInsightProxy(
                new ClaudeSongInsightGenerator(),
                System.getenv(ClaudeSongInsightGenerator.API_KEY_VARIABLE)),
            presenter);
    ExplainSongController controller = new ExplainSongController(interactor);

    SwingUtilities.invokeLater(
        () -> {
          JFrame frame = new JFrame(WINDOW_TITLE);
          frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
          frame.setContentPane(new ExplainSongView(viewModel, controller));
          frame.pack();
          frame.setMinimumSize(new Dimension(MIN_WIDTH, MIN_HEIGHT));
          frame.setLocationRelativeTo(null);
          frame.setVisible(true);
        });
  }
}
