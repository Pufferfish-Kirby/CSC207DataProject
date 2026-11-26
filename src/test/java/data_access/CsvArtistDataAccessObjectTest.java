package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Artist;
import entity.ArtistPerformance;
import entity.Country;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvArtistDataAccessObjectTest {
  private static final String DRAKE = "spotify:artist:3TVXtAsR1Inumwj472S9r4";
  private static final String OTHER_DRAKE = "spotify:artist:otherdrake";
  private static final String TYLER = "spotify:artist:tyler";
  private static final String NEWBIE = "spotify:artist:newbie";

  @TempDir Path data;

  private CsvArtistDataAccessObject dao;

  @BeforeEach
  void setUp() throws IOException {
    Files.writeString(
        data.resolve("artists.csv"),
        """
                        artist_uri,artist_name,monthly_listeners,monthly_listeners_rank,monthly_listeners_peak_rank,monthly_listeners_peak_listeners
                        spotify:artist:3TVXtAsR1Inumwj472S9r4,Drake,93827617,1,1,100000000
                        spotify:artist:otherdrake,Drake,,,,
                        spotify:artist:tyler,"Tyler, The Creator",40000000,12,,41000000
                        spotify:artist:newbie,Newbie,2400000,310,,
                        """);
    Files.writeString(
        data.resolve("charts_artists_daily.csv"),
        """
                        date,country,rank,uri,artist_name,peak_rank,previous_rank,days_on_chart,consecutive_days,entry_status,peak_date,entry_rank,entry_date
                        2026-09-10,global,3,spotify:artist:3TVXtAsR1Inumwj472S9r4,Drake,1,3,1786,1786,NO_CHANGE,2022-05-09,2,2021-10-21
                        2026-09-11,global,1,spotify:artist:3TVXtAsR1Inumwj472S9r4,Drake,1,3,1787,1787,MOVED_UP,2022-05-09,2,2021-10-21
                        2026-09-10,ca,1,spotify:artist:3TVXtAsR1Inumwj472S9r4,Drake,1,1,1786,1786,NO_CHANGE,2021-10-21,1,2021-10-21
                        2026-09-10,ca,,spotify:artist:3TVXtAsR1Inumwj472S9r4,Drake,1,1,1786,1786,NO_CHANGE,2021-10-21,1,2021-10-21
                        2026-10-01,ca,42,spotify:artist:newbie,Newbie,,,,,NEW_ENTRY,,42,2026-10-01
                        """);
    dao =
        new CsvArtistDataAccessObject(
            data.resolve("artists.csv"), data.resolve("charts_artists_daily.csv"));
  }

  @Test
  void findArtistsByName_matchesPartOfTheNameIgnoringCase() {
    List<Artist> matches = dao.findArtistsByName("drak");
    assertEquals(2, matches.size());
    assertEquals(DRAKE, matches.get(0).uri());
    assertEquals(OTHER_DRAKE, matches.get(1).uri());
  }

  @Test
  void findArtistsByName_readsNamesThatContainCommas() {
    List<Artist> matches = dao.findArtistsByName("tyler, the");
    assertEquals(1, matches.size());
    assertEquals("Tyler, The Creator", matches.get(0).name());
    assertEquals(40_000_000L, matches.get(0).monthlyListeners());
    assertEquals(12, matches.get(0).monthlyListenersRank());
    assertEquals(TYLER, matches.get(0).uri());
  }

  @Test
  void findArtistsByName_noMatchIsEmpty() {
    assertTrue(dao.findArtistsByName("zzz").isEmpty());
  }

  @Test
  void blankListenerNumbers_areUnknown() {
    Artist other = dao.findArtistByUri(OTHER_DRAKE).orElseThrow();
    assertNull(other.monthlyListeners());
    assertNull(other.monthlyListenersRank());
  }

  @Test
  void findArtistByUri_findsExactlyThatArtist() {
    Artist drake = dao.findArtistByUri(DRAKE).orElseThrow();
    assertEquals("Drake", drake.name());
    assertEquals(93_827_617L, drake.monthlyListeners());
    assertEquals(1, drake.monthlyListenersRank());
    assertFalse(dao.findArtistByUri("spotify:artist:missing").isPresent());
  }

  @Test
  void getPerformances_separatesTheFourCharts() {
    List<ArtistPerformance> global = dao.getPerformances(DRAKE, Country.GLOBAL);
    assertEquals(2, global.size());
    assertEquals(LocalDate.of(2026, 9, 10), global.get(0).date());
    assertEquals(3, global.get(0).rank());
    assertEquals(Country.GLOBAL, global.get(0).country());
    assertEquals(DRAKE, global.get(0).uri());
    assertEquals(1, global.get(0).peakRank());
    assertEquals(LocalDate.of(2022, 5, 9), global.get(0).peakDate());
    assertEquals(1787, global.get(1).daysOnChart());
    assertEquals(1, dao.getPerformances(DRAKE, Country.CANADA).size());
    assertTrue(dao.getPerformances(DRAKE, Country.UK).isEmpty());
    assertTrue(dao.getPerformances(OTHER_DRAKE, Country.GLOBAL).isEmpty());
  }

  @Test
  void rowsWithoutARank_areSkipped() {
    List<ArtistPerformance> canada = dao.getPerformances(DRAKE, Country.CANADA);
    assertEquals(1, canada.size());
    assertEquals(1, canada.get(0).rank());
  }

  @Test
  void blankPeakAndDayColumns_fallBackToSafeValues() {
    ArtistPerformance row = dao.getPerformances(NEWBIE, Country.CANADA).get(0);
    assertEquals(42, row.rank());
    assertEquals(42, row.peakRank());
    assertNull(row.peakDate());
    assertEquals(0, row.daysOnChart());
  }

  @Test
  void missingFile_isReportedAsAnIoException() {
    Path artists = data.resolve("artists.csv");
    Path missing = data.resolve("nope.csv");
    assertThrows(IOException.class, () -> new CsvArtistDataAccessObject(missing, missing));
    assertThrows(IOException.class, () -> new CsvArtistDataAccessObject(artists, missing));
  }
}
