package entity;

import java.util.Comparator;
import java.util.List;

/** A song's chart entries for one country, ordered by date. */
public final class ChartHistory {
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

  private void requireEntries() {
    if (entries.isEmpty()) {
      throw new IllegalStateException("Chart history is empty");
    }
  }
}
