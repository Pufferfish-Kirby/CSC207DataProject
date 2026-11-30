package use_case.view_artist_profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Artist;
import entity.ArtistPerformance;
import entity.Country;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ViewArtistProfileTest {
  private static final String DRAKE = "spotify:artist:3TVXtAsR1Inumwj472S9r4";
  private static final String DRAKE_OTHER = "spotify:artist:otherdrake";
  private static final String NEWBIE = "spotify:artist:newbie";
  private static final String NOBODY = "spotify:artist:nobody";
  private static final String SAM_SMALL = "spotify:artist:sam1";
  private static final String SAM_BIG = "spotify:artist:sam2";
  private static final int MANY = 60;
  private static final int MAX_OPTIONS = 50;

  private FakeDataAccess dataAccess;
  private RecordingPresenter presenter;
  private ViewArtistProfileInteractor interactor;

  @BeforeEach
  void setUp() {
    dataAccess = new FakeDataAccess();
    // The unlisted duplicate comes first, to prove the charted Drake is sorted ahead of it.
    dataAccess.artists.add(new Artist(DRAKE_OTHER, "Drake", null, null));
    dataAccess.artists.add(new Artist(DRAKE, "Drake", 93_827_617L, 1));
    dataAccess.artists.add(new Artist(NEWBIE, "Newbie", 2_400_000L, null));
    dataAccess.artists.add(new Artist(NOBODY, "Nobody", 1_000L, 5000));
    dataAccess.artists.add(new Artist(SAM_SMALL, "Sam", 500L, 9));
    dataAccess.artists.add(new Artist(SAM_BIG, "Sam", 900L, 8));

    dataAccess.add(DRAKE, Country.GLOBAL, "2026-09-10", 3, 1, 100);
    dataAccess.add(DRAKE, Country.GLOBAL, "2026-09-11", 1, 1, 101);
    dataAccess.add(DRAKE, Country.GLOBAL, "2026-09-12", 1, 1, 102);
    dataAccess.add(DRAKE, Country.CANADA, "2026-09-10", 2, 1, 50);
    dataAccess.add(NEWBIE, Country.CANADA, "2026-10-01", 42, 40, 7);

    presenter = new RecordingPresenter();
    interactor = new ViewArtistProfileInteractor(dataAccess, presenter);
  }

  private void typeName(String name) {
    interactor.execute(new ViewArtistProfileInputData(name, ""));
  }

  @Test
  void singleArtist_chartsInDisplayOrderWithGlobalFirst() {
    typeName("Newbie");
    assertEquals("Newbie", presenter.success.artistName());
    assertEquals(1, presenter.success.chartStats().size());
    assertEquals("Canada", presenter.success.chartStats().get(0).chartName());
    assertNull(presenter.success.monthlyListenersRank());
  }

  @Test
  void pickedArtist_showsStatsPerChart() {
    interactor.execute(new ViewArtistProfileInputData("", DRAKE));
    List<ChartStats> stats = presenter.success.chartStats();
    assertEquals(2, stats.size());
    assertEquals("Global", stats.get(0).chartName());
    assertEquals("Canada", stats.get(1).chartName());
    assertEquals(1, stats.get(0).bestRank());
    assertEquals(LocalDate.parse("2026-09-11"), stats.get(0).bestRankDate());
    assertEquals(3, stats.get(0).daysCharted());
    assertEquals(5.0 / 3, stats.get(0).averageRank(), 1e-9);
    assertEquals(1, stats.get(0).peakRank());
    assertEquals(102, stats.get(0).totalDaysOnChart());
  }

  @Test
  void totalDays_isFlaggedOnlyWhereTheArtistWasOnSinceTheChartBegan() {
    interactor.execute(new ViewArtistProfileInputData("", DRAKE));
    List<ChartStats> drake = presenter.success.chartStats();
    assertTrue(drake.get(0).sinceChartBegan()); // Global: 102, the same as the longest run
    assertFalse(drake.get(1).sinceChartBegan()); // Canada: 50, less than the longest run

    typeName("Newbie");
    assertFalse(presenter.success.chartStats().get(0).sinceChartBegan()); // Canada: 7
  }

  @Test
  void artistThatNeverCharted_hasNoChartStats() {
    typeName("Nobody");
    assertTrue(presenter.success.chartStats().isEmpty());
  }

  @Test
  void emptyName_fails() {
    typeName("   ");
    assertEquals("Please enter an artist name.", presenter.error);
  }

  @Test
  void nullInputs_failAsEmpty() {
    interactor.execute(new ViewArtistProfileInputData(null, null));
    assertEquals("Please enter an artist name.", presenter.error);
  }

  @Test
  void unknownName_fails() {
    typeName("Zzz");
    assertEquals("Artist not found: Zzz", presenter.error);
  }

  @Test
  void unknownUri_fails() {
    interactor.execute(new ViewArtistProfileInputData("", "spotify:artist:zzz"));
    assertEquals("Artist not found: spotify:artist:zzz", presenter.error);
  }

  @Test
  void sameNameArtists_offerChoicesWithChartedFirst() {
    typeName("drake");
    assertNull(presenter.success);
    assertEquals(2, presenter.choices.size());
    ArtistChoice first = presenter.choices.get(0);
    assertEquals(DRAKE, first.artist().uri());
    assertEquals(List.of("Global", "Canada"), first.chartedOn());
    ArtistChoice second = presenter.choices.get(1);
    assertEquals(DRAKE_OTHER, second.artist().uri());
    assertTrue(second.chartedOn().isEmpty());
  }

  @Test
  void sameNameWithoutCharts_sortsByListeners() {
    typeName("Sam");
    assertEquals(SAM_BIG, presenter.choices.get(0).artist().uri());
    assertEquals(SAM_SMALL, presenter.choices.get(1).artist().uri());
  }

  @Test
  void pickingTheUnchartedDuplicate_showsThatArtist() {
    interactor.execute(new ViewArtistProfileInputData("", DRAKE_OTHER));
    assertNotNull(presenter.success);
    assertEquals("Drake", presenter.success.artistName());
    assertNull(presenter.success.monthlyListeners());
    assertTrue(presenter.success.chartStats().isEmpty());
  }

  @Test
  void manyPartialMatches_areCappedForTheDropdown() {
    for (int i = 0; i < MANY; i++) {
      dataAccess.artists.add(new Artist("spotify:artist:many" + i, "Many " + i, (long) i, i));
    }
    typeName("Many");
    assertEquals(MAX_OPTIONS, presenter.choices.size());
  }

  @Test
  void exactNamesComeFirst_thenOtherNamesFromMostListenersToFewest() {
    dataAccess.artists.add(new Artist("spotify:artist:bell", "Drake Bell", 5_000_000L, 40));
    dataAccess.artists.add(
        new Artist("spotify:artist:drakeo", "Drakeo the Ruler", 1_000_000L, 90));
    dataAccess.artists.add(new Artist("spotify:artist:ghost", "Drakes Ghost", null, null));
    typeName("Drake");
    assertEquals(
        List.of(
            DRAKE,
            DRAKE_OTHER,
            "spotify:artist:bell",
            "spotify:artist:drakeo",
            "spotify:artist:ghost"),
        uris(presenter.choices));
  }

  @Test
  void firstOrLastNameSearch_listsEveryArtistWhoseNameContainsIt() {
    dataAccess.artists.add(
        new Artist("spotify:artist:hawkins", "Taylor Hawkins", 3_000_000L, 50));
    dataAccess.artists.add(new Artist("spotify:artist:zach", "Zach Taylor", null, null));
    dataAccess.artists.add(new Artist("spotify:artist:swift", "Taylor Swift", 100_000_000L, 2));
    typeName("taylor");
    assertEquals(
        List.of("spotify:artist:swift", "spotify:artist:hawkins", "spotify:artist:zach"),
        uris(presenter.choices));
  }

  private static List<String> uris(List<ArtistChoice> choices) {
    List<String> uris = new ArrayList<>();
    for (ArtistChoice choice : choices) {
      uris.add(choice.artist().uri());
    }
    return uris;
  }

  @Test
  void tiedBestRank_reportsTheEarliestDateEvenWhenRowsAreOutOfOrder() {
    dataAccess.artists.add(new Artist("spotify:artist:tie", "Tie", 10L, 3));
    dataAccess.add("spotify:artist:tie", Country.US, "2026-10-05", 5, 5, 20);
    dataAccess.add("spotify:artist:tie", Country.US, "2026-10-02", 5, 6, 17);
    typeName("Tie");
    ChartStats stats = presenter.success.chartStats().get(0);
    assertEquals("US", stats.chartName());
    assertEquals(LocalDate.parse("2026-10-02"), stats.bestRankDate());
    assertEquals(5, stats.peakRank());
    assertEquals(20, stats.totalDaysOnChart());
  }

  private static final class FakeDataAccess implements ViewArtistProfileDataAccessInterface {
    private final List<Artist> artists = new ArrayList<>();
    private final List<ArtistPerformance> rows = new ArrayList<>();

    void add(String uri, Country country, String date, int rank, int peak, int days) {
      rows.add(new ArtistPerformance(LocalDate.parse(date), country, rank, uri, peak, null, days));
    }

    @Override
    public List<Artist> findArtistsByName(String name) {
      List<Artist> result = new ArrayList<>();
      for (Artist artist : artists) {
        if (artist.name().toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT))) {
          result.add(artist);
        }
      }
      return result;
    }

    @Override
    public Optional<Artist> findArtistByUri(String uri) {
      return artists.stream().filter(artist -> artist.uri().equals(uri)).findFirst();
    }

    @Override
    public List<ArtistPerformance> getPerformances(String artistUri, Country country) {
      List<ArtistPerformance> result = new ArrayList<>();
      for (ArtistPerformance row : rows) {
        if (row.uri().equals(artistUri) && row.country() == country) {
          result.add(row);
        }
      }
      return result;
    }

    @Override
    public int longestDaysOnChart() {
      return rows.stream().mapToInt(ArtistPerformance::daysOnChart).max().orElse(0);
    }
  }

  private static final class RecordingPresenter implements ViewArtistProfileOutputBoundary {
    private ViewArtistProfileOutputData success;
    private List<ArtistChoice> choices;
    private String error;

    @Override
    public void prepareSuccessView(ViewArtistProfileOutputData outputData) {
      success = outputData;
    }

    @Override
    public void prepareSelectionView(List<ArtistChoice> artistChoices) {
      choices = artistChoices;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      error = errorMessage;
    }
  }
}
