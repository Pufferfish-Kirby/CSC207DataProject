package entity;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The chart history of one song in one market, including any release variants.
 *
 * <p>Two kinds of numbers live here. The <em>all-time</em> ones ({@link #bestRank()}, {@link
 * #bestRankDate()}, {@link #daysCharted()}) use Spotify's cumulative columns, which reach back
 * before our export. The <em>recorded</em> ones (everything else) only look at the days in our
 * export, and hold the rules for reading a recent chart run: trend, biggest moves and totals.
 */
public final class ChartHistory {
  private static final int TREND_WINDOW_DAYS = 7;
  private static final int MIN_TREND_DAYS = 2;
  private static final double STEADY_THRESHOLD = 3.0;
  private static final String RE_ENTRY = "RE_ENTRY";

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

  /**
   * Counts the recorded days on which the song appears in the export.
   *
   * @return the number of recorded days
   */
  public int recordedDays() {
    return dailyEntries.size();
  }

  /**
   * Returns the best (lowest) rank on a recorded day.
   *
   * @return the best recorded rank
   */
  public int bestRecordedRank() {
    return dailyEntries.stream().mapToInt(ChartEntry::rank).min().orElseThrow();
  }

  /**
   * Returns the worst (highest) rank on a recorded day.
   *
   * @return the worst recorded rank
   */
  public int worstRecordedRank() {
    return dailyEntries.stream().mapToInt(ChartEntry::rank).max().orElseThrow();
  }

  /**
   * Returns the most recent recorded entry.
   *
   * @return the latest entry
   */
  public ChartEntry latest() {
    return dailyEntries.get(dailyEntries.size() - 1);
  }

  /**
   * Returns the date of the first recorded entry.
   *
   * @return the earliest recorded date
   */
  public LocalDate firstDate() {
    return dailyEntries.get(0).date();
  }

  /**
   * Tells whether the song is on the chart published on the given date.
   *
   * @param chartDate the date of a chart, usually the latest one
   * @return true if the latest entry is on that date
   */
  public boolean isOnChart(LocalDate chartDate) {
    return latest().date().equals(chartDate);
  }

  /**
   * Tells whether the song ever came back onto the chart after dropping off.
   *
   * @return true if any recorded entry is a re-entry
   */
  public boolean hasReEntry() {
    return dailyEntries.stream().anyMatch(e -> RE_ENTRY.equals(e.entryStatus()));
  }

  /**
   * Adds up the streams of every recorded day.
   *
   * @return the total streams
   */
  public long totalStreams() {
    return dailyEntries.stream().mapToLong(ChartEntry::streams).sum();
  }

  /**
   * Returns how many days are in each half of the trend comparison.
   *
   * @return up to 7, or 0 when there are too few entries to tell a trend
   */
  public int trendWindowDays() {
    int days = Math.min(TREND_WINDOW_DAYS, dailyEntries.size() / 2);
    return days < MIN_TREND_DAYS ? 0 : days;
  }

  /**
   * Compares the average rank of the most recent days with the days just before them. A change of
   * more than 3 places counts as rising or fading; anything smaller is steady.
   *
   * @return the trend
   */
  public Trend trend() {
    int days = trendWindowDays();
    if (days == 0) {
      return Trend.NOT_ENOUGH_DATA;
    }
    int n = dailyEntries.size();
    double previous = meanRank(dailyEntries.subList(n - 2 * days, n - days));
    double recent = meanRank(dailyEntries.subList(n - days, n));
    double improvement = previous - recent;
    if (improvement > STEADY_THRESHOLD) {
      return Trend.RISING;
    }
    if (improvement < -STEADY_THRESHOLD) {
      return Trend.FADING;
    }
    return Trend.STEADY;
  }

  /**
   * Finds the largest climb between two back-to-back days. Ties keep the earliest.
   *
   * @return the biggest climb, or null if the song never climbed
   */
  public RankMove biggestClimb() {
    return biggestMove(true);
  }

  /**
   * Finds the largest fall between two back-to-back days. Ties keep the earliest.
   *
   * @return the biggest fall, or null if the song never fell
   */
  public RankMove biggestDrop() {
    return biggestMove(false);
  }

  private RankMove biggestMove(boolean climb) {
    RankMove best = null;
    int bestSize = 0;
    for (int i = 1; i < dailyEntries.size(); i++) {
      ChartEntry prev = dailyEntries.get(i - 1);
      ChartEntry cur = dailyEntries.get(i);
      if (!cur.date().equals(prev.date().plusDays(1))) {
        continue;
      }
      int size = climb ? prev.rank() - cur.rank() : cur.rank() - prev.rank();
      if (size > bestSize) {
        bestSize = size;
        best = new RankMove(cur.date(), prev.rank(), cur.rank());
      }
    }
    return best;
  }

  private static double meanRank(List<ChartEntry> window) {
    return window.stream().mapToInt(ChartEntry::rank).average().orElse(0.0);
  }

  private static ChartEntry betterDailyRank(ChartEntry first, ChartEntry second) {
    return first.rank() <= second.rank() ? first : second;
  }
}
