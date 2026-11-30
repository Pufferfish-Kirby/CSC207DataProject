package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Country;
import entity.Song;
import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import use_case.song_history.SongHistoryDataAccessInterface;
import view.SongHistoryView;

class SongHistoryViewTest {
  private static final Song SONG = new Song("song", "Song", "Artist A", null);
  private static final Song SHARED_A = new Song("shared-a", "Shared", "Artist A", null);
  private static final Song SHARED_B = new Song("shared-b", "Shared", "Artist B", null);
  private static final int CANADA_RANK = 5;
  private static final int US_RANK = 40;
  private static final String START_MESSAGE = "Enter a song title to see its chart history.";

  @Test
  void changingCountryRefreshesTheShownHistory() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final SongHistoryView view = Main.createSongHistoryView(new TwoCountries());
          final JTextField title = components(view, JTextField.class).findFirst().orElseThrow();
          final JComboBox<?> country = countryBox(view);
          final JButton lookUp =
              components(view, JButton.class)
                  .filter(button -> "Look up".equals(button.getText()))
                  .findFirst()
                  .orElseThrow();
          final JTextArea facts = components(view, JTextArea.class).findFirst().orElseThrow();

          title.setText("Song");
          lookUp.doClick(0);
          assertTrue(facts.getText().contains("Latest rank: #" + CANADA_RANK + " on"));

          country.setSelectedItem(Country.US.displayName());
          assertTrue(facts.getText().contains("Latest rank: #" + US_RANK + " on"));
          assertFalse(facts.getText().contains("#" + CANADA_RANK + " on"));
        });
  }

  @Test
  void changingCountryWithNoTitleDoesNotLookUp() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final SongHistoryView view = Main.createSongHistoryView(new TwoCountries());

          countryBox(view).setSelectedItem(Country.US.displayName());

          assertEquals(
              1,
              components(view, JLabel.class)
                  .filter(label -> START_MESSAGE.equals(label.getText()))
                  .count());
        });
  }

  @Test
  void changingCountryKeepsTheSongPickedFromASharedTitle() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final SongHistoryView view = Main.createSongHistoryView(new TwoCountries());
          final JTextField title = components(view, JTextField.class).findFirst().orElseThrow();
          final JButton lookUp =
              components(view, JButton.class)
                  .filter(button -> "Look up".equals(button.getText()))
                  .findFirst()
                  .orElseThrow();
          final JComboBox<?> matches =
              components(view, JComboBox.class)
                  .filter(
                      box ->
                          "Song title matches"
                              .equals(box.getAccessibleContext().getAccessibleName()))
                  .findFirst()
                  .orElseThrow();
          final JTextArea facts = components(view, JTextArea.class).findFirst().orElseThrow();

          title.setText("Shared");
          lookUp.doClick(0);
          matches.setSelectedIndex(1);
          lookUp.doClick(0);
          assertTrue(facts.getText().startsWith("Shared — Artist B"));

          countryBox(view).setSelectedItem(Country.US.displayName());
          assertFalse(matches.isVisible());
          assertTrue(facts.getParent().isVisible());
          assertTrue(facts.getText().startsWith("Shared — Artist B"));
          assertTrue(facts.getText().contains("Latest rank: #" + US_RANK + " on"));
        });
  }

  private static JComboBox<?> countryBox(Container view) {
    return components(view, JComboBox.class)
        .filter(box -> Country.CANADA.displayName().equals(box.getSelectedItem()))
        .findFirst()
        .orElseThrow();
  }

  private static <T extends Component> Stream<T> components(Container container, Class<T> type) {
    return Arrays.stream(container.getComponents())
        .flatMap(
            component ->
                component instanceof Container child
                    ? Stream.concat(Stream.of(component), components(child, Component.class))
                    : Stream.of(component))
        .filter(type::isInstance)
        .map(type::cast);
  }

  /** Has the same song at a different rank in Canada and in the US. */
  private static final class TwoCountries implements SongHistoryDataAccessInterface {
    @Override
    public List<Song> findSongsByTitle(String title) {
      if (SHARED_A.title().equalsIgnoreCase(title.strip())) {
        return List.of(SHARED_A, SHARED_B);
      }
      return SONG.title().equalsIgnoreCase(title.strip()) ? List.of(SONG) : List.of();
    }

    @Override
    public List<Song> searchSongsByTitle(String query) {
      return findSongsByTitle(query);
    }

    @Override
    public Optional<ChartHistory> findChartHistory(String songUri, String country) {
      final int rank = Country.US.code().equals(country) ? US_RANK : CANADA_RANK;
      final LocalDate date = LocalDate.of(2026, 11, 8);
      return Optional.of(
          new ChartHistory(
              List.of(new ChartEntry(date, country, rank, 100, rank, date, 1, 1, "NO_CHANGE"))));
    }
  }
}
