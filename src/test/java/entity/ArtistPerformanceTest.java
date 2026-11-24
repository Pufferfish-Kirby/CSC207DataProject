package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ArtistPerformanceTest {
  private static final LocalDate DAY = LocalDate.of(2026, 9, 10);

  @Test
  void accessors_returnWhatWasStored() {
    ArtistPerformance row =
        new ArtistPerformance(
            DAY, Country.CANADA, 2, "spotify:artist:1", 1, LocalDate.of(2021, 10, 21), 1786);
    assertEquals(DAY, row.date());
    assertEquals(Country.CANADA, row.country());
    assertEquals(2, row.rank());
    assertEquals("spotify:artist:1", row.uri());
    assertEquals(1, row.peakRank());
    assertEquals(LocalDate.of(2021, 10, 21), row.peakDate());
    assertEquals(1786, row.daysOnChart());
  }

  @Test
  void peakDate_mayBeUnknown() {
    ArtistPerformance row = new ArtistPerformance(DAY, Country.GLOBAL, 5, "u", 5, null, 0);
    assertNull(row.peakDate());
  }

  @Test
  void rowsWithTheSameValues_areEqual() {
    assertEquals(
        new ArtistPerformance(DAY, Country.UK, 3, "u", 1, null, 9),
        new ArtistPerformance(DAY, Country.UK, 3, "u", 1, null, 9));
  }
}
