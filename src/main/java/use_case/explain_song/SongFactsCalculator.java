package use_case.explain_song;

import entity.ChartHistory;
import entity.Country;
import entity.Song;
import entity.Trend;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Gathers the {@link SongFacts} this use case needs. The chart rules themselves (trend, biggest
 * moves, totals) live in {@link ChartHistory}; this class only picks which answers to collect and
 * lines them up across countries.
 */
public class SongFactsCalculator {

  /**
   * Gathers the facts about a song in one country.
   *
   * @param song the song
   * @param country the country the facts are about
   * @param histories the song's history in each country it charted in; a country where it never
   *     charted has no key
   * @param latestDates the latest chart date in every country
   * @param genre the genre, or null if unknown
   * @param otherSongsByArtist titles of the artist's other charting songs
   * @return the facts
   */
  public SongFacts calculate(
      Song song,
      Country country,
      Map<Country, ChartHistory> histories,
      Map<Country, LocalDate> latestDates,
      String genre,
      List<String> otherSongsByArtist) {
    ChartHistory history = histories.get(country);
    LocalDate last = latestDates.get(country);
    boolean charted = history != null;
    boolean onLatest = charted && history.isOnChart(last);

    return new SongFacts(
        song,
        country,
        genre,
        windowStart(histories, last),
        last,
        charted,
        onLatest ? history.latest().rank() : null,
        charted ? history.bestRecordedRank() : null,
        charted ? history.worstRecordedRank() : null,
        charted ? history.recordedDays() : 0,
        charted ? history.trend() : Trend.NOT_ENOUGH_DATA,
        charted ? history.trendWindowDays() : 0,
        charted ? history.biggestClimb() : null,
        charted ? history.biggestDrop() : null,
        charted ? history.latest().peakRank() : null,
        charted ? history.latest().peakDate() : null,
        charted ? history.latest().daysOnChart() : null,
        onLatest ? history.latest().consecutiveDays() : 0,
        charted && history.hasReEntry(),
        song.releaseDate() == null ? null : ChronoUnit.DAYS.between(song.releaseDate(), last),
        charted ? history.totalStreams() : null,
        latestRanks(histories, latestDates),
        bestRanks(histories),
        List.copyOf(otherSongsByArtist));
  }

  private static LocalDate windowStart(Map<Country, ChartHistory> histories, LocalDate last) {
    return histories.values().stream()
        .map(ChartHistory::firstDate)
        .min(Comparator.naturalOrder())
        .orElse(last);
  }

  private static Map<Country, Integer> latestRanks(
      Map<Country, ChartHistory> histories, Map<Country, LocalDate> latestDates) {
    Map<Country, Integer> ranks = new EnumMap<>(Country.class);
    for (Country c : Country.values()) {
      ChartHistory h = histories.get(c);
      boolean onLatest = h != null && h.isOnChart(latestDates.get(c));
      ranks.put(c, onLatest ? h.latest().rank() : null);
    }
    return Collections.unmodifiableMap(ranks);
  }

  private static Map<Country, Integer> bestRanks(Map<Country, ChartHistory> histories) {
    Map<Country, Integer> ranks = new EnumMap<>(Country.class);
    for (Country c : Country.values()) {
      ChartHistory h = histories.get(c);
      ranks.put(c, h == null ? null : h.bestRecordedRank());
    }
    return Collections.unmodifiableMap(ranks);
  }
}
