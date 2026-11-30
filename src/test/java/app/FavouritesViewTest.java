package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.JsonFavouritesStore;
import entity.ChartEntry;
import entity.ChartHistory;
import entity.FavouriteSongs;
import entity.Song;
import java.awt.Component;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.favourites.FavouritesChartDataAccessInterface;
import use_case.favourites.FavouritesDataAccessInterface;
import view.FavouritesView;

class FavouritesViewTest {
  private static final Song GOLDEN =
      new Song("spotify:track:a", "Golden", "HUNTR/X|EJAE", LocalDate.of(2025, 6, 20));
  private static final Song GOLDEN_HS =
      new Song("spotify:track:h", "Golden", "Harry Styles", LocalDate.of(2019, 12, 13));

  @Test
  void findThenAdd_showsFavourite() throws Exception {
    MemoryStore store = new MemoryStore(List.of());
    SwingUtilities.invokeAndWait(
        () -> {
          FavouritesView view = Main.createFavouritesView(new Charts(), store);
          named(view, JTextField.class, "queryField").setText("golden");
          named(view, JButton.class, "findButton").doClick(0);
          JList<?> choices = named(view, JList.class, "choiceList");
          JButton add = named(view, JButton.class, "addButton");
          assertEquals(2, choices.getModel().getSize());
          assertFalse(add.isEnabled());

          choices.setSelectedIndex(0);
          assertTrue(add.isEnabled());
          add.doClick(0);

          JList<?> favourites = named(view, JList.class, "favouriteList");
          assertEquals(1, favourites.getModel().getSize());
          assertTrue(String.valueOf(favourites.getModel().getElementAt(0)).startsWith("Golden – "));
          assertEquals("Added Golden.", named(view, JLabel.class, "messageLabel").getText());
        });
    assertEquals(List.of(GOLDEN), store.favourites.songs());
  }

  @Test
  void remove_disabledUntilSelection() throws Exception {
    MemoryStore store = new MemoryStore(List.of(GOLDEN));
    SwingUtilities.invokeAndWait(
        () -> {
          FavouritesView view = Main.createFavouritesView(new Charts(), store);
          JList<?> favourites = named(view, JList.class, "favouriteList");
          JButton remove = named(view, JButton.class, "removeButton");
          assertEquals(1, favourites.getModel().getSize());
          assertFalse(remove.isEnabled());

          favourites.setSelectedIndex(0);
          assertTrue(remove.isEnabled());
          remove.doClick(0);

          assertEquals(0, favourites.getModel().getSize());
        });
    assertEquals(List.of(), store.favourites.songs());
  }

  @Test
  void marketChange_redrawsRows() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          FavouritesView view =
              Main.createFavouritesView(new Charts(), new MemoryStore(List.of(GOLDEN)));
          JList<?> favourites = named(view, JList.class, "favouriteList");
          assertTrue(
              String.valueOf(favourites.getModel().getElementAt(0))
                  .endsWith("latest #4 on 2026-11-08  ·  best #1"));

          named(view, JComboBox.class, "marketBox").setSelectedItem("US");

          assertTrue(
              String.valueOf(favourites.getModel().getElementAt(0)).endsWith("not charted in US"));
        });
  }

  @Test
  void unreadableStore_disablesAddAndRemove() throws Exception {
    MemoryStore store = new MemoryStore(List.of());
    store.failLoad = true;
    SwingUtilities.invokeAndWait(
        () -> {
          FavouritesView view = Main.createFavouritesView(new Charts(), store);
          named(view, JTextField.class, "queryField").setText("golden");
          named(view, JButton.class, "findButton").doClick(0);

          assertTrue(
              named(view, JLabel.class, "messageLabel").getText().startsWith("Couldn't read"));
          assertEquals(0, named(view, JList.class, "choiceList").getModel().getSize());
          assertFalse(named(view, JButton.class, "addButton").isEnabled());
          assertFalse(named(view, JButton.class, "removeButton").isEnabled());
        });
    assertEquals(0, store.saveCount);
  }

  @Test
  void twoWindowsOnOneFile_eachAddIsKept(@TempDir Path folder) throws Exception {
    Path file = folder.resolve("favourites.json");
    SwingUtilities.invokeAndWait(
        () -> {
          FavouritesView first =
              Main.createFavouritesView(new Charts(), new JsonFavouritesStore(file));
          FavouritesView second =
              Main.createFavouritesView(new Charts(), new JsonFavouritesStore(file));

          findAndAdd(first, 0);
          findAndAdd(second, 1);
        });
    assertEquals(List.of(GOLDEN_HS, GOLDEN), new JsonFavouritesStore(file).load().songs());
  }

  private static void findAndAdd(FavouritesView view, int choice) {
    named(view, JTextField.class, "queryField").setText("golden");
    named(view, JButton.class, "findButton").doClick(0);
    named(view, JList.class, "choiceList").setSelectedIndex(choice);
    named(view, JButton.class, "addButton").doClick(0);
  }

  private static <T extends Component> T named(FavouritesView view, Class<T> type, String name) {
    return MainTest.components(view, type)
        .filter(component -> name.equals(component.getName()))
        .findFirst()
        .orElseThrow();
  }

  private static final class MemoryStore implements FavouritesDataAccessInterface {
    private FavouriteSongs favourites;
    private boolean failLoad;
    private int saveCount;

    private MemoryStore(List<Song> songs) {
      favourites = new FavouriteSongs(songs);
    }

    @Override
    public FavouriteSongs load() throws IOException {
      if (failLoad) {
        throw new IOException("bad file");
      }
      return new FavouriteSongs(favourites.songs());
    }

    @Override
    public void save(FavouriteSongs newFavourites) {
      favourites = new FavouriteSongs(newFavourites.songs());
      saveCount++;
    }

    @Override
    public String location() {
      return "memory";
    }
  }

  private static final class Charts implements FavouritesChartDataAccessInterface {
    @Override
    public List<Song> searchSongsByTitle(String query) {
      return List.of(GOLDEN, GOLDEN_HS);
    }

    @Override
    public Optional<ChartHistory> findChartHistory(String songUri, String country) {
      if (!GOLDEN.uri().equals(songUri) || !"ca".equals(country)) {
        return Optional.empty();
      }
      return Optional.of(
          new ChartHistory(
              List.of(
                  new ChartEntry(
                      LocalDate.of(2026, 11, 8),
                      "ca",
                      4,
                      1_000L,
                      1,
                      LocalDate.of(2025, 9, 1),
                      100,
                      10,
                      "NO_CHANGE"))));
    }
  }
}
