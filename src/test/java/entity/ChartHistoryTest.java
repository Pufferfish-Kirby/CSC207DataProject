package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChartHistoryTest {

  private static final String CA = "ca";

  private ChartEntry entry(String date, int rank) {
    return entry(date, rank, 0L, "NO_CHANGE");
  }

  private ChartEntry entry(String date, int rank, long streams, String status) {
    return new ChartEntry(
        LocalDate.parse(date), CA, rank, streams, 1, LocalDate.parse(date), 1, 1, status);
  }

  private ChartHistory threeEntries() {
    return new ChartHistory(
        List.of(entry("2026-10-03", 9), entry("2026-10-01", 10), entry("2026-10-02", 4)));
  }

  @Test
  void entries_areSortedByDate() {
    ChartHistory h = threeEntries();
    assertEquals(LocalDate.parse("2026-10-01"), h.dailyEntries().get(0).date());
    assertEquals(LocalDate.parse("2026-10-03"), h.latest().date());
  }

  @Test
  void bestAndWorstRecordedRank() {
    ChartHistory h = threeEntries();
    assertEquals(4, h.bestRecordedRank());
    assertEquals(10, h.worstRecordedRank());
    assertEquals(3, h.recordedDays());
  }

  @Test
  void allTimeStats_comeFromSpotifyColumns_notRecordedDays() {
    ChartEntry first =
        new ChartEntry(
            LocalDate.parse("2026-10-01"),
            CA,
            20,
            0L,
            2,
            LocalDate.parse("2025-06-01"),
            300,
            1,
            "NO_CHANGE");
    ChartEntry second =
        new ChartEntry(
            LocalDate.parse("2026-10-02"),
            CA,
            15,
            0L,
            2,
            LocalDate.parse("2025-06-01"),
            301,
            2,
            "MOVED_UP");
    ChartHistory h = new ChartHistory(List.of(first, second));

    assertEquals(2, h.bestRank());
    assertEquals(LocalDate.parse("2025-06-01"), h.bestRankDate());
    assertEquals(301, h.daysCharted());
    assertEquals(15, h.bestRecordedRank());
    assertEquals(2, h.recordedDays());
  }

  @Test
  void sameDay_keepsBetterRank() {
    ChartHistory h = new ChartHistory(List.of(entry("2026-10-01", 30), entry("2026-10-01", 12)));
    assertEquals(1, h.recordedDays());
    assertEquals(12, h.latest().rank());
  }

  @Test
  void entries_areUnmodifiable() {
    List<ChartEntry> entries = threeEntries().dailyEntries();
    assertThrows(UnsupportedOperationException.class, () -> entries.add(entry("2026-10-09", 1)));
  }

  @Test
  void empty_isRejected() {
    assertThrows(IllegalArgumentException.class, () -> new ChartHistory(List.of()));
  }

  private ChartHistory ranks(int... ranks) {
    List<ChartEntry> entries = new ArrayList<>();
    LocalDate start = LocalDate.parse("2026-10-01");
    for (int i = 0; i < ranks.length; i++) {
      entries.add(entry(start.plusDays(i).toString(), ranks[i]));
    }
    return new ChartHistory(entries);
  }

  @Test
  void trend_risingFadingSteady() {
    assertEquals(Trend.RISING, ranks(50, 50, 50, 10, 10, 10).trend());
    assertEquals(Trend.FADING, ranks(10, 10, 10, 50, 50, 50).trend());
    assertEquals(Trend.STEADY, ranks(10, 11, 12, 11, 10, 12).trend());
    assertEquals(Trend.NOT_ENOUGH_DATA, ranks(10, 20, 30).trend());
    assertEquals(3, ranks(1, 2, 3, 4, 5, 6).trendWindowDays());
  }

  @Test
  void biggestMoves_onBackToBackDays() {
    ChartHistory h = threeEntries(); // 10 -> 4 -> 9
    assertEquals(new RankMove(LocalDate.parse("2026-10-02"), 10, 4), h.biggestClimb());
    assertEquals(new RankMove(LocalDate.parse("2026-10-03"), 4, 9), h.biggestDrop());
    assertNull(ranks(5, 5).biggestClimb());
  }

  @Test
  void onChart_firstDate_reEntry_streams() {
    ChartHistory h = threeEntries();
    assertTrue(h.isOnChart(LocalDate.parse("2026-10-03")));
    assertFalse(h.isOnChart(LocalDate.parse("2026-10-04")));
    assertEquals(LocalDate.parse("2026-10-01"), h.firstDate());
    assertFalse(h.hasReEntry());
    assertEquals(0L, h.totalStreams());

    ChartHistory back =
        new ChartHistory(
            List.of(entry("2026-10-05", 3, 100L, "RE_ENTRY"), entry("2026-10-06", 2, 50L, "")));
    assertTrue(back.hasReEntry());
    assertEquals(150L, back.totalStreams());
  }
}
