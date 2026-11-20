package entity;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * A song's chart entries for one country, ordered by date. Holds the rules for reading a chart run:
 * best and worst rank, trend, biggest one-day moves, and total streams.
 */
public final class ChartHistory {
  private static final int TREND_WINDOW_DAYS = 7;
  private static final int MIN_TREND_DAYS = 2;
  private static final double STEADY_THRESHOLD = 3.0;
  private static final String RE_ENTRY = "RE_ENTRY";

  private final Song song;
  private final Country country;
  private final List<ChartEntry> entries;

  /**
   * Creates a history, sorting the entries by date ascending.
   *
   * @param song the song
   * @param country the country the entries belong to
   * @param entries the chart entries, in any order
   */
  public ChartHistory(Song song, Country country, List<ChartEntry> entries) {
    this.song = song;
    this.country = country;
    this.entries = entries.stream().sorted(Comparator.comparing(ChartEntry::date)).toList();
  }

  /**
   * Returns the song.
   *
   * @return the song
   */
  public Song getSong() {
    return song;
  }

  /**
   * Returns the country.
   *
   * @return the country
   */
  public Country getCountry() {
    return country;
  }

  /**
   * Returns the entries, oldest first.
   *
   * @return an unmodifiable list of entries
   */
  public List<ChartEntry> getEntries() {
    return entries;
  }

  /**
   * Tells whether the song never charted.
   *
   * @return true if there are no entries
   */
  public boolean isEmpty() {
    return entries.isEmpty();
  }

  /**
   * Counts the days the song appears in these entries.
   *
   * @return the number of entries
   */
  public int daysCharted() {
    return entries.size();
  }

  /**
   * Returns the best (lowest) rank reached in these entries.
   *
   * @return the best rank
   * @throws IllegalStateException if there are no entries
   */
  public int bestRank() {
    requireEntries();
    return entries.stream().mapToInt(ChartEntry::rank).min().getAsInt();
  }

  /**
   * Returns the worst (highest) rank in these entries.
   *
   * @return the worst rank
   * @throws IllegalStateException if there are no entries
   */
  public int worstRank() {
    requireEntries();
    return entries.stream().mapToInt(ChartEntry::rank).max().getAsInt();
  }

  /**
   * Returns the most recent entry.
   *
   * @return the latest entry
   * @throws IllegalStateException if there are no entries
   */
  public ChartEntry latest() {
    requireEntries();
    return entries.get(entries.size() - 1);
  }

  /**
   * Returns the date of the first entry.
   *
   * @return the earliest entry date
   * @throws IllegalStateException if there are no entries
   */
  public LocalDate firstDate() {
    requireEntries();
    return entries.get(0).date();
  }

  /**
   * Tells whether the song is on the chart published on the given date.
   *
   * @param chartDate the date of a chart, usually the latest one
   * @return true if the latest entry is on that date
   */
  public boolean isOnChart(LocalDate chartDate) {
    return !entries.isEmpty() && latest().date().equals(chartDate);
  }

  /**
   * Tells whether the song ever came back onto the chart after dropping off.
   *
   * @return true if any entry is a re-entry
   */
  public boolean hasReEntry() {
    return entries.stream().anyMatch(e -> RE_ENTRY.equals(e.entryStatus()));
  }

  /**
   * Adds up the streams of every entry that has a stream count.
   *
   * @return the total, or null if no entry has a stream count
   */
  public Long totalStreams() {
    List<Long> known = entries.stream().map(ChartEntry::streams).filter(Objects::nonNull).toList();
    if (known.isEmpty()) {
      return null;
    }
    return known.stream().mapToLong(Long::longValue).sum();
  }

  /**
   * Returns how many days are in each half of the trend comparison.
   *
   * @return up to 7, or 0 when there are too few entries to tell a trend
   */
  public int trendWindowDays() {
    int days = Math.min(TREND_WINDOW_DAYS, entries.size() / 2);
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
    int n = entries.size();
    double previous = meanRank(entries.subList(n - 2 * days, n - days));
    double recent = meanRank(entries.subList(n - days, n));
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
    for (int i = 1; i < entries.size(); i++) {
      ChartEntry prev = entries.get(i - 1);
      ChartEntry cur = entries.get(i);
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

  private void requireEntries() {
    if (entries.isEmpty()) {
      throw new IllegalStateException("Chart history is empty");
    }
  }
}
