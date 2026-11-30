package entity;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** One artist's daily rows on one chart, and the numbers worked out from them. */
public class ArtistChartRun {
  private final List<ArtistPerformance> rows;

  /**
   * Creates a run.
   *
   * @param rows the artist's rows on one chart, in any order
   * @throws IllegalArgumentException if there are no rows
   */
  public ArtistChartRun(List<ArtistPerformance> rows) {
    if (rows.isEmpty()) {
      throw new IllegalArgumentException("An artist chart run needs at least one row.");
    }
    this.rows = List.copyOf(rows);
  }

  /**
   * Returns the best rank in the recorded window.
   *
   * @return the lowest rank number
   */
  public int bestRecordedRank() {
    return rows.stream().mapToInt(ArtistPerformance::rank).min().orElseThrow();
  }

  /**
   * Returns the earliest date on which the best recorded rank was reached.
   *
   * @return the date
   */
  public LocalDate bestRecordedRankDate() {
    final int best = bestRecordedRank();
    return rows.stream()
        .filter(row -> row.rank() == best)
        .map(ArtistPerformance::date)
        .min(Comparator.naturalOrder())
        .orElseThrow();
  }

  /**
   * Returns the number of distinct days in the recorded window.
   *
   * @return the day count
   */
  public int recordedDays() {
    return rows.stream().map(ArtistPerformance::date).collect(Collectors.toSet()).size();
  }

  /**
   * Returns the average rank over the recorded window.
   *
   * @return the average rank
   */
  public double averageRank() {
    return rows.stream().mapToInt(ArtistPerformance::rank).average().orElseThrow();
  }

  /**
   * Returns the row from the latest date, which carries the all-time totals.
   *
   * @return the latest row
   */
  public ArtistPerformance latest() {
    return rows.stream().max(Comparator.comparing(ArtistPerformance::date)).orElseThrow();
  }
}
