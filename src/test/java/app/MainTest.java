package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.ChartEntry;
import entity.ChartHistory;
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
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.jfree.chart.ChartPanel;
import org.junit.jupiter.api.Test;
import use_case.compare_songs.CompareSongsDataAccessInterface;
import view.CompareSongsView;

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
          final ChartPanel chart = components(view, ChartPanel.class).findFirst().orElseThrow();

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
              components(view, JLabel.class)
                  .map(JLabel::getText)
                  .anyMatch("Overall winner: Shared — Artist A (a better peak rank)."::equals));

          firstTitle.setText("Missing");
          compare.doClick(0);
          assertFalse(chart.getParent().isVisible());
          assertTrue(
              components(view, JLabel.class)
                  .map(JLabel::getText)
                  .anyMatch("Song not found: Missing"::equals));
        });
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

  private static final class TestData implements CompareSongsDataAccessInterface {
    @Override
    public List<Song> findSongsByTitle(String title) {
      if ("Shared".equalsIgnoreCase(title)) {
        return List.of(FIRST, ALTERNATE);
      }
      return "Second".equalsIgnoreCase(title) ? List.of(SECOND) : List.of();
    }

    @Override
    public Optional<ChartHistory> findChartHistory(String songUri, String country) {
      final LocalDate date = LocalDate.of(2026, 11, 8);
      final int rank = FIRST.uri().equals(songUri) ? 1 : 2;
      return Optional.of(
          new ChartHistory(
              List.of(new ChartEntry(date, country, rank, 100, rank, date, 1, 1, "NEW_ENTRY"))));
    }
  }
}
