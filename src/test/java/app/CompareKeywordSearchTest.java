package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.CsvChartDataAccessObject;
import entity.Song;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import view.CompareSongsView;

class CompareKeywordSearchTest {
  private static final String TYLER = "See You Again (feat. Kali Uchis)";
  @TempDir Path data;
  private CsvChartDataAccessObject access;

  @BeforeEach
  void loadSongs() throws Exception {
    Files.writeString(
        data.resolve("songs.csv"),
        """
        track_uri,track_name,artist_names,release_date,all_uris
        exact,See You Again,Another artist,,exact
        tyler,See You Again (feat. Kali Uchis),"Tyler, The Creator|Kali Uchis",2017-07-21,tyler|alias
        kanye,Flashing Lights,Kanye West,,kanye
        live,Flashing Lights (Live),Other artist,,live
        minute,A Minute,Other artist,,minute
        unrelated,See You Tomorrow,A singer,,unrelated
        """);
    Files.writeString(
        data.resolve("charts_songs_daily.csv"),
        """
        date,country,rank,uri,artist_names,track_name,release_date,streams,peak_rank,peak_date,days_on_chart,consecutive_days,entry_status
        2026-11-08,ca,11,alias,Tyler,See You Again (alternate title),,100,11,2026-11-08,1,1,NEW_ENTRY
        2026-11-08,ca,77,kanye,Kanye West,Flashing Lights,,100,77,2026-11-08,1,1,NEW_ENTRY
        """);
    access = new CsvChartDataAccessObject(data);
  }

  @Test
  void keywordsIncludeExactAndFeaturedRecordingsOnce() {
    assertEquals(
        List.of("exact", "tyler"),
        access.searchSongsByTitle("see you again").stream().map(Song::uri).toList());
    assertEquals(
        List.of(TYLER),
        access.searchSongsByTitle("  UCHIS  again  ").stream().map(Song::title).toList());
    assertEquals(
        List.of(TYLER), access.searchSongsByTitle("alternate").stream().map(Song::title).toList());
    assertEquals(
        List.of("A Minute"), access.searchSongsByTitle("a").stream().map(Song::title).toList());
    assertTrue(access.searchSongsByTitle("again missing").isEmpty());
    assertTrue(access.searchSongsByTitle("  ").isEmpty());
    assertEquals(
        List.of("exact"),
        access.findSongsByTitle("see you again").stream().map(Song::uri).toList());
  }

  @Test
  void partialWordsMatchOnlyWhenWholeWordsFindNothing() {
    assertEquals(
        List.of("Flashing Lights", "Flashing Lights (Live)"),
        access.searchSongsByTitle("flash").stream().map(Song::title).toList());
    assertEquals(
        Set.of("exact", "tyler"),
        access.searchSongsByTitle("see you ag").stream()
            .map(Song::uri)
            .collect(Collectors.toSet()));
    assertEquals(
        List.of("A Minute"), access.searchSongsByTitle("a").stream().map(Song::title).toList());
    assertTrue(access.searchSongsByTitle("ash").isEmpty());
    assertTrue(access.searchSongsByTitle("flash missing").isEmpty());
  }

  @Test
  void findInEitherFieldAndCompareSelectedRecording() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final CompareSongsView view = Main.createCompareSongsView(access);
          final List<JTextField> fields = components(view, JTextField.class).toList();
          final List<JButton> find =
              components(view, JButton.class).filter(b -> "Find".equals(b.getText())).toList();
          final List<JComboBox> choices =
              components(view, JComboBox.class)
                  .filter(b -> b.getAccessibleContext().getAccessibleName().endsWith(" matches"))
                  .toList();
          final JButton compare =
              components(view, JButton.class)
                  .filter(b -> "Compare".equals(b.getText()))
                  .findFirst()
                  .orElseThrow();
          fields.getFirst().setText("see you again");
          find.getFirst().doClick(0);
          assertEquals(2, choices.getFirst().getItemCount());
          assertTrue(choices.getFirst().getItemAt(1).toString().contains(TYLER));
          choices.getFirst().setSelectedIndex(1);
          fields.getLast().setText("Flashing");
          find.getLast().doClick(0);
          assertEquals(2, choices.getLast().getItemCount());
          assertEquals(1, choices.getFirst().getSelectedIndex());
          choices.getLast().setSelectedIndex(0);
          compare.doClick(0);
          final JTable table = components(view, JTable.class).findFirst().orElseThrow();
          assertTrue(table.getColumnName(1).contains(TYLER));
          assertEquals("#11 (better)", table.getValueAt(0, 1));
          fields.getFirst().setText("again");
          assertFalse(choices.getFirst().isVisible());
          compare.doClick(0);
          assertTrue(choices.getFirst().isVisible());
          assertEquals(-1, choices.getFirst().getSelectedIndex());
        });
  }

  @Test
  void compareUsesAUniqueExactTitleBeforeOfferingKeywordChoices() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          final CompareSongsView view = Main.createCompareSongsView(access);
          final List<JTextField> fields = components(view, JTextField.class).toList();
          fields.getFirst().setText("Flashing Lights");
          fields.getLast().setText("kali uchis");
          components(view, JButton.class)
              .filter(b -> "Compare".equals(b.getText()))
              .findFirst()
              .orElseThrow()
              .doClick(0);
          final JTable table = components(view, JTable.class).findFirst().orElseThrow();
          assertTrue(table.getColumnName(1).contains("Flashing Lights"));
          assertTrue(table.getColumnName(2).contains(TYLER));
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
}
