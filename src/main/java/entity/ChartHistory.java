package entity;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** The chart history of one song in one market, including any release variants. */
public final class ChartHistory {
  private final List<ChartEntry> dailyEntries;
  private final ChartEntry peak;
  private final int daysCharted;

  /**
   * Builds a history from a nonempty set of rows for one song and market.
   *
   * @param entries reported rows, which may include multiple versions of the song on a day
   */
  public ChartHistory(List<ChartEntry> entries) {
    peak =
        entries.stream()
            .min(Comparator.comparingInt(ChartEntry::peakRank).thenComparing(ChartEntry::peakDate))
            .orElseThrow(() -> new IllegalArgumentException("Chart history must contain entries"));

    final Map<LocalDate, ChartEntry> byDate = new TreeMap<>();
    for (ChartEntry entry : entries) {
      byDate.merge(entry.date(), entry, ChartHistory::betterDailyRank);
    }
    dailyEntries = List.copyOf(byDate.values());

    // Spotify's cumulative counters can cover dates outside our daily export.
    final int reportedDays = entries.stream().mapToInt(ChartEntry::daysOnChart).max().orElseThrow();
    daysCharted = Math.max(reportedDays, dailyEntries.size());
  }

  /** Gets the recorded daily entries in date order, with the best rank on each day. */
  public List<ChartEntry> dailyEntries() {
    return dailyEntries;
  }

  /** Gets the best historical rank reported for the song in this market. */
  public int bestRank() {
    return peak.peakRank();
  }

  /** Gets the earliest reported date of the best historical rank. */
  public LocalDate bestRankDate() {
    return peak.peakDate();
  }

  /** Gets the largest reported total, with at least one count for each recorded day. */
  public int daysCharted() {
    return daysCharted;
  }

  /** Gets the mean rank across the dates on which the song appears in the export. */
  public double averageRank() {
    return dailyEntries.stream().mapToInt(ChartEntry::rank).average().orElseThrow();
  }

  private static ChartEntry betterDailyRank(ChartEntry first, ChartEntry second) {
    return first.rank() <= second.rank() ? first : second;
  }
}
