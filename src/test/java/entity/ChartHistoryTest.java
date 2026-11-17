package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChartHistoryTest {

  private final Song song =
      new Song("spotify:track:1", "Title", List.of("Artist"), List.of("spotify:artist:1"), null);

  private ChartEntry entry(String date, int rank) {
    return new ChartEntry(
        LocalDate.parse(date),
        Country.CANADA,
        rank,
        null,
        1,
        LocalDate.parse(date),
        1,
        1,
        "NO_CHANGE");
  }

  private ChartHistory threeEntries() {
    return new ChartHistory(
        song,
        Country.CANADA,
        List.of(entry("2026-10-03", 9), entry("2026-10-01", 10), entry("2026-10-02", 4)));
  }

  @Test
  void entries_areSortedByDate() {
    ChartHistory h = threeEntries();
    assertEquals(LocalDate.parse("2026-10-01"), h.getEntries().get(0).date());
    assertEquals(LocalDate.parse("2026-10-03"), h.latest().date());
  }

  @Test
  void bestAndWorstRank() {
    ChartHistory h = threeEntries();
    assertEquals(4, h.bestRank());
    assertEquals(10, h.worstRank());
    assertEquals(3, h.daysCharted());
  }

  @Test
  void entries_areUnmodifiable() {
    ChartHistory h = threeEntries();
    List<ChartEntry> entries = h.getEntries();
    assertThrows(UnsupportedOperationException.class, () -> entries.add(entry("2026-10-09", 1)));
  }

  @Test
  void empty_isEmpty_andBestRankThrows() {
    ChartHistory h = new ChartHistory(song, Country.CANADA, List.of());
    assertTrue(h.isEmpty());
    assertThrows(IllegalStateException.class, h::bestRank);
    assertThrows(IllegalStateException.class, h::worstRank);
    assertThrows(IllegalStateException.class, h::latest);
  }
}
