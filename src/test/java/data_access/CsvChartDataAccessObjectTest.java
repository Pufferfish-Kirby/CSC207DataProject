package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Country;
import entity.Song;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvChartDataAccessObjectTest {
  private static final Path FIXTURE = Path.of("src/test/resources/testdata");
  private static final String TEXAS = "spotify:track:tx1";
  private static final String DEAD_FRESH = "spotify:track:d1";
  private static final String DEAD_FRESH_ALIAS = "spotify:track:d2";

  @TempDir Path data;

  @Test
  void canonicalVersionsShareHistoryAndUseOneRankPerDay() throws IOException {
    Files.writeString(
        data.resolve("songs.csv"),
        """
        track_uri,track_name,artist_names,release_date,all_uris
        original,"Same, ""Song""\",Artist A,2025-04-01,original|alias
        other,"Same, ""Song""\",Artist B,2024-03-01,other
        no-chart,Metadata only,Artist C,,no-chart
        apostrophe,Choosin' Texas,Artist E,2025-10-17,apostrophe
        """);
    Files.writeString(
        data.resolve("charts_songs_daily.csv"),
        """
        date,country,rank,uri,artist_names,track_name,release_date,streams,peak_rank,peak_date,days_on_chart,consecutive_days,entry_status
        2026-11-07,ca,14,original,Artist A,"Same, ""Song""\",2025-04-01,900,3,2026-10-03,44,2,NO_CHANGE
        2026-11-07,ca,6,alias,Artist A,Alternate title,2025-04-01,1100,3,2026-10-04,45,3,MOVED_UP
        2026-11-08,ca,10,original,Artist A,"Same, ""Song""\",2025-04-01,950,3,2026-10-03,46,4,MOVED_DOWN
        2026-11-08,gb,5,alias,Artist A,Alternate title,2025-04-01,1100,1,2026-09-01,87,3,MOVED_UP
        2026-11-08,ca,15,chart-only,Artist D,Chart only,2024-01-01,700,5,2026-10-01,23,1,NO_CHANGE
        """);

    final CsvChartDataAccessObject access = new CsvChartDataAccessObject(data);
    final List<Song> matches = access.findSongsByTitle("  same, \"song\"  ");
    assertEquals(List.of("original", "other"), matches.stream().map(Song::uri).toList());
    assertEquals(List.of(matches.getFirst()), access.findSongsByTitle("Alternate title"));
    assertEquals(
        List.of("apostrophe"),
        access.findSongsByTitle("  Choosin’ Texas  ").stream().map(Song::uri).toList());

    final ChartHistory canada = access.findChartHistory("original", "ca").orElseThrow();
    assertEquals(List.of(6, 10), canada.dailyEntries().stream().map(ChartEntry::rank).toList());
    assertEquals(8.0, canada.averageRank());
    assertEquals(3, canada.bestRank());
    assertEquals(LocalDate.of(2026, 10, 3), canada.bestRankDate());
    assertEquals(46, canada.daysCharted());
    assertEquals(1, access.findChartHistory("original", "gb").orElseThrow().bestRank());

    assertTrue(access.findSongsByTitle("Never released").isEmpty());
    assertEquals("no-chart", access.findSongsByTitle("Metadata only").getFirst().uri());
    assertTrue(access.findChartHistory("no-chart", "ca").isEmpty());
    assertEquals("chart-only", access.findSongsByTitle("Chart only").getFirst().uri());
  }

  @Test
  void findSongs_exactTitleIgnoringCase() throws IOException {
    assertEquals(1, fixture().findSongs("choosin' texas", "").size());
  }

  @Test
  void findSongs_curlyApostropheMatchesStraight() throws IOException {
    assertEquals("Freakin’ Out", fixture().findSongs("freakin' out", "").get(0).title());
  }

  @Test
  void findSongs_containsFallback() throws IOException {
    assertEquals(1, fixture().findSongs("texas", "").size());
  }

  @Test
  void findSongs_artistNarrows() throws IOException {
    CsvChartDataAccessObject dao = fixture();
    assertEquals(2, dao.findSongs("Babydoll", "").size());
    assertEquals(1, dao.findSongs("Babydoll", "dominic").size());
  }

  @Test
  void findSongs_noMatchIsEmpty() throws IOException {
    assertTrue(fixture().findSongs("zzz nothing", "").isEmpty());
  }

  @Test
  void findSongs_onlyChartedSongs() throws IOException {
    assertTrue(fixture().findSongs("Other", "").isEmpty());
  }

  @Test
  void duplicateIds_mergedKeepingBetterRank() throws IOException {
    CsvChartDataAccessObject dao = fixture();
    assertEquals(1, dao.findSongs("Dead Fresh", "").size());
    assertEquals(DEAD_FRESH, dao.findSongs("Dead Fresh", "").get(0).uri());
    ChartHistory h = dao.findChartHistory(DEAD_FRESH, Country.CANADA).orElseThrow();
    assertEquals(1, h.dailyEntries().size());
    assertEquals(12, h.dailyEntries().get(0).rank());
  }

  @Test
  void aliasUri_isNormalizedByPublicMethods() throws IOException {
    CsvChartDataAccessObject dao = fixture();
    assertEquals(
        dao.findChartHistory(DEAD_FRESH, Country.CANADA).orElseThrow().dailyEntries(),
        dao.findChartHistory(DEAD_FRESH_ALIAS, Country.CANADA).orElseThrow().dailyEntries());
  }

  @Test
  void chartHistory_readsFieldsAndIsPerCountry() throws IOException {
    CsvChartDataAccessObject dao = fixture();
    ChartHistory ca = dao.findChartHistory(TEXAS, Country.CANADA).orElseThrow();
    ChartHistory us = dao.findChartHistory(TEXAS, Country.US).orElseThrow();
    assertEquals(2, ca.recordedDays());
    assertEquals(1, us.recordedDays());
    assertEquals(950000L, ca.latest().streams());
    assertEquals(
        LocalDate.parse("2026-02-01"), dao.findSongs("Choosin' Texas", "").get(0).releaseDate());
  }

  @Test
  void artistNames_splitOnPipe() throws IOException {
    Song song = fixture().findSongs("See You Again", "").get(0);
    assertEquals(List.of("Tyler, The Creator", "Kali Uchis"), song.artists());
  }

  @Test
  void latestChartDate_perCountry() throws IOException {
    assertEquals(LocalDate.parse("2026-11-08"), fixture().getLatestChartDate(Country.CANADA));
  }

  @Test
  void latestChartDate_noRowsIsNull() throws IOException {
    assertNull(fixture().getLatestChartDate(Country.UK));
  }

  @Test
  void otherSongsByArtist_excludesSelf_sortedByBestRank() throws IOException {
    CsvChartDataAccessObject dao = fixture();
    List<Song> others = dao.getOtherChartingSongsByArtists(TEXAS, Country.CANADA);
    assertEquals(1, others.size());
    assertEquals("Be Her", others.get(0).title());
    assertEquals(
        "Choosin' Texas",
        dao.getOtherChartingSongsByArtists("spotify:track:be1", Country.US).get(0).title());
    assertTrue(dao.getOtherChartingSongsByArtists("spotify:track:be1", Country.UK).isEmpty());
  }

  @Test
  void coverArt_foundForSong() throws IOException {
    assertEquals("https://i.scdn.co/image/tx1", fixture().getCoverArtUrl(TEXAS).orElseThrow());
  }

  @Test
  void coverArt_fallsBackToAlias() throws IOException {
    assertEquals("https://i.scdn.co/image/d2", fixture().getCoverArtUrl(DEAD_FRESH).orElseThrow());
  }

  @Test
  void coverArt_missingIsEmpty() throws IOException {
    assertFalse(fixture().getCoverArtUrl("spotify:track:b1").isPresent());
  }

  @Test
  void unknownCountryHistory_isEmpty() throws IOException {
    assertTrue(fixture().findChartHistory(TEXAS, Country.UK).isEmpty());
  }

  private static CsvChartDataAccessObject fixture() throws IOException {
    return new CsvChartDataAccessObject(FIXTURE);
  }
}
