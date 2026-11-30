package app;

import static app.MainTest.components;
import static org.junit.jupiter.api.Assertions.*;

import data_access.CsvArtistDataAccessObject;
import data_access.CsvChartDataAccessObject;
import data_access.FileComparisonBookmarkStore;
import entity.Country;
import java.awt.Container;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.IntStream;
import javax.swing.*;
import org.jfree.chart.ChartPanel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.compare_songs.ComparisonBookmarkDataAccessInterface.SavedPair;

class MilestoneDemoTest {
  private static final Path SONGS = Path.of("src/test/resources/testdata");
  @TempDir Path temporary;

  @Test
  void allTabsAndChangedMarketShowTheCorrectHistory() throws Exception {
    var songs = new CsvChartDataAccessObject(SONGS);
    var artists = artistData();
    SwingUtilities.invokeAndWait(
        () -> {
          var tabs = Main.createTabs(songs, artists);
          assertEquals(
              List.of(
                  "Song history",
                  "Compare two songs",
                  "View artist profile",
                  "Explain a song",
                  "Favourites"),
              IntStream.range(0, tabs.getTabCount()).mapToObj(tabs::getTitleAt).toList());
          var history = (Container) tabs.getComponentAt(0);
          components(history, JTextField.class).findFirst().orElseThrow().setText("Choosin' Texas");
          var lookup = button(history, "Look up");
          var chart = components(history, ChartPanel.class).findFirst().orElseThrow();
          var facts = components(history, JTextArea.class).findFirst().orElseThrow();
          lookup.doClick(0);
          assertTrue(chart.getParent().isVisible());
          assertTrue(facts.getText().contains("Latest rank: #2 "));
          var markets =
              components(history, JComboBox.class)
                  .filter(box -> box.getItemCount() == Country.values().length)
                  .findFirst()
                  .orElseThrow();
          markets.setSelectedItem(Country.US.displayName());
          assertTrue(chart.getParent().isVisible());
          assertTrue(facts.getText().contains("Latest rank: #7 "));
          assertEquals(7, chart.getChart().getXYPlot().getDataset().getY(0, 0).intValue());
        });
  }

  @Test
  void twoArtistsWithTheSameNameCanBothBeSelected() throws Exception {
    var artists = artistData();
    SwingUtilities.invokeAndWait(
        () -> {
          var view = Main.createViewArtistProfileView(artists);
          components(view, JTextField.class).findFirst().orElseThrow().setText("Sam");
          var search = button(view, "View Profile");
          var profile = components(view, JTextArea.class).findFirst().orElseThrow();
          for (String label : List.of("900 monthly listeners", "listeners unknown")) {
            search.doClick(0);
            var choices = components(view, JComboBox.class).findFirst().orElseThrow();
            assertEquals(3, choices.getItemCount());
            int index =
                IntStream.range(1, choices.getItemCount())
                    .filter(i -> choices.getItemAt(i).toString().contains(label))
                    .findFirst()
                    .orElseThrow();
            choices.setSelectedIndex(index);
            boolean knownListeners = label.startsWith("900");
            assertTrue(
                profile
                    .getText()
                    .contains(
                        knownListeners ? "Monthly listeners: 900" : "Monthly listeners: N/A"));
            assertTrue(
                profile
                    .getText()
                    .contains(knownListeners ? "did not chart" : "Best rank (chart window): #14"));
          }
        });
  }

  @Test
  void savedDuplicateTitleAndMarketSurviveOpeningANewView() throws Exception {
    var songs = new CsvChartDataAccessObject(SONGS);
    Path file = temporary.resolve("nested/pair.properties");
    SwingUtilities.invokeAndWait(
        () -> {
          var view = Main.createCompareSongsView(songs, new FileComparisonBookmarkStore(file));
          var fields = components(view, JTextField.class).toList();
          assertFalse(button(view, "Save pair").isEnabled());
          button(view, "Load saved pair").doClick(0);
          assertTrue(
              components(view, JLabel.class)
                  .anyMatch(label -> "No saved comparison yet.".equals(label.getText())));
          fields.getFirst().setText("Babydoll");
          fields.getLast().setText("Be Her");
          var compare = button(view, "Compare");
          button(view, "Find").doClick(0);
          var recordings =
              components(view, JComboBox.class)
                  .filter(
                      b ->
                          "First song title matches"
                              .equals(b.getAccessibleContext().getAccessibleName()))
                  .findFirst()
                  .orElseThrow();
          int index =
              IntStream.range(0, recordings.getItemCount())
                  .filter(i -> recordings.getItemAt(i).toString().contains("Dominic Fike"))
                  .findFirst()
                  .orElseThrow();
          recordings.setSelectedIndex(index);
          compare.doClick(0);
          var save = button(view, "Save pair");
          assertTrue(save.isEnabled());
          save.doClick(0);
          assertTrue(Files.isRegularFile(file));
          fields.getFirst().setText("unknown");
          assertFalse(save.isEnabled());
          var reopened = Main.createCompareSongsView(songs, new FileComparisonBookmarkStore(file));
          button(reopened, "Load saved pair").doClick(0);
          var table = components(reopened, JTable.class).findFirst().orElseThrow();
          assertTrue(table.getColumnName(1).contains("Dominic Fike"));
          assertTrue(table.getColumnName(2).contains("Be Her"));
          assertTrue(
              components(reopened, ChartPanel.class)
                  .findFirst()
                  .orElseThrow()
                  .getParent()
                  .isVisible());
        });
    var store = new FileComparisonBookmarkStore(file);
    assertEquals("ca", store.load().orElseThrow().market());
    Files.writeString(file, "first.title=broken");
    assertThrows(IOException.class, store::load);
  }

