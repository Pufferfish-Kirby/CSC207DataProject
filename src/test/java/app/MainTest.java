package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Artist;
import entity.ArtistPerformance;
import entity.ChartEntry;
import entity.ChartHistory;
import entity.Country;
import entity.Song;
import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import javax.swing.*;
import org.jfree.chart.ChartPanel;
import org.junit.jupiter.api.Test;
import use_case.compare_songs.CompareSongsDataAccessInterface;
import use_case.view_artist_profile.ViewArtistProfileDataAccessInterface;
import view.CompareSongsView;
import view.ViewArtistProfileView;

class MainTest {
  private static final Song FIRST = new Song("first", "Shared", "Artist A", null);
  private static final Song ALTERNATE = new Song("alternate", "Shared", "Artist B", null);
  private static final Song SECOND = new Song("second", "Second", "Artist C", null);

  @Test
  void wiredViewResolvesSelectionAndRendersTableAndChart() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final CompareSongsView view = Main.createCompareSongsView(new TestData());
          final List<JTextField> titles = components(view, JTextField.class).toList();
          final JTextField firstTitle = titles.getFirst();
          final JButton compare =
              components(view, JButton.class)
                  .filter(button -> "Compare".equals(button.getText()))
                  .findFirst()
                  .orElseThrow();
          final JComboBox<?> matches =
              components(view, JComboBox.class)
                  .filter(
                      box ->
                          "First song title matches"
                              .equals(box.getAccessibleContext().getAccessibleName()))
                  .findFirst()
                  .orElseThrow();
          final JComboBox<?> market =
              components(view, JComboBox.class)
                  .filter(
                      box -> "Chart market".equals(box.getAccessibleContext().getAccessibleName()))
                  .findFirst()
                  .orElseThrow();
          final ChartPanel chart = components(view, ChartPanel.class).findFirst().orElseThrow();
          final List<JLabel> labels = components(view, JLabel.class).toList();

          firstTitle.setText("Shared");
          titles.getLast().setText("Second");
          compare.doClick(0);
          assertTrue(matches.isVisible());
          assertEquals(2, matches.getItemCount());
          assertEquals(-1, matches.getSelectedIndex());

          firstTitle.setText(" shared ");
          assertFalse(matches.isVisible());
          compare.doClick(0);
          assertTrue(matches.isVisible());
          matches.setSelectedIndex(0);
          compare.doClick(0);

          final JTable table = components(view, JTable.class).findFirst().orElseThrow();
          assertTrue(chart.getParent().isVisible());
          assertEquals(4, table.getRowCount());
          assertEquals("#1 (better)", table.getValueAt(0, 1));
          assertEquals(
              1,
              chart
                  .getChart()
                  .getCategoryPlot()
                  .getDataset()
                  .getValue("Song 1", "Best rank")
                  .intValue());
          assertTrue(
              labels.stream()
                  .map(JLabel::getText)
                  .anyMatch("Overall winner: Shared — Artist A (a better peak rank)."::equals));

          market.setSelectedIndex(0);
          matches.setSelectedIndex(0);
          assertTrue(chart.getParent().isVisible());

          market.setSelectedIndex(3);
          assertFalse(chart.getParent().isVisible());
          assertFalse(
              labels.stream()
                  .map(JLabel::getText)
                  .anyMatch(text -> text.startsWith("Overall winner")));
          assertEquals(0, matches.getSelectedIndex());
          compare.doClick(0);
          assertTrue(chart.getParent().isVisible());
          assertEquals("#3 (better)", table.getValueAt(0, 1));

          matches.setSelectedIndex(1);
          assertFalse(chart.getParent().isVisible());
          compare.doClick(0);
          assertTrue(chart.getParent().isVisible());
          assertEquals("Song 1 · Shared — Artist B", table.getColumnName(1));

          firstTitle.setText("Missing");
          assertFalse(chart.getParent().isVisible());
          compare.doClick(0);
          assertFalse(chart.getParent().isVisible());
          assertTrue(
              components(view, JLabel.class)
                  .map(JLabel::getText)
                  .anyMatch("Song not found: Missing"::equals));
        });
  }

  static <T extends Component> Stream<T> components(Container container, Class<T> type) {
    return Arrays.stream(container.getComponents())
        .flatMap(
            component ->
                component instanceof Container child
                    ? Stream.concat(Stream.of(component), components(child, Component.class))
                    : Stream.of(component))
        .filter(type::isInstance)
        .map(type::cast);
  }

  private static final class TestData implements CompareSongsDataAccessInterface {
    @Override
    public List<Song> findSongsByTitle(String title) {
      if ("Shared".equalsIgnoreCase(title)) {
        return List.of(FIRST, ALTERNATE);
      }
      return "Second".equalsIgnoreCase(title) ? List.of(SECOND) : List.of();
    }

    @Override
    public List<Song> searchSongsByTitle(String query) {
      return findSongsByTitle(query);
    }

    @Override
    public Optional<ChartHistory> findChartHistory(String songUri, String country) {
      final LocalDate date = LocalDate.of(2026, 11, 8);
      final int baseRank = FIRST.uri().equals(songUri) ? 1 : 2;
      final int rank = "gb".equals(country) ? baseRank + 2 : baseRank;
      return Optional.of(
          new ChartHistory(
              List.of(new ChartEntry(date, country, rank, 100, rank, date, 1, 1, "NEW_ENTRY"))));
    }
  }

  @Test
  void artistProfileViewShowsDropdownProfileAndMessagesInOnePlace() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final ViewArtistProfileView view = Main.createViewArtistProfileView(new ArtistData());
          final JTextField name = components(view, JTextField.class).findFirst().orElseThrow();
          final JButton search = components(view, JButton.class).findFirst().orElseThrow();

          name.setText("Drake");
          search.doClick(0);
          final JComboBox<?> choices = components(view, JComboBox.class).findFirst().orElseThrow();
          assertEquals(3, choices.getItemCount());
          assertTrue(
              components(view, JLabel.class)
                  .map(JLabel::getText)
                  .anyMatch("Several artists match. Choose the one you mean:"::equals));

          choices.setSelectedIndex(1);
          final JTextArea profile = components(view, JTextArea.class).findFirst().orElseThrow();
          assertTrue(profile.getText().contains("Monthly listeners: 93,827,617"));
          assertTrue(components(view, JComboBox.class).findAny().isEmpty());

          name.setText("Zzz");
          search.doClick(0);
          assertTrue(
              components(view, JLabel.class)
                  .map(JLabel::getText)
                  .anyMatch("Artist not found: Zzz"::equals));

          name.setText("");
          search.doClick(0);
          assertTrue(
              components(view, JLabel.class)
                  .map(JLabel::getText)
                  .anyMatch("Please enter an artist name."::equals));
        });
  }

  private static final class ArtistData implements ViewArtistProfileDataAccessInterface {
    private final List<Artist> artists =
        List.of(
            new Artist("spotify:artist:real", "Drake", 93_827_617L, 1),
            new Artist("spotify:artist:other", "Drake", null, null));

    @Override
    public List<Artist> findArtistsByName(String name) {
      final List<Artist> found = new ArrayList<>();
      for (Artist artist : artists) {
        if (artist.name().toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT))) {
          found.add(artist);
        }
      }
      return found;
    }

    @Override
    public Optional<Artist> findArtistByUri(String uri) {
      return artists.stream().filter(artist -> artist.uri().equals(uri)).findFirst();
    }

    @Override
    public List<ArtistPerformance> getPerformances(String artistUri, Country country) {
      return List.of();
    }

    @Override
    public int longestDaysOnChart() {
      return 0;
    }
  }
}
