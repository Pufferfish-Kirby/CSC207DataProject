package dataaccess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.ChartHistory;
import entity.Country;
import entity.Song;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CsvChartDataAccessObjectTest {

  private static final String TEXAS = "spotify:track:tx1";
  private static final String DEAD_FRESH = "spotify:track:d1";
  private static final String DEAD_FRESH_ALIAS = "spotify:track:d2";

  private CsvChartDataAccessObject dao;

  @BeforeEach
  void setUp() throws IOException {
    dao = new CsvChartDataAccessObject(Path.of("src/test/resources/testdata"));
  }

  @Test
  void findSongs_exactTitleIgnoringCase() {
    assertEquals(1, dao.findSongs("choosin' texas", "").size());
  }

  @Test
  void findSongs_curlyApostropheMatchesStraight() {
    assertEquals("Freakin’ Out", dao.findSongs("freakin' out", "").get(0).title());
  }

  @Test
  void findSongs_containsFallback() {
    assertEquals(1, dao.findSongs("texas", "").size());
  }

  @Test
  void findSongs_artistNarrows() {
    assertEquals(2, dao.findSongs("Babydoll", "").size());
    assertEquals(1, dao.findSongs("Babydoll", "dominic").size());
  }

  @Test
  void findSongs_noMatchIsEmpty() {
    assertTrue(dao.findSongs("zzz nothing", "").isEmpty());
  }

  @Test
  void duplicateIds_mergedKeepingBetterRank() {
    assertEquals(1, dao.findSongs("Dead Fresh", "").size());
    assertEquals(DEAD_FRESH, dao.findSongs("Dead Fresh", "").get(0).uri());
    ChartHistory h = dao.getChartHistory(DEAD_FRESH, Country.CANADA);
    assertEquals(1, h.getEntries().size());
    assertEquals(12, h.getEntries().get(0).rank());
  }

  @Test
  void aliasUri_isNormalizedByPublicMethods() {
    ChartHistory h = dao.getChartHistory(DEAD_FRESH_ALIAS, Country.CANADA);
    assertEquals(DEAD_FRESH, h.getSong().uri());
    assertNull(h.getEntries().get(0).peakDate());
    assertNull(h.getEntries().get(0).streams());
  }

  @Test
  void chartHistory_readsFieldsAndIsPerCountry() {
    ChartHistory ca = dao.getChartHistory(TEXAS, Country.CANADA);
    ChartHistory us = dao.getChartHistory(TEXAS, Country.US);
    assertEquals(2, ca.getEntries().size());
    assertEquals(1, us.getEntries().size());
    assertEquals(950000L, ca.latest().streams());
    assertEquals(LocalDate.parse("2026-02-01"), ca.getSong().releaseDate());
  }

  @Test
  void artistNames_splitOnPipe() {
    Song song = dao.findSongs("See You Again", "").get(0);
    assertEquals(List.of("Tyler, The Creator", "Kali Uchis"), song.artistNames());
    assertEquals(2, song.artistUris().size());
  }

  @Test
  void latestChartDate_perCountry() {
    assertEquals(LocalDate.parse("2026-11-08"), dao.getLatestChartDate(Country.CANADA));
  }

  @Test
  void latestChartDate_noRowsIsNull() {
    assertNull(dao.getLatestChartDate(Country.UK));
  }

  @Test
  void otherSongsByArtist_excludesSelf_sortedByBestRank() {
    List<Song> others = dao.getOtherChartingSongsByArtists(TEXAS, Country.CANADA);
    assertEquals(1, others.size());
    assertEquals("Be Her", others.get(0).title());
    assertEquals(
        "Choosin' Texas",
        dao.getOtherChartingSongsByArtists("spotify:track:be1", Country.US).get(0).title());
    assertTrue(dao.getOtherChartingSongsByArtists("spotify:track:be1", Country.UK).isEmpty());
  }

  @Test
  void coverArt_foundForSong() {
    assertEquals("https://i.scdn.co/image/tx1", dao.getCoverArtUrl(TEXAS).orElseThrow());
  }

  @Test
  void coverArt_fallsBackToAlias() {
    assertEquals("https://i.scdn.co/image/d2", dao.getCoverArtUrl(DEAD_FRESH).orElseThrow());
  }

  @Test
  void coverArt_missingIsEmpty() {
    assertFalse(dao.getCoverArtUrl("spotify:track:b1").isPresent());
  }

  @Test
  void unknownCountryHistory_isEmpty() {
    assertTrue(dao.getChartHistory(TEXAS, Country.UK).isEmpty());
  }
}
