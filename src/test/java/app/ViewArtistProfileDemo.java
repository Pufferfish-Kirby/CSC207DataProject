package app;

import data_access.CsvArtistDataAccessObject;
import interface_adapter.view_artist_profile.ViewArtistProfileController;
import interface_adapter.view_artist_profile.ViewArtistProfilePresenter;
import interface_adapter.view_artist_profile.ViewArtistProfileViewModel;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import use_case.view_artist_profile.ViewArtistProfileInteractor;
import view.ViewArtistProfileView;

/** Standalone demo that wires the View Artist Profile use case and opens a window. */
public final class ViewArtistProfileDemo {
    private static final int WIDTH = 600;
    private static final int HEIGHT = 550;

    private ViewArtistProfileDemo() {}

    /**
     * Launches the demo window.
     *
     * @param args unused
     * @throws IOException if the data files cannot be read
     */
    public static void main(String[] args) throws IOException {
        CsvArtistDataAccessObject dataAccess =
                new CsvArtistDataAccessObject(
                        Path.of("data/artists.csv"), Path.of("data/charts_artists_daily.csv"));
        ViewArtistProfileViewModel viewModel = new ViewArtistProfileViewModel();
        ViewArtistProfilePresenter presenter = new ViewArtistProfilePresenter(viewModel);
        ViewArtistProfileInteractor interactor = new ViewArtistProfileInteractor(dataAccess, presenter);
        ViewArtistProfileController controller = new ViewArtistProfileController(interactor);

        SwingUtilities.invokeLater(
                () -> {
                    JFrame frame = new JFrame("Artist Profile");
                    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                    frame.add(new ViewArtistProfileView(viewModel, controller));
                    frame.setSize(WIDTH, HEIGHT);
                    frame.setVisible(true);
                });
    }
}
