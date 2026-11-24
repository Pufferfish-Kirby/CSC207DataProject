package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Artist;
import entity.ArtistChartEntry;
import entity.Chart;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.view_artist_profile.*;

class ViewArtistProfileInteractorTest {
  private static final String DRAKE = "spotify:artist:drake";
  private static final String NEWBIE = "spotify:artist:newbie";
  private static final String NOBODY = "spotify:artist:nobody";

  private FakeDataAccess dataAccess;
  private CapturingPresenter presenter;
  private ViewArtistProfileInteractor interactor;

  @BeforeEach
  void setUp() {
    dataAccess = new FakeDataAccess();
    dataAccess.artists.add(new Artist(DRAKE, "Drake", 75_000_000L, 1));
    dataAccess.artists.add(new Artist(NEWBIE, "Newbie", 2_400_000L, null));
    dataAccess.artists.add(new Artist(NOBODY, "Nobody", 1_000L, 5000));
    dataAccess.artists.add(new Artist("spotify:artist:a1", "Sam", 500L, 9));
    dataAccess.artists.add(new Artist("spotify:artist:a2", "Sam", 900L, 8));

    dataAccess.add(DRAKE, Chart.GLOBAL, "2026-09-10", 3, 1, 100);
    dataAccess.add(DRAKE, Chart.GLOBAL, "2026-09-11", 1, 1, 101);
    dataAccess.add(DRAKE, Chart.GLOBAL, "2026-09-12", 1, 1, 102);
    dataAccess.add(DRAKE, Chart.CANADA, "2026-09-10", 2, 1, 50);
    dataAccess.add(NEWBIE, Chart.CANADA, "2026-10-01", 42, 40, 7);

    presenter = new CapturingPresenter();
    interactor = new ViewArtistProfileInteractor(dataAccess, presenter);
  }

  @Test
  void chartsOnTwoChartsInDisplayOrder() {
    interactor.execute(new ViewArtistProfileInputData("drake"));
    ViewArtistProfileOutputData out = presenter.success;
    assertNotNull(out);
    assertEquals("Drake", out.artistName());
    assertEquals(2, out.chartStats().size());
    ChartStats global = out.chartStats().get(0);
    assertEquals("Global", global.chartName());
    assertEquals(1, global.bestRank());
    assertEquals(LocalDate.parse("2026-09-11"), global.bestRankDate());
    assertEquals(3, global.daysCharted());
    assertEquals(5.0 / 3, global.averageRank(), 1e-9);
    assertEquals(102, global.totalDaysOnChart());
    assertEquals("Canada", out.chartStats().get(1).chartName());
  }

  @Test
  void onlyChartsWhereArtistAppears() {
    interactor.execute(new ViewArtistProfileInputData("Newbie"));
    assertEquals(1, presenter.success.chartStats().size());
    assertEquals("Canada", presenter.success.chartStats().get(0).chartName());
    assertNull(presenter.success.monthlyListenersRank());
  }

  @Test
  void artistThatNeverCharted() {
    interactor.execute(new ViewArtistProfileInputData("Nobody"));
    assertTrue(presenter.success.chartStats().isEmpty());
  }

  @Test
  void emptyNameFails() {
    interactor.execute(new ViewArtistProfileInputData("   "));
    assertEquals("Please enter an artist name.", presenter.error);
  }

  @Test
  void unknownArtistFails() {
    interactor.execute(new ViewArtistProfileInputData("Zzz"));
    assertEquals("Artist not found: Zzz", presenter.error);
  }

  @Test
  void severalMatchesListsOptions() {
    interactor.execute(new ViewArtistProfileInputData("Sam"));
    assertEquals(
        List.of("spotify:artist:a2", "spotify:artist:a1"),
        presenter.choices.stream().map(Artist::uri).toList());
    interactor.execute(new ViewArtistProfileInputData("Sam", "spotify:artist:a1"));
    assertEquals(500L, presenter.success.monthlyListeners());
    interactor.execute(new ViewArtistProfileInputData("Newbie", "spotify:artist:a1"));
    assertEquals("Artist not found: Newbie", presenter.error);
  }

  private static final class FakeDataAccess implements ViewArtistProfileDataAccessInterface {
    private final List<Artist> artists = new ArrayList<>();
    private final List<ArtistChartEntry> entries = new ArrayList<>();

    void add(String uri, Chart chart, String date, int rank, int peak, int days) {
      entries.add(new ArtistChartEntry(LocalDate.parse(date), chart, rank, uri, peak, null, days));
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
    public List<ArtistChartEntry> getChartEntries(String artistUri, Chart chart) {
      List<ArtistChartEntry> result = new ArrayList<>();
      for (ArtistChartEntry entry : entries) {
        if (entry.uri().equals(artistUri) && entry.chart() == chart) {
          result.add(entry);
        }
      }
      return result;
    }
  }

  private static final class CapturingPresenter implements ViewArtistProfileOutputBoundary {
    private List<Artist> choices;

    @Override
    public void prepareSelectionView(List<Artist> artists) {
      choices = artists;
    }

    private ViewArtistProfileOutputData success;
    private String error;

    @Override
    public void prepareSuccessView(ViewArtistProfileOutputData outputData) {
      success = outputData;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      error = errorMessage;
    }
  }
}