  @Test
  void missingDatesBreakTheHistoryLine() throws Exception {
    Files.writeString(
        temporary.resolve("charts_songs_daily.csv"),
        Files.readString(SONGS.resolve("charts_songs_daily.csv"))
            .replace("2026-11-07,ca,3,", "2026-11-05,ca,3,"));
    var access = new CsvChartDataAccessObject(temporary);
    SwingUtilities.invokeAndWait(
        () -> {
          var view = Main.createSongHistoryView(access);
          components(view, JTextField.class).findFirst().orElseThrow().setText("Choosin' Texas");
          button(view, "Look up").doClick(0);
          var dataset =
              components(view, ChartPanel.class)
                  .findFirst()
                  .orElseThrow()
                  .getChart()
                  .getXYPlot()
                  .getDataset();
          assertEquals(3, dataset.getItemCount(0));
          assertNull(dataset.getY(0, 1));
          assertEquals(2, dataset.getY(0, 2).intValue());
        });
  }

  @Test
  void loadingASavedUsMarketRecomputesBothMetrics() throws Exception {
    var charts = Files.readString(SONGS.resolve("charts_songs_daily.csv"));
    String beHer = charts.lines().filter(l -> l.contains(",Be Her,")).findFirst().orElseThrow();
    Files.writeString(
        temporary.resolve("charts_songs_daily.csv"),
        charts + "\n" + beHer.replace(",ca,20,", ",us,20,") + "\n");
    var access = new CsvChartDataAccessObject(temporary);
    var store = new FileComparisonBookmarkStore(temporary.resolve("pair.properties"));
    store.save(
        new SavedPair("Choosin' Texas", "spotify:track:tx1", "Be Her", "spotify:track:be1", "us"));
    SwingUtilities.invokeAndWait(
        () -> {
          var view = Main.createCompareSongsView(access, store);
          button(view, "Load saved pair").doClick(0);
          var market =
              components(view, JComboBox.class)
                  .filter(b -> "Chart market".equals(b.getAccessibleContext().getAccessibleName()))
                  .findFirst()
                  .orElseThrow();
          assertEquals(Country.US.displayName(), market.getSelectedItem());
          assertEquals(
              "#7 (better)",
              components(view, JTable.class).findFirst().orElseThrow().getValueAt(0, 1));
        });
  }

  @Test
  void bookmarkFailuresArePresentedWithoutClearingTheComparison() throws Exception {
    var songs = new CsvChartDataAccessObject(SONGS);
    var file = temporary.resolve("pair.properties");
    var store = new FileComparisonBookmarkStore(file);
    store.save(
        new SavedPair("Choosin' Texas", "spotify:track:tx1", "Be Her", "spotify:track:be1", "bad"));
    SwingUtilities.invokeAndWait(
        () -> {
          var view = Main.createCompareSongsView(songs, store);
          var fields = components(view, JTextField.class).toList();
          fields.getFirst().setText("Choosin' Texas");
          fields.getLast().setText("Be Her");
          button(view, "Compare").doClick(0);
          button(view, "Load saved pair").doClick(0);
          assertTrue(
              components(view, JLabel.class)
                  .anyMatch(label -> label.getText().contains("Unknown saved market.")));
          assertTrue(button(view, "Save pair").isEnabled());
        });
    Files.writeString(file, "first.title=Incomplete");
    SwingUtilities.invokeAndWait(
        () -> {
          var view = Main.createCompareSongsView(songs, new FileComparisonBookmarkStore(file));
          button(view, "Load saved pair").doClick(0);
          assertTrue(
              components(view, JLabel.class)
                  .anyMatch(label -> label.getText().startsWith("Could not load the comparison")));
          var unwritable =
              Main.createCompareSongsView(
                  songs, new FileComparisonBookmarkStore(file.resolve("pair")));
          var fields = components(unwritable, JTextField.class).toList();
          fields.getFirst().setText("Choosin' Texas");
          fields.getLast().setText("Be Her");
          button(unwritable, "Compare").doClick(0);
          button(unwritable, "Save pair").doClick(0);
          assertTrue(
              components(unwritable, JLabel.class)
                  .anyMatch(label -> label.getText().startsWith("Could not save the comparison")));
        });
  }

  private CsvArtistDataAccessObject artistData() throws IOException {
    Path artists = temporary.resolve("artists.csv");
    Path charts = temporary.resolve("artist-charts.csv");
    Files.writeString(
        artists,
        "artist_uri,artist_name,monthly_listeners,monthly_listeners_rank\na1,Sam,900,1\na2,Sam,,\n");
    Files.writeString(
        charts,
        "date,country,rank,uri,peak_rank,peak_date,days_on_chart\n2026-11-08,ca,14,a2,14,2026-11-08,1\n");
    return new CsvArtistDataAccessObject(artists, charts);
  }

  private static JButton button(Container view, String title) {
    return components(view, JButton.class)
        .filter(b -> title.equals(b.getText()))
        .findFirst()
        .orElseThrow();
  }
}
