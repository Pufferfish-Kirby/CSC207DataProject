package use_case.favourites;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.FavouriteSongs;
import entity.Song;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FavouritesInteractorTest {
  private static final Song GOLDEN =
      new Song("spotify:track:a", "Golden", "HUNTR/X|EJAE", LocalDate.of(2025, 6, 20));
  private static final Song APT =
      new Song("spotify:track:b", "APT.", "ROSÉ|Bruno Mars", LocalDate.of(2024, 10, 18));

  private FakeStore store;
  private FakeCharts charts;
  private RecordingPresenter presenter;
  private FavouritesInteractor interactor;

  @BeforeEach
  void setUp() {
    store = new FakeStore();
    charts = new FakeCharts();
    presenter = new RecordingPresenter();
    interactor = new FavouritesInteractor(store, charts, presenter);
  }

  @Test
  void show_emptyStore_succeedsWithNoRows() {
    interactor.show(FavouritesInputData.forShow("ca"));

    assertEquals(List.of(), presenter.success.favourites());
    assertEquals("No favourites yet. Find a song to add one.", presenter.success.message());
    assertEquals("ca", presenter.success.market());
  }

  @Test
  void twoWindows_addInEach_keepsBothSongs() {
    FavouritesInteractor other = new FavouritesInteractor(store, charts, new RecordingPresenter());
    interactor.show(FavouritesInputData.forShow("ca"));
    other.show(FavouritesInputData.forShow("ca"));
    charts.results = List.of(GOLDEN, APT);
    interactor.search(FavouritesInputData.forSearch("song", "ca"));
    other.search(FavouritesInputData.forSearch("song", "ca"));

    interactor.add(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));
    other.add(FavouritesInputData.forSong(APT.uri(), "ca"));

    assertEquals(List.of(APT, GOLDEN), store.saved.songs());
  }

  @Test
  void twoWindows_removeInOne_keepsSongAddedInTheOther() {
    store.saved = new FavouriteSongs(List.of(GOLDEN));
    FavouritesInteractor other = new FavouritesInteractor(store, charts, new RecordingPresenter());
    interactor.show(FavouritesInputData.forShow("ca"));
    other.show(FavouritesInputData.forShow("ca"));
    charts.results = List.of(APT);
    other.search(FavouritesInputData.forSearch("apt", "ca"));
    other.add(FavouritesInputData.forSong(APT.uri(), "ca"));

    interactor.remove(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));

    assertEquals(List.of(APT), store.saved.songs());
    assertEquals(
        List.of(APT), presenter.success.favourites().stream().map(FavouriteRow::song).toList());
  }

  @Test
  void fileBecomesUnreadableAfterOpening_addDoesNotOverwriteIt() {
    charts.results = List.of(GOLDEN);
    interactor.show(FavouritesInputData.forShow("ca"));
    interactor.search(FavouritesInputData.forSearch("golden", "ca"));
    store.failLoad = true;

    interactor.add(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));

    assertEquals(0, store.saveCount);
    assertEquals(
        "Couldn't read your favourites file (/tmp/fav.json). Fix or delete it to start over.",
        presenter.unreadable);
  }

  @Test
  void show_rowsUseSelectedMarket() {
    store.saved = new FavouriteSongs(List.of(GOLDEN));
    charts.histories.put(
        GOLDEN.uri() + "|ca",
        new ChartHistory(
            List.of(entry(LocalDate.of(2026, 11, 7), 5), entry(LocalDate.of(2026, 11, 8), 4))));

    interactor.show(FavouritesInputData.forShow("ca"));
    FavouriteRow canada = presenter.success.favourites().get(0);
    interactor.show(FavouritesInputData.forShow("us"));
    FavouriteRow us = presenter.success.favourites().get(0);

    assertEquals(GOLDEN, canada.song());
    assertEquals(4, canada.latest().orElseThrow().rank());
    assertEquals(LocalDate.of(2026, 11, 8), canada.latest().orElseThrow().date());
    assertEquals(OptionalInt.of(1), canada.bestRank());
    assertEquals(Optional.empty(), us.latest());
    assertEquals(OptionalInt.empty(), us.bestRank());
  }

  @Test
  void search_blankQuery_asksForInput() {
    interactor.search(FavouritesInputData.forSearch("   ", "ca"));

    assertEquals("Enter a song title or keywords.", presenter.searchFail);
  }

  @Test
  void search_noMatches() {
    interactor.search(FavouritesInputData.forSearch("zzz", "ca"));

    assertEquals("No songs match: zzz", presenter.searchFail);
  }

  @Test
  void search_noMatchesAfterResults_clearsChoicesSoOldOnesCantBeAdded() {
    charts.results = List.of(GOLDEN);
    interactor.search(FavouritesInputData.forSearch("golden", "ca"));
    charts.results = List.of();

    interactor.search(FavouritesInputData.forSearch("zzz", "ca"));
    interactor.add(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));

    assertEquals("Find the song first.", presenter.fail);
    assertEquals(0, store.saveCount);
  }

  @Test
  void load_failureThenFileFixed_nextActionLoadsIt() {
    store.failLoad = true;
    interactor.show(FavouritesInputData.forShow("ca"));
    assertEquals(
        "Couldn't read your favourites file (/tmp/fav.json). Fix or delete it to start over.",
        presenter.unreadable);

    store.failLoad = false;
    store.saved = new FavouriteSongs(List.of(GOLDEN));
    interactor.show(FavouritesInputData.forShow("ca"));

    assertEquals(GOLDEN, presenter.success.favourites().get(0).song());
  }

  @Test
  void search_capsChoicesAt50() {
    List<Song> many = new ArrayList<>();
    for (int i = 0; i < 60; i++) {
      many.add(new Song("spotify:track:" + i, "Song " + i, "Artist", null));
    }
    charts.results = many;

    interactor.search(FavouritesInputData.forSearch("song", "ca"));

    assertEquals(50, presenter.success.choices().size());
    assertEquals(many.get(0), presenter.success.choices().get(0));
  }

  @Test
  void add_savesAndShowsNewestFirst() {
    store.saved = new FavouriteSongs(List.of(APT));
    charts.results = List.of(GOLDEN);
    interactor.search(FavouritesInputData.forSearch("golden", "ca"));

    interactor.add(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));

    assertEquals("Added Golden.", presenter.success.message());
    assertEquals(
        List.of(GOLDEN, APT),
        presenter.success.favourites().stream().map(FavouriteRow::song).toList());
    assertEquals(List.of(GOLDEN, APT), store.saved.songs());
    assertEquals(1, store.saveCount);
  }

  @Test
  void add_twice_reportsDuplicateAndSavesOnce() {
    charts.results = List.of(GOLDEN);
    interactor.search(FavouritesInputData.forSearch("golden", "ca"));

    interactor.add(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));
    interactor.add(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));

    assertEquals("Golden is already in your favourites.", presenter.fail);
    assertEquals(1, store.saveCount);
    assertEquals(List.of(GOLDEN), store.saved.songs());
  }

  @Test
  void add_unknownUri_asksToFindFirst() {
    interactor.add(FavouritesInputData.forSong("spotify:track:unknown", "ca"));

    assertEquals("Find the song first.", presenter.fail);
    assertEquals(0, store.saveCount);
  }

  @Test
  void messages_titleOrReasonEndingInPeriod_haveOnePeriod() {
    charts.results = List.of(APT);
    interactor.search(FavouritesInputData.forSearch("apt", "ca"));

    interactor.add(FavouritesInputData.forSong(APT.uri(), "ca"));
    assertEquals("Added APT.", presenter.success.message());

    interactor.remove(FavouritesInputData.forSong(APT.uri(), "ca"));
    assertEquals("Removed APT.", presenter.success.message());

    store.failSave = true;
    store.saveError = "Access is denied.";
    interactor.add(FavouritesInputData.forSong(APT.uri(), "ca"));
    assertEquals("Couldn't save favourites: Access is denied.", presenter.fail);
  }

  @Test
  void remove_savesAndShows() {
    store.saved = new FavouriteSongs(List.of(GOLDEN, APT));

    interactor.remove(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));

    assertEquals("Removed Golden.", presenter.success.message());
    assertEquals(List.of(APT), store.saved.songs());
    assertEquals(1, store.saveCount);
  }

  @Test
  void remove_notAFavourite_reportsItAndSavesNothing() {
    store.saved = new FavouriteSongs(List.of(APT));

    interactor.remove(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));

    assertEquals("That song is not in your favourites.", presenter.fail);
    assertEquals(0, store.saveCount);
  }

  @Test
  void search_unreadableFile_showsUnreadableNotChoices() {
    store.failLoad = true;
    charts.results = List.of(GOLDEN);

    interactor.search(FavouritesInputData.forSearch("golden", "ca"));

    assertEquals(
        "Couldn't read your favourites file (/tmp/fav.json). Fix or delete it to start over.",
        presenter.unreadable);
    assertNull(presenter.success);
  }

  @Test
  void save_failure_keepsListUnchanged() {
    store.failSave = true;
    charts.results = List.of(GOLDEN);
    interactor.search(FavouritesInputData.forSearch("golden", "ca"));

    interactor.add(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));
    assertEquals("Couldn't save favourites: disk full.", presenter.fail);

    interactor.show(FavouritesInputData.forShow("ca"));
    assertEquals(List.of(), presenter.success.favourites());
  }

  @Test
  void load_failure_isUnreadableAndBlocksEdits() {
    store.failLoad = true;
    String expected =
        "Couldn't read your favourites file (/tmp/fav.json). Fix or delete it to start over.";

    interactor.show(FavouritesInputData.forShow("ca"));
    assertEquals(expected, presenter.unreadable);

    presenter.unreadable = null;
    interactor.add(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));
    assertEquals(expected, presenter.unreadable);

    presenter.unreadable = null;
    interactor.remove(FavouritesInputData.forSong(GOLDEN.uri(), "ca"));
    assertEquals(expected, presenter.unreadable);

    assertEquals(0, store.saveCount);
    assertNull(presenter.success);
    assertTrue(store.loadCount >= 1);
  }

  private static ChartEntry entry(LocalDate date, int rank) {
    return new ChartEntry(
        date, "ca", rank, 1_000L, 1, LocalDate.of(2025, 9, 1), 100, 10, "MOVED_UP");
  }

  private static final class FakeStore implements FavouritesDataAccessInterface {
    private FavouriteSongs saved = new FavouriteSongs();
    private boolean failLoad;
    private boolean failSave;
    private String saveError = "disk full";
    private int saveCount;
    private int loadCount;

    @Override
    public FavouriteSongs load() throws IOException {
      loadCount++;
      if (failLoad) {
        throw new IOException("bad file");
      }
      return new FavouriteSongs(saved.songs());
    }

    @Override
    public void save(FavouriteSongs favourites) throws IOException {
      if (failSave) {
        throw new IOException(saveError);
      }
      saved = new FavouriteSongs(favourites.songs());
      saveCount++;
    }

    @Override
    public String location() {
      return "/tmp/fav.json";
    }
  }

  private static final class FakeCharts implements FavouritesChartDataAccessInterface {
    private List<Song> results = List.of();
    private final Map<String, ChartHistory> histories = new HashMap<>();

    @Override
    public List<Song> searchSongsByTitle(String query) {
      return results;
    }

    @Override
    public Optional<ChartHistory> findChartHistory(String songUri, String country) {
      return Optional.ofNullable(histories.get(songUri + "|" + country));
    }
  }

  private static final class RecordingPresenter implements FavouritesOutputBoundary {
    private FavouritesOutputData success;
    private String fail;
    private String unreadable;
    private String searchFail;

    @Override
    public void prepareSuccessView(FavouritesOutputData outputData) {
      success = outputData;
    }

    @Override
    public void prepareFailView(String error) {
      fail = error;
    }

    @Override
    public void prepareSearchFailView(String error) {
      searchFail = error;
    }

    @Override
    public void prepareUnreadableView(String error) {
      unreadable = error;
    }
  }
}
